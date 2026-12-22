package repositories;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import db.Database;
import models.User;
import services.BusinessError;
import services.PasswordHasher;

// Data access for the Users table (Admin and Librarian accounts ONLY).
public class UserRepository implements IUserRepository {

    private static final String SELECT_USER =
            "SELECT UserId, Username, ISNULL(Email, '') AS Email, ISNULL(Phone, '') AS Phone, "
            + "       FullName, Role, CAST(IsActive AS INT) AS IsActive, "
            + "       ISNULL(CONVERT(VARCHAR(19), CreatedAt, 120), '') AS CreatedAt, "
            + "       ISNULL(CONVERT(VARCHAR(19), LastLoginAt, 120), '') AS LastLoginAt "
            + "FROM Users ";

    private User toUser(HashMap<String, String> r) {
        User u = new User();
        u.id = Database.toInt(r, "UserId");
        u.username = Database.toStr(r, "Username");
        u.email = Database.toStr(r, "Email");
        u.phone = Database.toStr(r, "Phone");
        u.fullName = Database.toStr(r, "FullName");
        u.role = Database.toStr(r, "Role");
        u.active = !r.containsKey("IsActive") || Database.toInt(r, "IsActive") == 1;
        u.createdAt = Database.toStr(r, "CreatedAt");
        u.lastLoginAt = Database.toStr(r, "LastLoginAt");
        return u;
    }

    /**
     * Authenticates by username OR email using salted PBKDF2-HMAC-SHA256 (or legacy SHA2-256).
     * Returns null if credentials are invalid; throws BusinessError if account is inactive.
     */
    public User authenticate(String identifier, String password) {
        List<HashMap<String, Object>> rows = Database.queryRaw(
                "SELECT UserId, Username, ISNULL(Email, '') AS Email, ISNULL(Phone, '') AS Phone, "
                + "       FullName, Role, CAST(IsActive AS INT) AS IsActive, PasswordHash, PasswordSalt, "
                + "       ISNULL(CONVERT(VARCHAR(19), CreatedAt, 120), '') AS CreatedAt, "
                + "       ISNULL(CONVERT(VARCHAR(19), LastLoginAt, 120), '') AS LastLoginAt "
                + "FROM Users "
                + "WHERE Username = ? OR (Email IS NOT NULL AND Email <> '' AND Email = ?)",
                identifier, identifier);

        if (rows.isEmpty()) {
            return null;
        }
        HashMap<String, Object> r = rows.get(0);
        byte[] hash = (byte[]) r.get("PasswordHash");
        byte[] salt = (byte[]) r.get("PasswordSalt");
        if (!PasswordHasher.verify(password, hash, salt)) {
            return null;
        }
        int activeFlag = ((Number) r.get("IsActive")).intValue();
        if (activeFlag != 1) {
            throw new BusinessError("This account is deactivated. Please contact an administrator.");
        }

        User u = new User();
        u.id = ((Number) r.get("UserId")).intValue();
        u.username = String.valueOf(r.get("Username"));
        u.email = String.valueOf(r.get("Email"));
        u.phone = String.valueOf(r.get("Phone"));
        u.fullName = String.valueOf(r.get("FullName"));
        u.role = String.valueOf(r.get("Role"));
        u.active = true;
        u.createdAt = String.valueOf(r.get("CreatedAt"));
        u.lastLoginAt = String.valueOf(r.get("LastLoginAt"));

        Database.execute("UPDATE Users SET LastLoginAt = GETDATE() WHERE UserId = CAST(? AS INT)",
                String.valueOf(u.id));
        return u;
    }

    public int create(String username, String password, String fullName, String role) {
        return create(username, null, "", password, fullName, role, true);
    }

    public int create(String username, String email, String phone, String password,
                      String fullName, String role, boolean active) {
        PasswordHasher.HashedPassword hp = PasswordHasher.hash(password);
        String cleanEmail = (email == null || email.trim().isEmpty()) ? null : email.trim();
        String cleanPhone = phone == null ? "" : phone.trim();

        List<HashMap<String, String>> rows = Database.queryObj(
                "INSERT INTO Users (Username, Email, Phone, PasswordHash, PasswordSalt, FullName, Role, IsActive) "
                + "OUTPUT INSERTED.UserId "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                username.trim(), cleanEmail, cleanPhone, hp.hash, hp.salt,
                fullName.trim(), role, active ? 1 : 0);
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "UserId");
    }

    public void update(int userId, String username, String email, String phone, String fullName, boolean active) {
        String cleanEmail = (email == null || email.trim().isEmpty()) ? null : email.trim();
        String cleanPhone = phone == null ? "" : phone.trim();
        Database.executeObj(
                "UPDATE Users SET Username = ?, Email = ?, Phone = ?, FullName = ?, IsActive = ? "
                + "WHERE UserId = ?",
                username.trim(), cleanEmail, cleanPhone, fullName.trim(), active ? 1 : 0, userId);
    }

    public void resetPassword(int userId, String newPassword) {
        PasswordHasher.HashedPassword hp = PasswordHasher.hash(newPassword);
        Database.executeObj(
                "UPDATE Users SET PasswordHash = ?, PasswordSalt = ? WHERE UserId = ?",
                hp.hash, hp.salt, userId);
    }

    public boolean usernameExists(String username) {
        return usernameExists(username, 0);
    }

    public boolean usernameExists(String username, int exceptUserId) {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT COUNT(*) AS Cnt FROM Users WHERE Username = ? AND UserId <> CAST(? AS INT)",
                username.trim(), String.valueOf(exceptUserId));
        return !rows.isEmpty() && Database.toInt(rows.get(0), "Cnt") > 0;
    }

    public boolean emailExists(String email, int exceptUserId) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        List<HashMap<String, String>> rows = Database.query(
                "SELECT COUNT(*) AS Cnt FROM Users WHERE Email = ? AND UserId <> CAST(? AS INT)",
                email.trim(), String.valueOf(exceptUserId));
        return !rows.isEmpty() && Database.toInt(rows.get(0), "Cnt") > 0;
    }

    public User getById(int userId) {
        List<HashMap<String, String>> rows = Database.query(
                SELECT_USER + "WHERE UserId = CAST(? AS INT)", String.valueOf(userId));
        return rows.isEmpty() ? null : toUser(rows.get(0));
    }

    public List<User> getAll() {
        List<User> list = new ArrayList<User>();
        for (HashMap<String, String> r : Database.query(SELECT_USER + "ORDER BY UserId")) {
            list.add(toUser(r));
        }
        return list;
    }

    public List<User> search(String roleFilter, String keyword, String statusFilter) {
        StringBuilder sql = new StringBuilder(SELECT_USER + "WHERE 1=1 ");
        List<String> params = new ArrayList<String>();

        if (roleFilter != null && !roleFilter.isEmpty() && !"ALL".equalsIgnoreCase(roleFilter)) {
            sql.append("AND Role = ? ");
            params.add(roleFilter);
        }
        if ("ACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append("AND IsActive = 1 ");
        } else if ("INACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append("AND IsActive = 0 ");
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql.append("AND (Username LIKE ? OR FullName LIKE ? OR ISNULL(Email,'') LIKE ? OR ISNULL(Phone,'') LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY UserId");

        List<User> list = new ArrayList<User>();
        for (HashMap<String, String> r : Database.query(sql.toString(), params.toArray(new String[0]))) {
            list.add(toUser(r));
        }
        return list;
    }

    public void setActive(int userId, boolean active) {
        Database.execute(
                "UPDATE Users SET IsActive = CAST(? AS BIT) WHERE UserId = CAST(? AS INT)",
                active ? "1" : "0", String.valueOf(userId));
    }

    public int countAdmins() {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT COUNT(*) AS Cnt FROM Users WHERE Role = 'Admin' AND IsActive = 1");
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "Cnt");
    }
}
