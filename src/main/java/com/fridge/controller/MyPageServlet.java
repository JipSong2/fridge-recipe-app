package com.fridge.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.fridge.dao.UserDAO;
import com.fridge.dto.UserDTO;
import com.fridge.filter.AuthFilter;
import com.fridge.util.FlashMessage;
import com.fridge.util.PasswordUtil;
import com.fridge.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * (/mypage) The member's own account.
 *   GET  /mypage                                    : account page
 *   POST action=updateNickname nickname             : change the nickname (the login id cannot be changed)
 *   POST action=changePassword currentPassword newPassword newPasswordConfirm
 *   POST action=withdraw password                   : delete the account (after the password was checked)
 * The member is always the logged-in one (user id from the session, never from the request).
 * Changes are POST, then redirect.
 */
@WebServlet("/mypage")
public class MyPageServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO;

    /** Used by Tomcat. */
    public MyPageServlet() {
        this(new UserDAO());
    }

    /** Lets tests use another DAO (package-private on purpose). */
    MyPageServlet(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserDTO account = loadAccount(request);
        if (account == null) {
            endSessionBecauseAccountIsGone(request, response);
            return;
        }
        // only what the page needs: no password hash or salt
        request.setAttribute("account", account.toSessionUser());
        request.getRequestDispatcher("/WEB-INF/views/mypage.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String myPage = request.getContextPath() + "/mypage";

        if ("updateNickname".equals(action)) {
            updateNickname(request);
        } else if ("changePassword".equals(action)) {
            changePassword(request);
        } else if ("withdraw".equals(action)) {
            if (withdraw(request)) {
                response.sendRedirect(request.getContextPath() + "/login");
                return;
            }
        }
        response.sendRedirect(myPage);
    }

    // ------------------------------------------------------------------ actions

    private void updateNickname(HttpServletRequest request) throws ServletException {
        String nickname = request.getParameter("nickname") == null ? "" : request.getParameter("nickname").trim();
        String error = ValidationUtil.checkNickname(nickname);
        if (error != null) {
            FlashMessage.error(request, error);
            return;
        }

        UserDTO sessionUser = sessionUser(request);
        try {
            if (!userDAO.updateNickname(sessionUser.getUserId(), nickname)) {
                FlashMessage.error(request, "회원 정보를 찾을 수 없습니다.");
                return;
            }
        } catch (SQLException e) {
            throw new ServletException("Database error while changing the nickname", e);
        }

        // the name in the top bar changes at once
        sessionUser.setNickname(nickname);
        request.getSession().setAttribute(AuthFilter.LOGIN_USER, sessionUser);
        FlashMessage.success(request, "닉네임을 '" + nickname + "'(으)로 바꿨습니다.");
    }

    private void changePassword(HttpServletRequest request) throws ServletException {
        String current = request.getParameter("currentPassword");
        String newPassword = request.getParameter("newPassword");
        String confirm = request.getParameter("newPasswordConfirm");

        UserDTO account = loadAccount(request);
        if (account == null) {
            FlashMessage.error(request, "회원 정보를 찾을 수 없습니다.");
            return;
        }
        if (current == null || !PasswordUtil.verify(current, account.getSalt(), account.getPasswordHash())) {
            FlashMessage.error(request, "현재 비밀번호가 일치하지 않습니다.");
            return;
        }

        String error = firstError(
                ValidationUtil.checkPassword(newPassword),
                ValidationUtil.checkPasswordConfirm(newPassword, confirm));
        if (error == null && newPassword.equals(current)) {
            error = "새 비밀번호가 현재 비밀번호와 같습니다. 다른 비밀번호를 입력해 주세요.";
        }
        if (error != null) {
            FlashMessage.error(request, error);
            return;
        }

        String salt = PasswordUtil.generateSalt();
        try {
            userDAO.updatePassword(account.getUserId(), PasswordUtil.hash(newPassword, salt), salt);
        } catch (SQLException e) {
            throw new ServletException("Database error while changing the password", e);
        }
        request.changeSessionId(); // the credentials changed: the session gets a new id
        FlashMessage.success(request, "비밀번호를 바꿨습니다. 다음 로그인부터 새 비밀번호를 사용하세요.");
    }

    /**
     * Deletes the account after checking the password. The database deletes the fridge and the favorites too.
     *
     * @return true if the account was deleted (the session is ended and the member goes to the login page)
     */
    private boolean withdraw(HttpServletRequest request) throws ServletException {
        String password = request.getParameter("password");
        UserDTO account = loadAccount(request);
        if (account == null) {
            FlashMessage.error(request, "회원 정보를 찾을 수 없습니다.");
            return false;
        }
        if (password == null || !PasswordUtil.verify(password, account.getSalt(), account.getPasswordHash())) {
            FlashMessage.error(request, "비밀번호가 일치하지 않아 탈퇴하지 못했습니다.");
            return false;
        }

        try {
            userDAO.delete(account.getUserId());
        } catch (SQLException e) {
            throw new ServletException("Database error while deleting the account", e);
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        FlashMessage.success(request, "회원 탈퇴가 완료되었습니다. 그동안 이용해 주셔서 감사합니다."); // shown on the login page
        return true;
    }

    // ------------------------------------------------------------------ helpers

    /** The logged-in member as stored in the database (with hash and salt), or null if the row is gone. */
    private UserDTO loadAccount(HttpServletRequest request) throws ServletException {
        try {
            return userDAO.findById(sessionUser(request).getUserId());
        } catch (SQLException e) {
            throw new ServletException("Database error while loading the account", e);
        }
    }

    private static UserDTO sessionUser(HttpServletRequest request) {
        return (UserDTO) request.getSession().getAttribute(AuthFilter.LOGIN_USER);
    }

    /** The account no longer exists (deleted elsewhere): leave the session and go to the login page. */
    private static void endSessionBecauseAccountIsGone(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        FlashMessage.warning(request, "회원 정보를 찾을 수 없어 로그아웃되었습니다.");
        response.sendRedirect(request.getContextPath() + "/login");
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
