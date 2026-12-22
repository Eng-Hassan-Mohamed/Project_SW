package services;

/**
 * Shared string and field validation helpers used across services (DRY).
 */
public final class ValidationUtils {

    private ValidationUtils() {}

    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static boolean allDigits(String value) {
        if (value == null) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch < '0' || ch > '9') {
                return false;
            }
        }
        return true;
    }

    public static void validateUsername(String username) {
        if (username.length() < ValidationConstants.MIN_USERNAME_LENGTH
                || username.length() > ValidationConstants.MAX_USERNAME_LENGTH) {
            throw new BusinessError("Username must be "
                    + ValidationConstants.MIN_USERNAME_LENGTH + "-"
                    + ValidationConstants.MAX_USERNAME_LENGTH + " characters.");
        }
        if (username.contains(" ")) {
            throw new BusinessError("Username cannot contain spaces.");
        }
    }

    public static void validateEmailFormat(String email, boolean requireDot, String errorMessage) {
        if (email.isEmpty()) {
            return;
        }
        boolean hasAt = email.contains("@");
        boolean hasDot = !requireDot || email.contains(".");
        if (!hasAt || !hasDot) {
            throw new BusinessError(errorMessage);
        }
    }

    public static void validatePhoneFormat(String phone, String errorMessage) {
        if (phone.isEmpty()) {
            return;
        }
        if (!allDigits(phone)
                || phone.length() < ValidationConstants.MIN_PHONE_LENGTH
                || phone.length() > ValidationConstants.MAX_PHONE_LENGTH) {
            throw new BusinessError(errorMessage);
        }
    }
}
