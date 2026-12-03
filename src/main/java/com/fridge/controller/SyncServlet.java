package com.fridge.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;

import com.fridge.dao.RecipeDAO;
import com.fridge.dto.RecipeDTO;
import com.fridge.dto.SyncResultDTO;
import com.fridge.util.DBConnection;
import com.fridge.util.FlashMessage;
import com.fridge.util.RecipeApiClient;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * (/sync) Collects ALL recipes from the Open API and saves them in the database.
 * POST only (it changes data). After the work it redirects to /main with a result message.
 *
 * - The API is called range by range (api.batch-size recipes per call) until total_count is reached.
 *   An answer that looks incomplete is requested again (3 attempts); every attempt is logged.
 * - One recipe + its ingredients = one transaction. A recipe that fails is skipped and counted.
 * - Only one synchronization can run at a time (protects against double clicks).
 */
@WebServlet("/sync")
public class SyncServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int MAX_LOGGED_FAILURES = 20;

    /** True while a synchronization is running (shared by all users). */
    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);

    private final RecipeDAO recipeDAO = new RecipeDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Opening /sync in the address bar must not start a synchronization.
        response.sendRedirect(request.getContextPath() + "/main");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!RUNNING.compareAndSet(false, true)) {
            FlashMessage.warning(request, "이미 동기화가 진행 중입니다. 잠시 후 다시 확인해 주세요.");
            response.sendRedirect(request.getContextPath() + "/main");
            return;
        }

        try {
            RecipeApiClient client = new RecipeApiClient(); // throws IllegalStateException if api.key is not set
            SyncResultDTO result = synchronize(client);

            String message = "동기화 완료: 총 " + result.getTotal() + "건 처리 (저장·갱신 " + result.getSaved()
                    + "건, 실패 " + result.getFailed() + "건, " + (result.getElapsedMillis() / 1000)
                    + "초) · API 전체 건수 " + result.getApiTotal() + "건";
            boolean problem = result.getFailed() > 0;
            if (result.isApiShortfall()) {
                message += " ⚠ API가 알려준 전체 건수가 기존 저장 건수(" + result.getStoredBefore()
                        + "건)보다 적습니다. 일시적인 응답일 수 있으며 저장된 데이터는 삭제되지 않았습니다. "
                        + "잠시 후 다시 동기화해 보세요.";
                problem = true;
            }
            if (result.getIncompleteRanges() > 0) {
                message += " ⚠ " + result.getIncompleteRanges() + "개 구간의 응답이 부족했습니다(3회 재시도 후에도).";
                problem = true;
            }
            if (problem) {
                FlashMessage.warning(request, message);
            } else {
                FlashMessage.success(request, message);
            }
        } catch (IllegalStateException e) {
            FlashMessage.error(request, e.getMessage());
        } catch (IOException | SQLException e) {
            log("API synchronization failed", e);
            FlashMessage.error(request, "동기화 중 오류가 발생했습니다: " + e.getMessage());
        } finally {
            RUNNING.set(false);
        }
        response.sendRedirect(request.getContextPath() + "/main");
    }

    /** Fetches every range from the API and saves each recipe in its own transaction. */
    private SyncResultDTO synchronize(RecipeApiClient client) throws IOException, SQLException {
        long startedAt = System.currentTimeMillis();
        SyncResultDTO result = new SyncResultDTO();
        int batchSize = client.getBatchSize();
        int storedBefore = recipeDAO.countAll();
        result.setStoredBefore(storedBefore);

        // One connection for the whole run (opening a connection per recipe would be slow).
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            int total = -1; // unknown until the first answer
            int start = 1;
            while (total < 0 || start <= total) {
                int end = start + batchSize - 1;
                if (total >= 0) {
                    end = Math.min(end, total);
                }

                // asks again when the answer looks incomplete, and logs every attempt (see Tomcat console)
                RecipeApiClient.Page page = client.fetchPageWithRetry(start, end, total, storedBefore, this::log);
                if (total < 0) {
                    total = page.totalCount();
                    result.setApiTotal(total);
                }
                if (page.incomplete()) {
                    result.addIncompleteRange();
                }
                result.addFailed(page.skippedRows());

                for (RecipeDTO recipe : page.recipes()) {
                    try {
                        recipeDAO.save(conn, recipe);
                        conn.commit();
                        result.addSaved(1);
                    } catch (SQLException | RuntimeException e) {
                        DBConnection.rollbackQuietly(conn);
                        result.addFailed(1);
                        if (result.getFailed() <= MAX_LOGGED_FAILURES) {
                            log("Skipped recipe " + recipe.getRecipeId() + " (" + recipe.getName() + "): " + e);
                        }
                    }
                }
                start = end + 1;
            }
        }

        result.setElapsedMillis(System.currentTimeMillis() - startedAt);
        return result;
    }
}
