package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import models.User;
import services.AuthService;
import services.LibraryService;
import ui.gui.AppLogo;
import ui.gui.Theme;

/**
 * Completely separate Admin Console shell with dark-slate administration sidebar
 * and RBAC route guards. Only accessible by authenticated ADMIN users.
 */
public class AdminShell extends JPanel {

    private static final Color ADMIN_SIDEBAR_BG = new Color(0x08, 0x18, 0x2E);
    private static final Color ADMIN_SIDEBAR_HOVER = new Color(0x13, 0x2A, 0x4A);
    private static final Color ADMIN_SIDEBAR_ACTIVE = new Color(0xC8, 0x92, 0x1F);
    private static final Color ADMIN_SIDEBAR_BORDER = new Color(0x1B, 0x35, 0x5A);
    private static final Color ADMIN_TEXT_MUTED = new Color(0x9E, 0xB3, 0xCE);

    private static final String CARD_OVERVIEW = "OVERVIEW";
    private static final String CARD_LIBRARIANS = "LIBRARIANS";
    private static final String CARD_BOOKS = "BOOKS";
    private static final String CARD_BORROWING = "BORROWING";
    private static final String CARD_REPORTS = "REPORTS";
    private static final String CARD_SETTINGS = "SETTINGS";

    private final AuthService auth;
    private final Runnable onLogout;
    private final Runnable onUnauthorized;

    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentCards);

    private final AdminOverviewView overviewView;
    private final AdminLibrariansView librariansView;
    private final AdminBooksView booksView;
    private final AdminBorrowingView borrowingView;
    private final AdminReportsView reportsView;
    private final AdminSettingsView settingsView;

    private final Map<String, AdminNavItem> navItems = new LinkedHashMap<String, AdminNavItem>();
    private JLabel adminNameLabel;
    private JLabel adminRoleLabel;

    private static class AdminNavItem extends JPanel {
        private final JLabel textLabel;
        private boolean active = false;
        private boolean hovered = false;

        AdminNavItem(String title, Runnable onClick) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(224, 40));
            setBorder(new EmptyBorder(0, 16, 0, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            textLabel = new JLabel(title);
            textLabel.setFont(Theme.FONT_BODY);
            textLabel.setForeground(ADMIN_TEXT_MUTED);
            add(textLabel, BorderLayout.WEST);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            textLabel.setFont(active ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
            textLabel.setForeground(active ? Color.WHITE : ADMIN_TEXT_MUTED);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || hovered) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? ADMIN_SIDEBAR_ACTIVE : ADMIN_SIDEBAR_HOVER);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public AdminShell(AuthService auth, LibraryService lib, Runnable onLogout, Runnable onUnauthorized) {
        this.auth = auth;
        this.onLogout = onLogout;
        this.onUnauthorized = onUnauthorized;

        setLayout(new BorderLayout());
        setBackground(Theme.BG);

        add(buildSidebar(), BorderLayout.WEST);

        overviewView = new AdminOverviewView(lib);
        librariansView = new AdminLibrariansView(auth, lib);
        booksView = new AdminBooksView(lib);
        borrowingView = new AdminBorrowingView(lib);
        reportsView = new AdminReportsView(lib);
        settingsView = new AdminSettingsView(lib);

        contentPanel.setBackground(Theme.BG);
        contentPanel.add(overviewView, CARD_OVERVIEW);
        contentPanel.add(librariansView, CARD_LIBRARIANS);
        contentPanel.add(booksView, CARD_BOOKS);
        contentPanel.add(borrowingView, CARD_BORROWING);
        contentPanel.add(reportsView, CARD_REPORTS);
        contentPanel.add(settingsView, CARD_SETTINGS);

        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setName("FIXED_DARK_SIDEBAR");
        sidebar.setPreferredSize(new Dimension(256, 800));
        sidebar.setBackground(ADMIN_SIDEBAR_BG);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(24, 14, 16, 14));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        brand.add(AppLogo.createLogoPanel(44, true));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Readora");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Admin Console");
        sub.setFont(Theme.FONT_SMALL_BOLD);
        sub.setForeground(new Color(0xE2, 0xB0, 0x4A));
        brandText.add(title);
        brandText.add(sub);
        brand.add(brandText);

        top.add(brand);
        top.add(Box.createVerticalStrut(26));

        addNav(top, CARD_OVERVIEW, "Overview Dashboard", this::goOverview);
        addNav(top, CARD_LIBRARIANS, "Librarians & Staff", this::goLibrarians);
        addNav(top, CARD_BOOKS, "Books & Inventory", this::goBooks);
        addNav(top, CARD_BORROWING, "Borrowing Monitor", this::goBorrowing);
        addNav(top, CARD_REPORTS, "Reports & Analytics", this::goReports);
        addNav(top, CARD_SETTINGS, "System Settings", this::goSettings);

        sidebar.add(top, BorderLayout.NORTH);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ADMIN_SIDEBAR_BORDER),
                new EmptyBorder(18, 22, 20, 20)));

        adminNameLabel = new JLabel("Administrator");
        adminNameLabel.setFont(Theme.FONT_BODY_BOLD);
        adminNameLabel.setForeground(Color.WHITE);
        adminNameLabel.setAlignmentX(LEFT_ALIGNMENT);

        adminRoleLabel = new JLabel("ADMIN");
        adminRoleLabel.setFont(Theme.FONT_SMALL);
        adminRoleLabel.setForeground(ADMIN_TEXT_MUTED);
        adminRoleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JButton themeBtn = Theme.themeToggleButton(null, true);
        themeBtn.setAlignmentX(LEFT_ALIGNMENT);

        JButton logoutBtn = Theme.linkButton("Log out");
        logoutBtn.setForeground(new Color(0x93, 0xC5, 0xFD));
        logoutBtn.setFont(Theme.FONT_SMALL_BOLD);
        logoutBtn.setBorder(new EmptyBorder(6, 0, 0, 0));
        logoutBtn.setAlignmentX(LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> {
            auth.logout();
            onLogout.run();
        });

        footer.add(adminNameLabel);
        footer.add(Box.createVerticalStrut(2));
        footer.add(adminRoleLabel);
        footer.add(Box.createVerticalStrut(10));
        footer.add(themeBtn);
        footer.add(Box.createVerticalStrut(4));
        footer.add(logoutBtn);

        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNav(JPanel parent, String key, String label, Runnable onClick) {
        AdminNavItem item = new AdminNavItem(label, onClick);
        item.setAlignmentX(LEFT_ALIGNMENT);
        navItems.put(key, item);
        parent.add(item);
        parent.add(Box.createVerticalStrut(6));
    }

    public void onSessionStarted() {
        if (!ensureAdminAccess()) return;
        User u = auth.current();
        adminNameLabel.setText(u.fullName);
        adminRoleLabel.setText("Administrator (" + u.username + ")");
        goOverview();
    }

    private boolean ensureAdminAccess() {
        if (!auth.isAdmin()) {
            Theme.showError(this, "Access denied: Admin privileges required.");
            auth.logout();
            onUnauthorized.run();
            return false;
        }
        return true;
    }

    private void selectNav(String key) {
        for (Map.Entry<String, AdminNavItem> e : navItems.entrySet()) {
            e.getValue().setActive(e.getKey().equals(key));
        }
        contentCards.show(contentPanel, key);
    }

    public void goOverview() {
        if (!ensureAdminAccess()) return;
        selectNav(CARD_OVERVIEW);
        overviewView.refresh();
    }

    public void goLibrarians() {
        if (!ensureAdminAccess()) return;
        selectNav(CARD_LIBRARIANS);
        librariansView.refresh();
    }

    public void goBooks() {
        if (!ensureAdminAccess()) return;
        selectNav(CARD_BOOKS);
        booksView.refresh();
    }

    public void goBorrowing() {
        if (!ensureAdminAccess()) return;
        selectNav(CARD_BORROWING);
        borrowingView.refresh();
    }

    public void goReports() {
        if (!ensureAdminAccess()) return;
        selectNav(CARD_REPORTS);
        reportsView.refresh();
    }

    public void goSettings() {
        if (!ensureAdminAccess()) return;
        selectNav(CARD_SETTINGS);
        settingsView.refresh();
    }
}
