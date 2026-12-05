package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.fridge.dao.FridgeDAO;
import com.fridge.dao.RecipeDAO;
import com.fridge.dto.FridgeItemDTO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.util.FlashMessage;
import com.fridge.util.IngredientMatcher;
import com.fridge.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * (/fridge) The ingredients a member has at home.
 *   GET  /fridge                    : list + add form + quick tags
 *   POST /fridge  action=add  name  : add an ingredient (typed or from a quick tag)
 *   POST /fridge  action=delete id  : remove one ingredient
 *   POST /fridge  action=deleteSelected ids (several, from the check boxes) : remove the checked ingredients
 *   POST /fridge  action=deleteAll  : empty the fridge
 * (deleting asks no confirmation)
 * Changes are POST, then redirect to the list (so a page reload does not repeat them).
 * Only the logged-in member's own rows are touched (user_id comes from the session).
 */
@WebServlet("/fridge")
public class FridgeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** Frequently used ingredients (quick tag buttons). */
    private static final List<String> QUICK_TAGS = List.of("계란", "두부", "김치", "대파", "양파", "감자", "스팸");

    /** At most this many ids of one "delete selected" request are used. */
    private static final int MAX_SELECTED = 200;

    private final FridgeDAO fridgeDAO;
    private final RecipeDAO recipeDAO;

    /** Used by Tomcat. */
    public FridgeServlet() {
        this(new FridgeDAO());
    }

    /** Lets tests use another DAO (package-private on purpose). */
    FridgeServlet(FridgeDAO fridgeDAO) {
        this(fridgeDAO, new RecipeDAO());
    }

    /** Lets tests use other DAOs (package-private on purpose). */
    FridgeServlet(FridgeDAO fridgeDAO, RecipeDAO recipeDAO) {
        this.fridgeDAO = fridgeDAO;
        this.recipeDAO = recipeDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = currentUserId(request);

        List<FridgeItemDTO> items;
        try {
            items = fridgeDAO.findByUser(userId);
        } catch (SQLException e) {
            throw new ServletException("Database error while loading the fridge", e);
        }

        // names already in the fridge: the quick tags of these are shown as "already added"
        Set<String> ownedNames = new HashSet<>();
        for (FridgeItemDTO item : items) {
            ownedNames.add(item.getIngredientName());
        }

        request.setAttribute("items", items);
        request.setAttribute("ownedNames", ownedNames);
        request.setAttribute("quickTags", QUICK_TAGS);
        request.getRequestDispatcher("/WEB-INF/views/fridge.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = currentUserId(request);
        String action = request.getParameter("action");

        if ("add".equals(action)) {
            add(request, userId);
        } else if ("delete".equals(action)) {
            delete(request, userId);
        } else if ("deleteSelected".equals(action)) {
            deleteSelected(request, userId);
        } else if ("deleteAll".equals(action)) {
            deleteAll(request, userId);
        }
        response.sendRedirect(request.getContextPath() + "/fridge");
    }

    // ------------------------------------------------------------------ actions

    private void add(HttpServletRequest request, int userId) throws ServletException {
        // the only cleaning of fridge input: all spaces are removed (design 4.4)
        String name = ValidationUtil.normalizeIngredient(request.getParameter("name"));
        String error = ValidationUtil.checkIngredientName(name);
        if (error != null) { FlashMessage.error(request, error); return; }
        try {
            fridgeDAO.insert(userId, name);
            if (isUnknownIngredient(name)) {
                // saved anyway, but the member is told that it will not be used for recommendations
                FlashMessage.warning(request, "'" + name + "'을(를) 냉장고에 넣었습니다. 다만 레시피 재료 중 같은 이름을 "
                        + "찾지 못해 추천에 반영되지 않을 수 있어요. 오타가 아닌지 확인해 주세요.");
            } else {
                FlashMessage.success(request, "'" + name + "'을(를) 냉장고에 넣었습니다.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            FlashMessage.warning(request, "'" + name + "'은(는) 이미 냉장고에 있습니다.");
        } catch (SQLException e) {
            throw new ServletException("Database error while adding an ingredient", e);
        }
    }

    private void delete(HttpServletRequest request, int userId) throws ServletException {
        int fridgeId;
        try {
            fridgeId = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            FlashMessage.error(request, "잘못된 요청입니다.");
            return;
        }

        try {
            if (fridgeDAO.delete(userId, fridgeId)) {
                FlashMessage.success(request, "냉장고에서 재료를 뺐습니다.");
            } else {
                FlashMessage.warning(request, "이미 삭제되었거나 존재하지 않는 재료입니다.");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while deleting an ingredient", e);
        }
    }

    private void deleteSelected(HttpServletRequest request, int userId) throws ServletException {
        // the checked boxes arrive as several "ids" values; anything that is not a positive number is ignored
        Set<Integer> ids = new LinkedHashSet<>();
        String[] values = request.getParameterValues("ids");
        if (values != null) {
            for (String value : values) {
                try {
                    int id = Integer.parseInt(value.trim());
                    if (id > 0) {
                        ids.add(id);
                    }
                } catch (NumberFormatException e) {
                    // ignore
                }
                if (ids.size() >= MAX_SELECTED) {
                    break;
                }
            }
        }
        if (ids.isEmpty()) {
            FlashMessage.warning(request, "삭제할 재료를 선택해 주세요.");
            return;
        }

        try {
            int deleted = fridgeDAO.deleteSelected(userId, new ArrayList<>(ids));
            if (deleted > 0) {
                FlashMessage.success(request, deleted + "개 재료를 냉장고에서 뺐습니다.");
            } else {
                FlashMessage.warning(request, "이미 삭제되었거나 존재하지 않는 재료입니다.");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while deleting the selected ingredients", e);
        }
    }

    private void deleteAll(HttpServletRequest request, int userId) throws ServletException {
        try {
            int deleted = fridgeDAO.deleteAll(userId);
            if (deleted > 0) {
                FlashMessage.success(request, "냉장고를 비웠습니다. (" + deleted + "개 삭제)");
            } else {
                FlashMessage.info(request, "냉장고가 이미 비어 있습니다.");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while emptying the fridge", e);
        }
    }

    // ------------------------------------------------------------------ helpers

    /**
     * True if no ingredient of the saved recipes matches this name (same rule as the recommendation).
     * Returns false when the check cannot be done (no recipes synchronized yet, or a database error),
     * so that a failing check never disturbs adding an ingredient.
     */
    private boolean isUnknownIngredient(String name) {
        try {
            List<String> known = recipeDAO.findDistinctIngredientNames();
            if (known.isEmpty()) {
                return false; // nothing synchronized yet: nothing to compare with
            }
            List<String> fridge = List.of(IngredientMatcher.canonical(name));
            for (String recipeIngredient : known) {
                if (IngredientMatcher.matchesAny(fridge, recipeIngredient)) {
                    return false;
                }
            }
            return true;
        } catch (SQLException | RuntimeException e) {
            return false;
        }
    }

    /** The id of the logged-in member (AuthFilter guarantees that there is one). */
    private static int currentUserId(HttpServletRequest request) {
        UserDTO user = (UserDTO) request.getSession().getAttribute(AuthFilter.LOGIN_USER);
        return user.getUserId();
    }
}
