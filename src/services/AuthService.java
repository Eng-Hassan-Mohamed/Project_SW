package services;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

import models.User;
import repositories.IUserRepository;

/**
 * Business logic and RBAC enforcement for authentication, sessions, and staff accounts.
 * Supports ONLY two roles: Admin and Librarian. Public registration is disabled.
 * Applies DIP (IUserRepository), extracted constants/helpers, and Parameter Object (StaffAccountRequest).
 */
public class AuthService {

    public static final String ROLE_ADMIN = "Admin";
    public static final String ROLE_LIBRARIAN = "Librarian";

    private static final SecureRandom TOKEN_RNG = new SecureRandom();

    private final IUserRepository users;
    private User currentUser = null;
    private String sessionToken = null;

    public AuthService(IUserRepository users) {
        this.users = users;
    }

    public boolean login(String identifier, String password) {
        return loginForRole(identifier, password, null);
    }

    public boolean loginForRole(String identifier, String password, String expectedRole) {
        if (identifier == null || password == null) {
            return false;
        }
        String trimmedIdentifier = identifier.trim();
        if (trimmedIdentifier.isEmpty() || password.isEmpty()) {
            return false;
        }
        User authenticated = users.authenticate(trimmedIdentifier, password);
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
        return createStaffAccount(new StaffAccountRequest(username, "", "", password, fullName, role, true));
    }

    public int createLibrarian(String username, String email, String phone, String password,
                               String fullName, boolean active) {
        return createStaffAccount(
                new StaffAccountRequest(username, email, phone, password, fullName, ROLE_LIBRARIAN, active));
    }

    public int createAdmin(String username, String email, String phone, String password, String fullName) {
        return createStaffAccount(
                new StaffAccountRequest(username, email, phone, password, fullName, ROLE_ADMIN, true));
    }

    public int createStaffAccount(StaffAccountRequest request) {
        requireAdmin();

        String username = ValidationUtils.trim(request.username);
        String email = ValidationUtils.trim(request.email);
        String phone = ValidationUtils.trim(request.phone);
        String fullName = ValidationUtils.trim(request.fullName);
        String password = request.password == null ? "" : request.password;
        String role = request.role;

        validateStaffFields(username, email, phone, fullName, role, 0);
        if (password.length() < ValidationConstants.MIN_PASSWORD_LENGTH) {
            throw new BusinessError("Password must be at least "
                    + ValidationConstants.MIN_PASSWORD_LENGTH + " characters.");
        }
        if (!ROLE_ADMIN.equals(role) && !ROLE_LIBRARIAN.equals(role)) {
            throw new BusinessError("Role must be Admin or Librarian.");
        }

        return users.create(username, email, phone, password, fullName, role, request.active);
    }

    public void updateLibrarian(int userId, String username, String email, String phone,
                                String fullName, boolean active) {
        updateStaffAccount(userId, StaffAccountRequest.forUpdate(username, email, phone, fullName, active));
    }

    public void updateStaffAccount(int userId, StaffAccountRequest request) {
        requireAdmin();
        User existing = requireExistingUser(userId);

        String username = ValidationUtils.trim(request.username);
        String email = ValidationUtils.trim(request.email);
        String phone = ValidationUtils.trim(request.phone);
        String fullName = ValidationUtils.trim(request.fullName);

        validateStaffFields(username, email, phone, fullName, existing.role, userId);
        if (!request.active) {
            ensureCanDeactivate(existing);
        }

        users.update(userId, username, email, phone, fullName, request.active);
    }

    public void resetUserPassword(int userId, String newPassword) {
        requireAdmin();
        requireExistingUser(userId);
        if (newPassword == null || newPassword.length() < ValidationConstants.MIN_PASSWORD_LENGTH) {
            throw new BusinessError("New password must be at least "
                    + ValidationConstants.MIN_PASSWORD_LENGTH + " characters.");
        }
        users.resetPassword(userId, newPassword);
    }

    public void setUserActive(int userId, boolean active) {
        requireAdmin();
        User existing = requireExistingUser(userId);
        if (!active) {
            ensureCanDeactivate(existing);
        }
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

    // ---------------- Extracted Validation Helpers ----------------

    private User requireExistingUser(int userId) {
        User existing = users.getById(userId);
        if (existing == null) {
            throw new BusinessError("User not found.");
        }
        return existing;
    }

    private void ensureCanDeactivate(User existing) {
        if (currentUser != null && currentUser.id == existing.id) {
            throw new BusinessError("You cannot deactivate your own account.");
        }
        if (ROLE_ADMIN.equals(existing.role) && users.countAdmins() <= 1) {
            throw new BusinessError("Cannot deactivate the last active Admin account.");
        }
    }

    private void validateStaffFields(String username, String email, String phone,
                                     String fullName, String role, int exceptUserId) {
        ValidationUtils.validateUsername(username);
        if (fullName.isEmpty()) {
            throw new BusinessError("Full name is required.");
        }
        if (ROLE_LIBRARIAN.equals(role) && email.isEmpty()) {
            throw new BusinessError("Email is required for Librarian accounts.");
        }
        ValidationUtils.validateEmailFormat(email, true, "Please enter a valid email address.");
        ValidationUtils.validatePhoneFormat(
                phone,
                "Phone number must contain " + ValidationConstants.MIN_PHONE_LENGTH
                        + "-" + ValidationConstants.MAX_PHONE_LENGTH + " digits only.");
        if (users.usernameExists(username, exceptUserId)) {
            throw new BusinessError("Username '" + username + "' already exists.");
        }
        if (!email.isEmpty() && users.emailExists(email, exceptUserId)) {
            throw new BusinessError("Email '" + email + "' is already registered.");
        }
    }

    private static String generateToken() {
        byte[] bytes = new byte[ValidationConstants.SESSION_TOKEN_BYTES];
        TOKEN_RNG.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
