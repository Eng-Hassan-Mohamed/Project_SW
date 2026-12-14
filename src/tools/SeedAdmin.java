package tools;

import config.Config;
import db.Database;
import repositories.UserRepository;


public class SeedAdmin {

    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Usage: java -cp \"out;lib/*\" tools.SeedAdmin <username> <email> <password> \"<fullName>\"");
            System.exit(1);
        }

        String username = args[0].trim();
        String email = args[1].trim();
        String password = args[2];
        String fullName = args[3].trim();

        if (username.length() < 3 || username.contains(" ")) {
            System.err.println("Error: Username must be at least 3 chars without spaces.");
            System.exit(1);
        }
        if (!email.contains("@") || !email.contains(".")) {
            System.err.println("Error: Valid email is required.");
            System.exit(1);
        }
        if (password.length() < 6) {
            System.err.println("Error: Password must be at least 6 characters.");
            System.exit(1);
        }
        if (fullName.isEmpty()) {
            System.err.println("Error: Full name is required.");
            System.exit(1);
        }

        try {
            Database.connect(Config.CONNECTION_URL, Config.DB_USER, Config.DB_PASSWORD);
            UserRepository repo = new UserRepository();

            if (repo.usernameExists(username, 0)) {
                System.err.println("Admin/user with username '" + username + "' already exists.");
                System.exit(1);
            }
            if (repo.emailExists(email, 0)) {
                System.err.println("User with email '" + email + "' already exists.");
                System.exit(1);
            }

            int id = repo.create(username, email, "", password, fullName, "Admin", true);
            System.out.println("Admin account created successfully! UserId = " + id + " (" + username + ")");
        } catch (Exception e) {
            System.err.println("Failed to seed admin: " + e.getMessage());
            System.exit(1);
        } finally {
            Database.disconnect();
        }
    }
}
