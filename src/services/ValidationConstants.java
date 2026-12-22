package services;

/**
 * Shared validation constants extracted to eliminate magic numbers across services.
 */
public final class ValidationConstants {

    public static final int MAX_ISBN_LENGTH = 20;
    public static final int MIN_PUBLISH_YEAR = 1000;
    public static final int MAX_PUBLISH_YEAR = 2100;
    public static final int MIN_BOOK_COPIES = 1;

    public static final int MIN_PHONE_LENGTH = 7;
    public static final int MAX_PHONE_LENGTH = 15;

    public static final int MIN_USERNAME_LENGTH = 3;
    public static final int MAX_USERNAME_LENGTH = 50;
    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int SESSION_TOKEN_BYTES = 24;

    public static final int MIN_LOAN_DAYS = 1;
    public static final int MAX_LOAN_DAYS = 365;
    public static final int MIN_ACTIVE_LOANS_LIMIT = 1;
    public static final int MAX_ACTIVE_LOANS_LIMIT = 50;
    public static final double MIN_FINE_PER_DAY = 0.0;
    public static final double MAX_FINE_PER_DAY = 10000.0;

    private ValidationConstants() {}
}
