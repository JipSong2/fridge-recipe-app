package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;

import com.fridge.dao.FavoriteDAO;
import com.fridge.dao.RecipeDAO;
import com.fridge.dto.FavoriteDTO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.util.FlashMessage;
import com.fridge.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * (/favorite) Favorite recipes with a one-line memo.
 *   GET  /favorite                                 : my favorites, newest first (no paging)
 *   POST action=add        recipeId [returnUrl]    : save a recipe        (buttons on the list and detail pages)
 *   POST action=remove     recipeId [returnUrl]    : remove it (and its memo)
 *   POST action=saveMemo   recipeId memo           : write or change the memo (max 300 characters)
 *   POST action=deleteMemo recipeId                : delete only the memo, the favorite stays
 * Changes are POST, then redirect (a page reload does not repeat them).
 * Only the logged-in member's own rows are touched (user_id comes from the session).
 */
@WebServlet("/favorite")
public class FavoriteServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final FavoriteDAO favoriteDAO;
    private final RecipeDAO recipeDAO;

    /** Used by Tomcat. */
    public FavoriteServlet() {
        this(new FavoriteDAO(), new RecipeDAO());
    }

    /** Lets tests use other DAOs (package-private on purpose). */
    FavoriteServlet(FavoriteDAO favoriteDAO, RecipeDAO recipeDAO) {
        this.favoriteDAO = favoriteDAO;
        this.recipeDAO = recipeDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = currentUserId(request);
        List<FavoriteDTO> favorites;
        try {
            favorites = favoriteDAO.findByUser(userId);
        } catch (SQLException e) {
            throw new ServletException("Database error while loading the favorites", e);
        }
        request.setAttribute("favorites", favorites);
        request.getRequestDispatcher("/WEB-INF/views/favorite.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = currentUserId(request);
        String action = request.getParameter("action");
        String listUrl = request.getContextPath() + "/favorite";
        String redirectTo = listUrl;

        if ("add".equals(action)) {
            add(request, userId);
            redirectTo = returnUrl(request, listUrl);
        } else if ("remove".equals(action)) {
            remove(request, userId);
            redirectTo = returnUrl(request, listUrl);
        } else if ("saveMemo".equals(action)) {
            saveMemo(request, userId);
        } else if ("deleteMemo".equals(action)) {
            deleteMemo(request, userId);
        }
        response.sendRedirect(redirectTo);
    }

    // ------------------------------------------------------------------ actions

    private void add(HttpServletRequest request, int userId) throws ServletException {
        int recipeId = recipeId(request);
        if (recipeId < 0) {
            FlashMessage.error(request, "잘못된 요청입니다.");
            return;
        }
        try {
            String name = recipeDAO.findName(recipeId);
            if (name == null) {
                FlashMessage.error(request, "존재하지 않는 레시피입니다.");
                return;
            }
            favoriteDAO.insert(userId, recipeId);
            FlashMessage.success(request, "'" + name + "'을(를) 즐겨찾기에 추가했습니다.");
        } catch (SQLIntegrityConstraintViolationException e) {
            FlashMessage.warning(request, "이미 즐겨찾기에 있는 레시피입니다.");
        } catch (SQLException e) {
            throw new ServletException("Database error while adding a favorite", e);
        }
    }

    private void remove(HttpServletRequest request, int userId) throws ServletException {
        int recipeId = recipeId(request);
        if (recipeId < 0) {
            FlashMessage.error(request, "잘못된 요청입니다.");
            return;
        }
        try {
            if (favoriteDAO.delete(userId, recipeId)) {
                FlashMessage.success(request, "즐겨찾기에서 뺐습니다.");
            } else {
                FlashMessage.warning(request, "이미 삭제되었거나 즐겨찾기에 없는 레시피입니다.");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while removing a favorite", e);
        }
    }

    private void saveMemo(HttpServletRequest request, int userId) throws ServletException {
        int recipeId = recipeId(request);
        if (recipeId < 0) {
            FlashMessage.error(request, "잘못된 요청입니다.");
            return;
        }

        // one line: line breaks (only possible in a hand-made request) become spaces
        String memo = request.getParameter("memo") == null ? ""
                : request.getParameter("memo").replaceAll("[\\r\\n]+", " ").trim();
        if (memo.isEmpty()) {
            FlashMessage.error(request, "메모 내용을 입력해 주세요. 메모를 지우려면 [메모 삭제] 버튼을 눌러 주세요.");
            return;
        }
        String error = ValidationUtil.checkMemo(memo);
        if (error != null) {
            FlashMessage.error(request, error);
            return;
        }

        try {
            if (favoriteDAO.updateMemo(userId, recipeId, memo)) {
                FlashMessage.success(request, "메모를 저장했습니다.");
            } else {
                FlashMessage.warning(request, "즐겨찾기에 없는 레시피입니다.");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while saving a memo", e);
        }
    }

    private void deleteMemo(HttpServletRequest request, int userId) throws ServletException {
        int recipeId = recipeId(request);
        if (recipeId < 0) {
            FlashMessage.error(request, "잘못된 요청입니다.");
            return;
        }
        try {
            if (favoriteDAO.updateMemo(userId, recipeId, null)) {
                FlashMessage.success(request, "메모를 삭제했습니다.");
            } else {
                FlashMessage.warning(request, "즐겨찾기에 없는 레시피입니다.");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while deleting a memo", e);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** The recipe number of the request, or -1 if it is missing or not a number. */
    private static int recipeId(HttpServletRequest request) {
        try {
            int id = Integer.parseInt(request.getParameter("recipeId").trim());
            return id > 0 ? id : -1;
        } catch (RuntimeException e) { // null or not a number
            return -1;
        }
    }

    /** Where to go after adding/removing: returnUrl if it stays inside this web application, else the fallback. */
    private static String returnUrl(HttpServletRequest request, String fallback) {
        String returnUrl = request.getParameter("returnUrl");
        return ValidationUtil.isSafeInternalPath(returnUrl, request.getContextPath()) ? returnUrl : fallback;
    }

    /** The id of the logged-in member (AuthFilter guarantees that there is one). */
    private static int currentUserId(HttpServletRequest request) {
        UserDTO user = (UserDTO) request.getSession().getAttribute(AuthFilter.LOGIN_USER);
        return user.getUserId();
    }
}
