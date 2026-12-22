package services;

/**
 * Parameter Object grouping staff account fields to eliminate long parameter lists in AuthService.
 */
public class StaffAccountRequest {

    public final String username;
    public final String email;
    public final String phone;
    public final String password;
    public final String fullName;
    public final String role;
    public final boolean active;

    public StaffAccountRequest(String username, String email, String phone, String password,
                               String fullName, String role, boolean active) {
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
    }

    public static StaffAccountRequest forUpdate(String username, String email, String phone,
                                                String fullName, boolean active) {
        return new StaffAccountRequest(username, email, phone, null, fullName, null, active);
    }
}
