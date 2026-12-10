package utilities;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

public final class StringUtils {
    private StringUtils() {
        // utility class: no objects
    }

    /** Email check written with String methods only. */
    public static boolean isValidEmail(String email) {
        if (email == null || email.length() < 5 || email.contains(" ")) {
            return false;
        }
        int at = email.indexOf('@');
        if (at < 1 || at != email.lastIndexOf('@')) {
            return false;
        }
        String domain = email.substring(at + 1);
        return domain.indexOf('.') > 0 && !domain.endsWith(".") && !domain.contains("..");
    }

    /** "  aSha   RAO " becomes "Asha Rao". */
    public static String toTitleCase(String text) {
        StringBuilder result = new StringBuilder();
        boolean startOfWord = true;
        for (char c : text.trim().toCharArray()) {
            if (Character.isWhitespace(c)) {
                if (!startOfWord) {
                    result.append(' ');
                }
                startOfWord = true;
            } else {
                result.append(startOfWord ? Character.toUpperCase(c) : Character.toLowerCase(c));
                startOfWord = false;
            }
        }
        return result.toString();
    }

    /** Capital first letter and a full stop at the end. */
    public static String formatAnnouncement(String raw) {
        String text = raw.trim();
        if (text.isEmpty()) {
            return text;
        }
        char[] letters = text.toCharArray();
        letters[0] = Character.toUpperCase(letters[0]);
        text = new String(letters);             // String constructor: from a char array
        char last = text.charAt(text.length() - 1);
        return (last == '.' || last == '!' || last == '?') ? text : text.concat(".");
    }

    public static boolean containsIgnoreCase(String text, String keyword) {
        return text.toLowerCase().contains(keyword.trim().toLowerCase());
    }

    /** Salted SHA-256. Good for a course project; real systems use bcrypt or similar. */
    public static String hashPassword(String userId, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((userId + ":" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /** Joins fields with '|', escaping any '|', '\' or line break typed by a user. */
    public static String encode(Object... fields) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                line.append('|');
            }
            String field = String.valueOf(fields[i]);
            line.append(field.replace("\\", "\\\\").replace("|", "\\p")
                    .replace("\n", "\\n").replace("\r", ""));
        }
        return line.toString();
    }

    /** Reverse of encode. */
    public static String[] decode(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '|') {
                fields.add(current.toString());
                current.setLength(0);
            } else if (c == '\\' && i + 1 < line.length()) {
                char next = line.charAt(++i);
                current.append(next == 'p' ? '|' : next == 'n' ? '\n' : next);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }
}
