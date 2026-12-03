package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;

import com.fridge.dao.UserDAO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.util.FlashMessage;
import com.fridge.util.PasswordUtil;
import com.fridge.util.ValidationUtil;
import com.google.gson.Gson;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Member handling.
 *   GET  /login, /signup   : show the form (already logged in -> /main)
 *   POST /login            : login
 *   POST /signup           : sign up, then log in automatically
 *   GET  /signup/check     : username duplicate check (JSON), used by the signup page
 *   POST /logout           : logout
 */
@WebServlet(urlPatterns = { "/login", "/signup", "/signup/check", "/logout" })
public class MemberServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW_LOGIN = "/WEB-INF/views/login.jsp";
    private static final String VIEW_SIGNUP = "/WEB-INF/views/signup.jsp";
    private static final Gson GSON = new Gson();

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        switch (request.getServletPath()) {
            case "/login" -> showForm(request, response, VIEW_LOGIN);
            case "/signup" -> showForm(request, response, VIEW_SIGNUP);
            case "/signup/check" -> checkUsername(request, response);
            default -> response.sendRedirect(request.getContextPath() + "/main"); // GET /logout
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        switch (request.getServletPath()) {
            case "/login" -> login(request, response);
            case "/signup" -> signup(request, response);
            case "/logout" -> logout(request, response);
            default -> response.sendRedirect(request.getContextPath() + "/main");
        }
    }

    // ------------------------------------------------------------------ screens

    private void showForm(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/main");
            return;
        }
        request.getRequestDispatcher(view).forward(request, response);
    }

    // ------------------------------------------------------------------ login

    private void login(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = trim(request.getParameter("username"));
        String password = request.getParameter("password");

        if (username.isEmpty() || password == null || password.isEmpty()) {
            forwardWithError(request, response, VIEW_LOGIN, "아이디와 비밀번호를 입력해 주세요.");
            return;
        }

        UserDTO user;
        try {
            user = userDAO.findByUsername(username);
        } catch (SQLException e) {
            throw new ServletException("Database error while logging in", e);
        }

        if (user == null) {
            forwardWithError(request, response, VIEW_LOGIN, "존재하지 않는 아이디입니다.");
            return;
        }
        if (!PasswordUtil.verify(password, user.getSalt(), user.getPasswordHash())) {
            forwardWithError(request, response, VIEW_LOGIN, "비밀번호가 일치하지 않습니다.");
            return;
        }

        startSessionAndRedirect(request, response, user,
                "환영합니다, " + user.getNickname() + "님!", true);
    }

    // ------------------------------------------------------------------ signup

    private void signup(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = trim(request.getParameter("username"));
        String password = request.getParameter("password");
        String passwordConfirm = request.getParameter("passwordConfirm");
        String nickname = trim(request.getParameter("nickname"));

        String error = firstError(
                ValidationUtil.checkUsername(username),
                ValidationUtil.checkPassword(password),
                ValidationUtil.checkPasswordConfirm(password, passwordConfirm),
                ValidationUtil.checkNickname(nickname));

        if (error == null) {
            try {
                if (userDAO.existsByUsername(username)) {
                    error = "이미 사용 중인 아이디입니다.";
                }
            } catch (SQLException e) {
                throw new ServletException("Database error while checking the username", e);
            }
        }
        if (error != null) {
            forwardWithError(request, response, VIEW_SIGNUP, error);
            return;
        }

        String salt = PasswordUtil.generateSalt();
        UserDTO newUser = new UserDTO();
        newUser.setUsername(username);
        newUser.setSalt(salt);
        newUser.setPasswordHash(PasswordUtil.hash(password, salt));
        newUser.setNickname(nickname);

        try {
            newUser.setUserId(userDAO.insert(newUser));
        } catch (SQLIntegrityConstraintViolationException e) {
            // Someone else took the same username between the check and the insert.
            forwardWithError(request, response, VIEW_SIGNUP, "이미 사용 중인 아이디입니다.");
            return;
        } catch (SQLException e) {
            throw new ServletException("Database error while signing up", e);
        }

        startSessionAndRedirect(request, response, newUser,
                "가입이 완료되었습니다. 환영합니다, " + nickname + "님!", false);
    }

    // ------------------------------------------------------------------ username check (JSON)

    private void checkUsername(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = trim(request.getParameter("username"));
        boolean available = false;
        String message = ValidationUtil.checkUsername(username);

        if (message == null) {
            try {
                if (userDAO.existsByUsername(username)) {
                    message = "이미 사용 중인 아이디입니다.";
                } else {
                    available = true;
                    message = "사용 가능한 아이디입니다.";
                }
            } catch (SQLException e) {
                throw new ServletException("Database error while checking the username", e);
            }
        }

        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write(GSON.toJson(Map.of("available", available, "message", message)));
    }

    // ------------------------------------------------------------------ logout

    private void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        FlashMessage.success(request, "로그아웃되었습니다."); // creates a new session for the message
        response.sendRedirect(request.getContextPath() + "/login");
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Stores the member in the session and redirects.
     * The session id is changed first (prevents session fixation).
     *
     * @param useSavedTarget true: go to the page the user wanted before logging in (login),
     *                       false: always go to /main (signup)
     */
    private void startSessionAndRedirect(HttpServletRequest request, HttpServletResponse response,
            UserDTO user, String welcomeMessage, boolean useSavedTarget) throws IOException {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute(AuthFilter.LOGIN_USER, user.toSessionUser());

        String target = (String) session.getAttribute(AuthFilter.REDIRECT_AFTER_LOGIN);
        session.removeAttribute(AuthFilter.REDIRECT_AFTER_LOGIN);

        String contextPath = request.getContextPath();
        if (!useSavedTarget || !ValidationUtil.isSafeInternalPath(target, contextPath)) {
            target = contextPath + "/main";
        }

        FlashMessage.success(request, welcomeMessage);
        response.sendRedirect(target);
    }

    /** Shows the form again with an error message (the typed username/nickname stay via ${param.xxx}). */
    private void forwardWithError(HttpServletRequest request, HttpServletResponse response,
            String view, String message) throws ServletException, IOException {
        FlashMessage.showNow(request, "danger", message);
        request.getRequestDispatcher(view).forward(request, response);
    }

    private boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(AuthFilter.LOGIN_USER) != null;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String firstError(String... errors) {
        for (String error : errors) {
            if (error != null) {
                return error;
            }
        }
        return null;
    }
}
