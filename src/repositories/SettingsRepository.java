package repositories;

import java.util.HashMap;
import java.util.List;

import db.Database;
import models.SystemSettings;

/**
 * Data access for dbo.SystemSettings (single-row configuration table).
 */
public class SettingsRepository implements ISettingsRepository {

    public SystemSettings get() {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT LibraryName, LibraryEmail, LibraryPhone, LibraryAddress, "
                + "       DefaultLoanDays, MaxActiveLoans, FinePerDay, "
                + "       ISNULL(CONVERT(VARCHAR(19), UpdatedAt, 120), '') AS UpdatedAt "
                + "FROM SystemSettings WHERE SettingId = 1");
        SystemSettings s = new SystemSettings();
        if (rows.isEmpty()) {
            return s;
        }
        HashMap<String, String> r = rows.get(0);
        s.libraryName = Database.toStr(r, "LibraryName");
        s.libraryEmail = Database.toStr(r, "LibraryEmail");
        s.libraryPhone = Database.toStr(r, "LibraryPhone");
        s.libraryAddress = Database.toStr(r, "LibraryAddress");
        s.defaultLoanDays = Database.toInt(r, "DefaultLoanDays");
        s.maxActiveLoans = Database.toInt(r, "MaxActiveLoans");
        s.finePerDay = Database.toDouble(r, "FinePerDay");
        s.updatedAt = Database.toStr(r, "UpdatedAt");
        return s;
    }

    public void save(SystemSettings s, int updatedByUserId) {
        int affected = Database.executeObj(
                "UPDATE SystemSettings "
                + "SET LibraryName = ?, LibraryEmail = ?, LibraryPhone = ?, LibraryAddress = ?, "
                + "    DefaultLoanDays = ?, MaxActiveLoans = ?, FinePerDay = ?, "
                + "    UpdatedAt = GETDATE(), UpdatedBy = ? "
                + "WHERE SettingId = 1",
                s.libraryName, s.libraryEmail, s.libraryPhone, s.libraryAddress,
                s.defaultLoanDays, s.maxActiveLoans, s.finePerDay, updatedByUserId);
        if (affected == 0) {
            Database.executeObj(
                    "INSERT INTO SystemSettings (SettingId, LibraryName, LibraryEmail, LibraryPhone, "
                    + "    LibraryAddress, DefaultLoanDays, MaxActiveLoans, FinePerDay, UpdatedBy) "
                    + "VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?)",
                    s.libraryName, s.libraryEmail, s.libraryPhone, s.libraryAddress,
                    s.defaultLoanDays, s.maxActiveLoans, s.finePerDay, updatedByUserId);
        }
    }
}
