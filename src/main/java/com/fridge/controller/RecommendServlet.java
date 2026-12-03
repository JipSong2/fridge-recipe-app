package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import com.fridge.dao.FavoriteDAO;
import com.fridge.dao.FridgeDAO;
import com.fridge.dao.RecipeDAO;
import com.fridge.dto.RecipeDTO;
import com.fridge.dto.RecommendResultDTO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.service.RecommendService;
import com.fridge.util.ConfigLoader;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * (/recommend) Recommendation list: search, filters, sorting, paging.
 * Read-only (GET). The member's own fridge is read with the user_id from the session.
 *
 * Parameters (all optional): keyword, category, cookingMethod, sort (match|calorie), minRate (0|30|50|70|100),
 * page, and from the filter form: filtered=1 + assumeBasic (checkbox).
 *
 * The checkbox "basic seasonings are at home" is kept in the session ("assumeBasic", ON at first),
 * so that other pages (detail) use the same setting.
 */
@WebServlet("/recommend")
public class RecommendServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** Session attribute: true when basic seasonings are assumed to be at home. */
    public static final String SESSION_ASSUME_BASIC = "assumeBasic";

    private static final Set<Integer> MIN_RATES = Set.of(0, 30, 50, 70, 100);
    private static final int MAX_TEXT_LENGTH = 50;

    private final RecipeDAO recipeDAO;
    private final FridgeDAO fridgeDAO;
    private final FavoriteDAO favoriteDAO;

    /** Used by Tomcat. */
    public RecommendServlet() {
        this(new RecipeDAO(), new FridgeDAO(), new FavoriteDAO());
    }

    /** Lets tests use other DAOs (package-private on purpose). */
    RecommendServlet(RecipeDAO recipeDAO, FridgeDAO fridgeDAO, FavoriteDAO favoriteDAO) {
        this.recipeDAO = recipeDAO;
        this.fridgeDAO = fridgeDAO;
        this.favoriteDAO = favoriteDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        UserDTO user = (UserDTO) session.getAttribute(AuthFilter.LOGIN_USER);

        // ---- conditions (everything is checked / corrected here)
        String keyword = text(request.getParameter("keyword"));
        String category = text(request.getParameter("category"));
        String cookingMethod = text(request.getParameter("cookingMethod"));
        String sort = RecommendService.SORT_CALORIE.equals(request.getParameter("sort"))
                ? RecommendService.SORT_CALORIE : RecommendService.SORT_MATCH;
        int minRate = minRate(request.getParameter("minRate"));
        int page = positiveInt(request.getParameter("page"), 1);
        boolean assumeBasic = resolveAssumeBasic(request, session);

        request.setAttribute("keyword", keyword);
        request.setAttribute("category", category);
        request.setAttribute("cookingMethod", cookingMethod);
        request.setAttribute("sort", sort);
        request.setAttribute("minRate", minRate);
        request.setAttribute("assumeBasic", assumeBasic);
        request.setAttribute("currentUrl", currentUrl(request)); // for "back to the list" links later

        try {
            request.setAttribute("categories", recipeDAO.findCategories());
            request.setAttribute("cookingMethods", recipeDAO.findCookingMethods());

            if (recipeDAO.countAll() == 0) {
                request.setAttribute("noRecipes", true);          // nothing synchronized yet
            } else {
                List<String> fridgeNames = fridgeDAO.findNamesByUser(user.getUserId());
                if (fridgeNames.isEmpty()) {
                    request.setAttribute("emptyFridge", true);    // nothing to match with
                } else {
                    List<RecipeDTO> candidates = recipeDAO.search(keyword, category, cookingMethod);
                    int pageSize = ConfigLoader.getInt("page.size", 10);
                    RecommendResultDTO result = RecommendService.recommend(candidates, fridgeNames,
                            new RecommendService.Options(assumeBasic, minRate, sort, page, pageSize));
                    request.setAttribute("result", result);
                    // which recipes are already favorites (the button shows "추가" or "해제")
                    request.setAttribute("favoriteIds", favoriteDAO.findRecipeIdsByUser(user.getUserId()));
                }
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while building the recommendation list", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/recommend.jsp").forward(request, response);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * The filter form sends filtered=1. An unchecked checkbox sends nothing, so "form sent without
     * assumeBasic" means OFF. Without the form (first visit, page buttons) the saved value is used (ON at first).
     */
    private static boolean resolveAssumeBasic(HttpServletRequest request, HttpSession session) {
        if (request.getParameter("filtered") != null) {
            boolean value = request.getParameter("assumeBasic") != null;
            session.setAttribute(SESSION_ASSUME_BASIC, value);
            return value;
        }
        Object saved = session.getAttribute(SESSION_ASSUME_BASIC);
        return saved == null || (Boolean) saved;
    }

    private static String text(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > MAX_TEXT_LENGTH ? trimmed.substring(0, MAX_TEXT_LENGTH) : trimmed;
    }

    private static int minRate(String value) {
        int rate = positiveInt(value, 0);
        return MIN_RATES.contains(rate) ? rate : 0;
    }

    private static int positiveInt(String value, int fallback) {
        try {
            int number = Integer.parseInt(value.trim());
            return number >= 0 ? number : fallback;
        } catch (RuntimeException e) { // null or not a number
            return fallback;
        }
    }

    private static String currentUrl(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
    }
}
