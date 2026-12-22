import javax.swing.SwingUtilities;

import config.Config;
import db.Database;
import repositories.BookRepository;
import repositories.LoanRepository;
import repositories.MemberRepository;
import repositories.SettingsRepository;
import repositories.UserRepository;
import services.AuthService;
import services.LibraryService;
import ui.ConsoleUI;
import ui.Utils;
import ui.gui.LibraryGuiApp;

//   UI -> Services -> Repositories -> Database

public class Main {

    public static void main(String[] args) {
        boolean consoleMode = args != null && args.length > 0 && "--console".equalsIgnoreCase(args[0]);
        if (!consoleMode) {
            SwingUtilities.invokeLater(() -> {
                LibraryGuiApp app = new LibraryGuiApp();
                app.start();
            });
            return;
        }

        // Console fallback mode
        try {
            Database.connect(Config.CONNECTION_URL, Config.DB_USER, Config.DB_PASSWORD);
        } catch (Exception e) {
            System.err.println("\nCould not connect to the database.\n" + e.getMessage()
                    + "\n\nCheck Config.java (server name / user / password), that the JDBC driver jar"
                    + " is in the lib folder, and that schema.sql was executed.");
            Utils.pause();
            System.exit(1);
        }

        UserRepository userRepo = new UserRepository();
        BookRepository bookRepo = new BookRepository();
        MemberRepository memberRepo = new MemberRepository();
        LoanRepository loanRepo = new LoanRepository();
        SettingsRepository settingsRepo = new SettingsRepository();

        AuthService auth = new AuthService(userRepo);
        LibraryService library = new LibraryService(bookRepo, memberRepo, loanRepo, auth, settingsRepo);

        ConsoleUI ui = new ConsoleUI(auth, library);
        ui.run();

        Database.disconnect();
    }
}
