package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.fridge.dao.FavoriteDAO;
import com.fridge.dao.FridgeDAO;
import com.fridge.dao.RecipeDAO;
import com.fridge.dto.RecipeDTO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.service.RecommendService;
import com.fridge.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * (/detail?id=N&returnUrl=...) One recipe: image, calories, ingredients split into
 * owned / missing / "basic seasoning assumed", cooking steps.
 *
 * - The same "basic seasonings are at home" setting as the list is used (session "assumeBasic", ON at first).
 * - returnUrl is where "back to the list" goes; it is used only if it stays inside this web application.
 * - An unknown recipe number shows an alert ("존재하지 않는 레시피입니다.") and goes back to the previous page.
 */
@WebServlet("/detail")
public class RecipeDetailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final RecipeDAO recipeDAO;
    private final FridgeDAO fridgeDAO;
    private final FavoriteDAO favoriteDAO;

    /** Used by Tomcat. */
    public RecipeDetailServlet() {
        this(new RecipeDAO(), new FridgeDAO(), new FavoriteDAO());
    }

    /** Lets tests use other DAOs (package-private on purpose). */
    RecipeDetailServlet(RecipeDAO recipeDAO, FridgeDAO fridgeDAO, FavoriteDAO favoriteDAO) {
        this.recipeDAO = recipeDAO;
        this.fridgeDAO = fridgeDAO;
        this.favoriteDAO = favoriteDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        UserDTO user = (UserDTO) session.getAttribute(AuthFilter.LOGIN_USER);

        int recipeId = parseId(request.getParameter("id"));
        RecipeDTO recipe;
        List<String> fridgeNames;
        boolean favorite = false;
        try {
            recipe = recipeId > 0 ? recipeDAO.findById(recipeId) : null;
            fridgeNames = recipe == null ? List.of() : fridgeDAO.findNamesByUser(user.getUserId());
            if (recipe != null) {
                favorite = favoriteDAO.isFavorite(user.getUserId(), recipeId);
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while loading the recipe", e);
        }

        if (recipe == null) {
            request.setAttribute("alertMessage", "존재하지 않는 레시피입니다.");
            request.setAttribute("fallbackUrl", request.getContextPath() + "/recommend");
            request.getRequestDispatcher("/WEB-INF/views/common/alert-back.jsp").forward(request, response);
            return;
        }

        // the same setting as the list page (ON when it was never changed)
        Object saved = session.getAttribute(RecommendServlet.SESSION_ASSUME_BASIC);
        boolean assumeBasic = saved == null || (Boolean) saved;

        RecommendService.evaluate(recipe, RecommendService.canonicalNames(fridgeNames), assumeBasic);

        request.setAttribute("recipe", recipe);
        request.setAttribute("assumeBasic", assumeBasic);
        request.setAttribute("emptyFridge", fridgeNames.isEmpty());
        request.setAttribute("backUrl", backUrl(request));
        request.setAttribute("favorite", favorite);
        request.setAttribute("currentUrl", currentUrl(request)); // the favorite button returns to this very page
        request.getRequestDispatcher("/WEB-INF/views/detail.jsp").forward(request, response);
    }

    // ------------------------------------------------------------------ helpers

    /** The recipe number, or -1 if it is missing or not a number. */
    private static int parseId(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (RuntimeException e) { // null or not a number
            return -1;
        }
    }

    private static String currentUrl(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
    }

    /** Where "back to the list" goes: returnUrl if it is inside this web application, else the plain list. */
    private static String backUrl(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String returnUrl = request.getParameter("returnUrl");
        if (ValidationUtil.isSafeInternalPath(returnUrl, contextPath)) {
            return returnUrl;
        }
        return contextPath + "/recommend";
    }
}
