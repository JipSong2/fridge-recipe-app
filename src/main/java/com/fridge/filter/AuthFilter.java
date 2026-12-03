package com.fridge.filter;

import java.io.IOException;

import com.fridge.util.FlashMessage;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Login check for every request except the public paths.
 * Not logged in -> remember the page the user wanted (GET only) -> redirect to /login.
 * Mapped to /* in web.xml, right after EncodingFilter.
 */
public class AuthFilter implements Filter {

    /** Session attribute: the logged-in member (UserDTO without password info). */
    public static final String LOGIN_USER = "loginUser";

    /** Session attribute: the address the user tried to open before logging in. */
    public static final String REDIRECT_AFTER_LOGIN = "redirectAfterLogin";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        String path = uri.substring(req.getContextPath().length());

        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        boolean loggedIn = session != null && session.getAttribute(LOGIN_USER) != null;
        if (loggedIn) {
            chain.doFilter(request, response);
            return;
        }

        // Remember where the user wanted to go (only GET pages, not the root page).
        if ("GET".equalsIgnoreCase(req.getMethod()) && !path.equals("/") && !path.equals("/index.jsp")) {
            String query = req.getQueryString();
            req.getSession().setAttribute(REDIRECT_AFTER_LOGIN, query == null ? uri : uri + "?" + query);
        }
        FlashMessage.warning(req, "로그인이 필요합니다.");
        resp.sendRedirect(req.getContextPath() + "/login");
    }

    /** Paths that can be opened without logging in. */
    private boolean isPublicPath(String path) {
        return path.equals("/login")
                || path.equals("/signup")
                || path.equals("/signup/check")
                || path.startsWith("/css/")
                || path.startsWith("/images/")
                || path.equals("/favicon.ico");
    }
}
