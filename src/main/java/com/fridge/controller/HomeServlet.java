package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.fridge.dao.FridgeDAO;
import com.fridge.dao.RecipeDAO;
import com.fridge.dao.StatsDAO;
import com.fridge.dto.RecipeDTO;
import com.fridge.dto.StatsDTO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.service.RecommendService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * (/main) The dashboard: recipe statistics, the member's fridge and favorite counts,
 * and a preview of the 3 best recipes for the member's fridge.
 *
 * The preview uses the same "basic seasonings are at home" setting as the list (session "assumeBasic").
 * Special cases: no recipes yet -> synchronization hint; empty fridge -> a hint with a link to the fridge.
 */
@WebServlet("/main")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int PREVIEW_COUNT = 3;

    private final StatsDAO statsDAO;
    private final RecipeDAO recipeDAO;
    private final FridgeDAO fridgeDAO;

    /** Used by Tomcat. */
    public HomeServlet() {
        this(new StatsDAO(), new RecipeDAO(), new FridgeDAO());
    }

    /** Lets tests use other DAOs (package-private on purpose). */
    HomeServlet(StatsDAO statsDAO, RecipeDAO recipeDAO, FridgeDAO fridgeDAO) {
        this.statsDAO = statsDAO;
        this.recipeDAO = recipeDAO;
        this.fridgeDAO = fridgeDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        UserDTO user = (UserDTO) session.getAttribute(AuthFilter.LOGIN_USER);

        Object saved = session.getAttribute(RecommendServlet.SESSION_ASSUME_BASIC);
        boolean assumeBasic = saved == null || (Boolean) saved;

        try {
            StatsDTO stats = statsDAO.load(user.getUserId());
            request.setAttribute("stats", stats);
            request.setAttribute("assumeBasic", assumeBasic);
            request.setAttribute("currentUrl", request.getRequestURI()); // "back" from a detail page returns here

            if (stats.getTotalRecipes() == 0) {
                request.setAttribute("noRecipes", true);          // nothing synchronized yet
            } else if (stats.getFridgeCount() == 0) {
                request.setAttribute("emptyFridge", true);        // nothing to match with
            } else {
                List<String> fridgeNames = fridgeDAO.findNamesByUser(user.getUserId());
                List<RecipeDTO> candidates = recipeDAO.search(null, null, null);
                List<RecipeDTO> top = RecommendService.recommend(candidates, fridgeNames,
                        new RecommendService.Options(assumeBasic, 0, RecommendService.SORT_MATCH, 1, PREVIEW_COUNT))
                        .getRecipes();
                request.setAttribute("topRecipes", top);
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while building the dashboard", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/main.jsp").forward(request, response);
    }
}
