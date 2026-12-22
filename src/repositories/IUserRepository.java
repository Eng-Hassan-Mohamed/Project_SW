package repositories;

import java.util.List;

import models.User;

/**
 * Abstraction for staff user accounts and authentication persistence (DIP).
 */
public interface IUserRepository {
    User authenticate(String identifier, String password);
    int create(String username, String password, String fullName, String role);
    int create(String username, String email, String phone, String password,
               String fullName, String role, boolean active);
    void update(int userId, String username, String email, String phone,
                String fullName, boolean active);
    void resetPassword(int userId, String newPassword);
    boolean usernameExists(String username);
    boolean usernameExists(String username, int exceptUserId);
    boolean emailExists(String email, int exceptUserId);
    User getById(int userId);
    List<User> getAll();
    List<User> search(String roleFilter, String keyword, String statusFilter);
    void setActive(int userId, boolean active);
    int countAdmins();
}
