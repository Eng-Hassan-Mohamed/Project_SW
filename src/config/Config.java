package config;

import models.SystemSettings;

// ---------------------------------------------------------------------
// Config.java - SQL Server connection settings + runtime library rules.
// ---------------------------------------------------------------------
public class Config {

    public static final String CONNECTION_URL =
            "jdbc:sqlserver://localhost:1433;"
            + "databaseName=LibraryDB;"
            + "encrypt=true;"
            + "trustServerCertificate=true;"
            + "sendStringParametersAsUnicode=false;";

    // SQL Server login (scoped to LibraryDB).
    public static final String DB_USER = "library_app";
    public static final String DB_PASSWORD = "LibApp#2026!";

    // Default business rules (used if SystemSettings not yet loaded; kept public for compatibility)
    public static volatile int LOAN_DAYS = 14;
    public static volatile int MAX_ACTIVE_LOANS = 3;
    public static volatile double FINE_PER_DAY = 5.0;
    public static volatile String LIBRARY_NAME = "University Library";

    public static void applySettings(SystemSettings s) {
        if (s == null) return;
        LOAN_DAYS = s.defaultLoanDays;
        MAX_ACTIVE_LOANS = s.maxActiveLoans;
        FINE_PER_DAY = s.finePerDay;
        if (s.libraryName != null && !s.libraryName.trim().isEmpty()) {
            LIBRARY_NAME = s.libraryName.trim();
        }
    }

    public static int getLoanDays() { return LOAN_DAYS; }
    public static int getMaxActiveLoans() { return MAX_ACTIVE_LOANS; }
    public static double getFinePerDay() { return FINE_PER_DAY; }
    public static String getLibraryName() { return LIBRARY_NAME; }
}
