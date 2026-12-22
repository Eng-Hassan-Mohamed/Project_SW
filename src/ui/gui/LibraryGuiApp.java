package ui.gui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;

import config.Config;
import db.Database;
import repositories.BookRepository;
import repositories.LoanRepository;
import repositories.MemberRepository;
import repositories.SettingsRepository;
import repositories.UserRepository;
import services.AuthService;
import services.LibraryService;
import ui.gui.admin.AdminShell;

/**
 * Main Swing JFrame entry point for the Readora desktop GUI.
 * Coordinates: Splash (DB connect) -> Unified Login -> Role-based Shell (AdminShell or Librarian AppShell).
 */
public class LibraryGuiApp extends JFrame {

    private static final String SCREEN_SPLASH = "SPLASH";
    private static final String SCREEN_AUTH = "AUTH";
    private static final String SCREEN_LIBRARIAN = "LIBRARIAN_APP";
    private static final String SCREEN_ADMIN = "ADMIN_APP";

    private final CardLayout rootCards = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootCards);

    private SplashPanel splashPanel;
    private AuthPanel authPanel;
    private AppShell librarianShell;
    private AdminShell adminShell;

    public LibraryGuiApp() {
        super("Readora — Damanhur University Library");
        installLookAndFeel();
        java.util.List<java.awt.Image> icons = AppLogo.getWindowIcons();
        if (!icons.isEmpty()) {
            setIconImages(icons);
        }

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }
        });

        splashPanel = new SplashPanel(this::connectDatabaseAsync);
        rootPanel.add(splashPanel, SCREEN_SPLASH);
        setContentPane(rootPanel);
        rootCards.show(rootPanel, SCREEN_SPLASH);
    }

    public void start() {
        setVisible(true);
        connectDatabaseAsync();
    }

    private void connectDatabaseAsync() {
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Database.connect(Config.CONNECTION_URL, Config.DB_USER, Config.DB_PASSWORD);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    initLayers();
                    Timer t = new Timer(400, e -> {
                        rootCards.show(rootPanel, SCREEN_AUTH);
                        authPanel.reset();
                    });
                    t.setRepeats(false);
                    t.start();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    splashPanel.setError(cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void initLayers() {
        if (authPanel != null && librarianShell != null && adminShell != null) {
            return;
        }
        UserRepository userRepo = new UserRepository();
        BookRepository bookRepo = new BookRepository();
        MemberRepository memberRepo = new MemberRepository();
        LoanRepository loanRepo = new LoanRepository();
        SettingsRepository settingsRepo = new SettingsRepository();

        AuthService auth = new AuthService(userRepo);
        LibraryService library = new LibraryService(bookRepo, memberRepo, loanRepo, auth, settingsRepo);

        Runnable returnToAuth = () -> {
            setTitle("Readora — Damanhur University Library");
            rootCards.show(rootPanel, SCREEN_AUTH);
            authPanel.reset();
        };

        librarianShell = new AppShell(auth, library, returnToAuth);
        adminShell = new AdminShell(auth, library, returnToAuth, returnToAuth);

        authPanel = new AuthPanel(
                auth,
                () -> {
                    if (auth.isAdmin()) {
                        setTitle("Readora — Admin Console");
                        adminShell.onSessionStarted();
                        rootCards.show(rootPanel, SCREEN_ADMIN);
                    } else if (auth.isLibrarian()) {
                        setTitle("Readora — Librarian Workspace");
                        librarianShell.onSessionStarted();
                        rootCards.show(rootPanel, SCREEN_LIBRARIAN);
                    } else {
                        auth.logout();
                        Theme.showError(this, "Unsupported user role.");
                        returnToAuth.run();
                    }
                },
                this::shutdown);

        rootPanel.add(authPanel, SCREEN_AUTH);
        rootPanel.add(librarianShell, SCREEN_LIBRARIAN);
        rootPanel.add(adminShell, SCREEN_ADMIN);
    }

    private void shutdown() {
        Database.disconnect();
        dispose();
        System.exit(0);
    }

    private static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // keep default L&F
        }
    }
}
