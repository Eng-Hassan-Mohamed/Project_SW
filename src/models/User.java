package models;

// A library staff user (Admin or Librarian ONLY).
public class User {
    public int id = 0;
    public String username = "";
    public String email = "";
    public String phone = "";
    public String fullName = "";
    public String role = "";     // "Admin" or "Librarian"
    public boolean active = true;
    public String createdAt = "";
    public String lastLoginAt = "";
}
