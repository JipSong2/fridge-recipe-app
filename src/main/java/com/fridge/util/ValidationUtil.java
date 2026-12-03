package com.fridge.util;

import java.util.regex.Pattern;

/**
 * Input validation rules in one place.
 * check* methods return an error message (Korean, shown to the user) or null when the value is valid.
 */
public final class ValidationUtil {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    private static final Pattern INGREDIENT = Pattern.compile("^[가-힣A-Za-z0-9]{1,20}$");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\u3000]+");

    public static final int PASSWORD_MIN_LENGTH = 8;
    public static final int MEMO_MAX_LENGTH = 300;

    private ValidationUtil() {
    }

    /** Username: English letters and digits, 4-20 characters. */
    public static String checkUsername(String username) {
        if (username == null || !USERNAME.matcher(username).matches()) {
            return "아이디는 영문·숫자 4~20자로 입력해 주세요.";
        }
        return null;
    }

    /** Password: at least 8 characters. */
    public static String checkPassword(String password) {
        if (password == null || password.length() < PASSWORD_MIN_LENGTH) {
            return "비밀번호는 " + PASSWORD_MIN_LENGTH + "자 이상 입력해 주세요.";
        }
        return null;
    }

    /** Password confirmation must match. */
    public static String checkPasswordConfirm(String password, String confirm) {
        if (password == null || !password.equals(confirm)) {
            return "비밀번호 확인이 일치하지 않습니다.";
        }
        return null;
    }

    /** Nickname: 2-20 characters (leading/trailing spaces are ignored). */
    public static String checkNickname(String nickname) {
        if (nickname == null) {
            return "닉네임은 2~20자로 입력해 주세요.";
        }
        String trimmed = nickname.trim();
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < 2 || length > 20) {
            return "닉네임은 2~20자로 입력해 주세요.";
        }
        return null;
    }

    /** Removes every whitespace (including full-width space). This is the only normalization for fridge input. */
    public static String normalizeIngredient(String raw) {
        return raw == null ? "" : WHITESPACE.matcher(raw).replaceAll("");
    }

    /** Ingredient name (already normalized): 1-20 characters of Korean letters, English letters, digits. */
    public static String checkIngredientName(String normalized) {
        if (normalized == null || !INGREDIENT.matcher(normalized).matches()) {
            return "식재료명은 공백 제외 1~20자의 한글·영문·숫자만 입력할 수 있습니다.";
        }
        return null;
    }

    /** Memo: up to 300 characters (null or empty is allowed). */
    public static String checkMemo(String memo) {
        if (memo != null && memo.codePointCount(0, memo.length()) > MEMO_MAX_LENGTH) {
            return "메모는 " + MEMO_MAX_LENGTH + "자 이내로 입력해 주세요.";
        }
        return null;
    }

    /**
     * Checks that a path (for example a redirect target) stays inside this web application,
     * which prevents open-redirect attacks.
     *
     * @param path        value such as "/fridge-recipe-app/recommend?page=2"
     * @param contextPath value of request.getContextPath() (may be empty)
     */
    public static boolean isSafeInternalPath(String path, String contextPath) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        if (path.indexOf('\r') >= 0 || path.indexOf('\n') >= 0 || path.indexOf('\\') >= 0) {
            return false;
        }
        if (!path.startsWith("/") || path.startsWith("//")) {
            return false;
        }
        String base = (contextPath == null) ? "" : contextPath;
        return path.equals(base) || path.startsWith(base + "/");
    }
}
