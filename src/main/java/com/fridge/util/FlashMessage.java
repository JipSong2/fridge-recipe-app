package com.fridge.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * One-time messages shown on the next screen (inside a Bootstrap alert).
 *
 * - success/error/warning/info : stored in the SESSION. Use before a redirect (POST -> redirect -> GET).
 * - showNow                    : stored in the REQUEST. Use when you forward to a JSP in the same request.
 *
 * The JSP (header.jsp) shows the message and removes it from the session with JSTL.
 * "type" is a Bootstrap alert color name: success, danger, warning, info.
 */
public final class FlashMessage {

    public static final String MESSAGE_ATTR = "flashMessage";
    public static final String TYPE_ATTR = "flashType";

    private FlashMessage() {
    }

    public static void success(HttpServletRequest request, String message) {
        saveInSession(request, "success", message);
    }

    public static void error(HttpServletRequest request, String message) {
        saveInSession(request, "danger", message);
    }

    public static void warning(HttpServletRequest request, String message) {
        saveInSession(request, "warning", message);
    }

    public static void info(HttpServletRequest request, String message) {
        saveInSession(request, "info", message);
    }

    /** For forward: the message is available only in the current request. */
    public static void showNow(HttpServletRequest request, String type, String message) {
        request.setAttribute(MESSAGE_ATTR, message);
        request.setAttribute(TYPE_ATTR, type);
    }

    private static void saveInSession(HttpServletRequest request, String type, String message) {
        request.getSession().setAttribute(MESSAGE_ATTR, message);
        request.getSession().setAttribute(TYPE_ATTR, type);
    }
}
