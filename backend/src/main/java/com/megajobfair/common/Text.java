package com.megajobfair.common;

/** Small helpers for user-typed text. */
public final class Text {

    private Text() {
    }

    /** "%text%" in lower case for LIKE searches; "%%" (everything) when the text is empty. */
    public static String likePattern(String search) {
        String s = search == null ? "" : search.trim().toLowerCase();
        // the user's own % and _ must not act as wildcards
        s = s.replace("\\", "").replace("%", "").replace("_", "");
        return "%" + s + "%";
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
