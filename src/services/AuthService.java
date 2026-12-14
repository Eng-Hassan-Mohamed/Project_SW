package services;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

import models.User;
import repositories.UserRepository;

/**
 * Business logic and RBAC enforcement for authentication, sessions, and staff accounts.
 * Supports ONLY two roles: Admin and Librarian. Public registration is disabled.
 */
public class AuthService {

    public static final String ROLE_ADMIN = "Admin";
    public static final String ROLE_LIBRARIAN = "Librarian";

    private static final SecureRandom TOKEN_RNG = new SecureRandom();

    private final UserRepository users;
    private User currentUser = null;
    private String sessionToken = null;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    public boolean login(String identifier, String password) {
        return loginForRole(identifier, password, null);
    }

    
    public boolean loginForRole(String identifier, String password, String expectedRole) {
        if (identifier == null || password == null) {
            return false;
        }
        String id = identifier.trim();
        if (id.isEmpty() || password.isEmpty()) {
            return false;
        }
        User authenticated = users.authenticate(id, password);
        if (authenticated == null) {
            return false;
        }
        if (expectedRole != null && !expectedRole.equalsIgnoreCase(authenticated.role)) {
            throw new BusinessError("Access denied: this account has role '" + authenticated.role
                    + "', not '" + expectedRole + "'.");
        }
        currentUser = authenticated;
        sessionToken = generateToken();
        return true;
    }

    public void logout() {
        currentUser = null;
        sessionToken = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null && sessionToken != null;
    }

    public boolean isAdmin() {
        return isLoggedIn() && ROLE_ADMIN.equalsIgnoreCase(currentUser.role);
    }

    public boolean isLibrarian() {
        return isLoggedIn() && ROLE_LIBRARIAN.equalsIgnoreCase(currentUser.role);
    }

    public User current() {
        return currentUser;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public boolean validateSession(String token) {
        return isLoggedIn() && token != null && token.equals(sessionToken);
    }

    public void requireAuthenticated() {
        if (!isLoggedIn()) {
            throw new BusinessError("Authentication required. Please log in first.");
        }
    }

    public void requireAdmin() {
        requireAuthenticated();
        if (!isAdmin()) {
            throw new BusinessError("Access denied: Admin privileges required.");
        }
    }

    // ---------------- Admin-only Account Management ----------------

    public int createUser(String username, String password, String fullName, String role) {
        return createStaffAccount(username, "", "", password, fullName, role, true);
    }

    public int createLibrarian(String username, String email, String phone, String password,
                               String fullName, boolean active) {
        return createStaffAccount(username, email, phone, password, fullName, ROLE_LIBRARIAN, active);
    }

    public int createAdmin(String username, String email, String phone, String password, String fullName) {
        return createStaffAccount(username, email, phone, password, fullName, ROLE_ADMIN, true);
    }

    private int createStaffAccount(String username, String email, String phone, String password,
                                   String fullName, String role, boolean active) {
        requireAdmin();

        String u = clean(username);
        String em = clean(email);
        String ph = clean(phone);
        String fn = clean(fullName);
        String p = password == null ? "" : password;

        if (u.length() < 3 || u.length() > 50)
            throw new BusinessError("Username must be 3-50 characters.");
        if (u.contains(" "))
            throw new BusinessError("Username cannot contain spaces.");
        if (p.length() < 6)
            throw new BusinessError("Password must be at least 6 characters.");
        if (fn.isEmpty())
            throw new BusinessError("Full name is required.");
        if (!ROLE_ADMIN.equals(role) && !ROLE_LIBRARIAN.equals(role))
            throw new BusinessError("Role must be Admin or Librarian.");

        if (ROLE_LIBRARIAN.equals(role) && em.isEmpty())
            throw new BusinessError("Email is required for Librarian accounts.");
        if (!em.isEmpty() && (!em.contains("@") || !em.contains(".")))
            throw new BusinessError("Please enter a valid email address.");
        if (!ph.isEmpty() && (!allDigits(ph) || ph.length() < 7 || ph.length() > 15))
            throw new BusinessError("Phone number must contain 7-15 digits only.");

        if (users.usernameExists(u, 0))
            throw new BusinessError("Username '" + u + "' already exists.");
        if (!em.isEmpty() && users.emailExists(em, 0))
            throw new BusinessError("Email '" + em + "' is already registered.");

        return users.create(u, em, ph, p, fn, role, active);
    }

    public void updateLibrarian(int userId, String username, String email, String phone,
                                String fullName, boolean active) {
        requireAdmin();
        User existing = users.getById(userId);
        if (existing == null)
            throw new BusinessError("User not found.");

        String u = clean(username);
        String em = clean(email);
        String ph = clean(phone);
        String fn = clean(fullName);

        if (u.length() < 3 || u.length() > 50)
            throw new BusinessError("Username must be 3-50 characters.");
        if (u.contains(" "))
            throw new BusinessError("Username cannot contain spaces.");
        if (fn.isEmpty())
            throw new BusinessError("Full name is required.");
        if (ROLE_LIBRARIAN.equals(existing.role) && em.isEmpty())
            throw new BusinessError("Email is required for Librarian accounts.");
        if (!em.isEmpty() && (!em.contains("@") || !em.contains(".")))
            throw new BusinessError("Please enter a valid email address.");
        if (!ph.isEmpty() && (!allDigits(ph) || ph.length() < 7 || ph.length() > 15))
            throw new BusinessError("Phone number must contain 7-15 digits only.");
        if (!active && currentUser != null && currentUser.id == userId)
            throw new BusinessError("You cannot deactivate your own account.");
        if (!active && ROLE_ADMIN.equals(existing.role) && users.countAdmins() <= 1)
            throw new BusinessError("Cannot deactivate the last active Admin account.");

        if (users.usernameExists(u, userId))
            throw new BusinessError("Username '" + u + "' already exists.");
        if (!em.isEmpty() && users.emailExists(em, userId))
            throw new BusinessError("Email '" + em + "' is already registered.");

        users.update(userId, u, em, ph, fn, active);
    }

    public void resetUserPassword(int userId, String newPassword) {
        requireAdmin();
        User existing = users.getById(userId);
        if (existing == null)
            throw new BusinessError("User not found.");
        if (newPassword == null || newPassword.length() < 6)
            throw new BusinessError("New password must be at least 6 characters.");
        users.resetPassword(userId, newPassword);
    }

    public void setUserActive(int userId, boolean active) {
        requireAdmin();
        User existing = users.getById(userId);
        if (existing == null)
            throw new BusinessError("User not found.");
        if (!active && currentUser != null && currentUser.id == userId)
            throw new BusinessError("You cannot deactivate your own account.");
        if (!active && ROLE_ADMIN.equals(existing.role) && users.countAdmins() <= 1)
            throw new BusinessError("Cannot deactivate the last active Admin account.");
        users.setActive(userId, active);
    }

    public User getUserById(int userId) {
        requireAdmin();
        return users.getById(userId);
    }

    public List<User> listUsers() {
        requireAdmin();
        return users.getAll();
    }

    public List<User> listLibrarians(String keyword, String statusFilter) {
        requireAdmin();
        return users.search(ROLE_LIBRARIAN, keyword, statusFilter);
    }

    public List<User> listStaff(String roleFilter, String keyword, String statusFilter) {
        requireAdmin();
        return users.search(roleFilter, keyword, statusFilter);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean allDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private static String generateToken() {
        byte[] bytes = new byte[24];
        TOKEN_RNG.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
