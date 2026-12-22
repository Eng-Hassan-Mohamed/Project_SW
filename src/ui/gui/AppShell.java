package ui.gui;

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

import models.Book;
import models.User;
import services.AuthService;
import services.LibraryService;
import ui.gui.views.BookFormView;
import ui.gui.views.BooksView;
import ui.gui.views.DashboardView;
import ui.gui.views.LoansView;
import ui.gui.views.MembersView;
import ui.gui.views.ReportsView;
import ui.gui.views.StaffUsersView;

/**
 * Main authenticated application shell: persistent 240px sidebar + routed content views.
 */
public class AppShell extends JPanel implements AppNavigator {

    private static final String CARD_DASHBOARD = "DASHBOARD";
    private static final String CARD_BOOKS = "BOOKS";
    private static final String CARD_BOOK_FORM = "BOOK_FORM";
    private static final String CARD_MEMBERS = "MEMBERS";
    private static final String CARD_LOANS = "LOANS";
    private static final String CARD_REPORTS = "REPORTS";
    private static final String CARD_STAFF = "STAFF";

    private final AuthService auth;
    private final Runnable onLogout;

    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentCards);

    private final DashboardView dashboardView;
    private final BooksView booksView;
    private final BookFormView bookFormView;
    private final MembersView membersView;
    private final LoansView loansView;
    private final ReportsView reportsView;
    private final StaffUsersView staffUsersView;

    private final Map<String, NavItem> navItems = new LinkedHashMap<String, NavItem>();
    private NavItem staffNavItem;
    private JLabel userNameLabel;
    private JLabel userRoleLabel;
    private String activeCard = CARD_DASHBOARD;

    private static class NavItem extends JPanel {
        private final JLabel textLabel;
        private final JLabel badgeLabel;
        private boolean active = false;
        private boolean hovered = false;

        NavItem(String title, String badge, Runnable onClick) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(216, 40));
            setBorder(new EmptyBorder(0, 16, 0, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            textLabel = new JLabel(title);
            textLabel.setFont(Theme.FONT_BODY);
            textLabel.setForeground(Theme.INK);
            add(textLabel, BorderLayout.WEST);

            if (badge != null && !badge.isEmpty()) {
                badgeLabel = new JLabel(badge);
                badgeLabel.setFont(Theme.FONT_SMALL);
                badgeLabel.setForeground(Theme.MUTED);
                add(badgeLabel, BorderLayout.EAST);
            } else {
                badgeLabel = null;
            }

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
            textLabel.setForeground(active ? Theme.PRIMARY : Theme.INK);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || hovered) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? Theme.PRIMARY_LIGHT : Theme.HEADER_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public AppShell(AuthService auth, LibraryService lib, Runnable onLogout) {
        this.auth = auth;
        this.onLogout = onLogout;

        setLayout(new BorderLayout());
        setBackground(Theme.BG);

        add(buildSidebar(), BorderLayout.WEST);

        dashboardView = new DashboardView(lib, this);
        booksView = new BooksView(lib, this);
        bookFormView = new BookFormView(auth, lib, this);
        membersView = new MembersView(lib);
        loansView = new LoansView(auth, lib, this);
        reportsView = new ReportsView(lib);
        staffUsersView = new StaffUsersView(auth);

        contentPanel.setBackground(Theme.BG);
        contentPanel.add(dashboardView, CARD_DASHBOARD);
        contentPanel.add(booksView, CARD_BOOKS);
        contentPanel.add(bookFormView, CARD_BOOK_FORM);
        contentPanel.add(membersView, CARD_MEMBERS);
        contentPanel.add(loansView, CARD_LOANS);
        contentPanel.add(reportsView, CARD_REPORTS);
        contentPanel.add(staffUsersView, CARD_STAFF);

        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 800));
        sidebar.setBackground(Theme.SURFACE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        // Top: Logo + Nav
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(24, 12, 16, 12));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        brand.add(AppLogo.createLogoPanel(42, true));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel("Readora");
        brandName.setFont(Theme.FONT_H2);
        brandName.setForeground(Theme.PRIMARY);
        JLabel brandSub = new JLabel("Library Workspace");
        brandSub.setFont(Theme.FONT_SMALL);
        brandSub.setForeground(Theme.ACCENT_GOLD);
        brandText.add(brandName);
        brandText.add(brandSub);
        brand.add(brandText);

        top.add(brand);
        top.add(Box.createVerticalStrut(24));

        addNav(top, CARD_DASHBOARD, "Dashboard", null, this::goDashboard);
        addNav(top, CARD_BOOKS, "Books", null, this::goBooks);
        addNav(top, CARD_MEMBERS, "Members", null, () -> goMembers(false));
        addNav(top, CARD_LOANS, "Loans", null, () -> goLoans(null));
        addNav(top, CARD_REPORTS, "Reports", null, this::goReports);
        staffNavItem = addNav(top, CARD_STAFF, "Staff users", "Admin", this::goStaffUsers);

        sidebar.add(top, BorderLayout.NORTH);

        // Footer: User info + Log out
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                new EmptyBorder(18, 24, 20, 20)));

        userNameLabel = new JLabel("User");
        userNameLabel.setFont(Theme.FONT_BODY_BOLD);
        userNameLabel.setForeground(Theme.INK);
        userNameLabel.setAlignmentX(LEFT_ALIGNMENT);

        userRoleLabel = new JLabel("Role");
        userRoleLabel.setFont(Theme.FONT_SMALL);
        userRoleLabel.setForeground(Theme.MUTED);
        userRoleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JButton themeBtn = Theme.themeToggleButton(null, false);
        themeBtn.setAlignmentX(LEFT_ALIGNMENT);

        JButton logoutBtn = Theme.linkButton("Log out");
        logoutBtn.setFont(Theme.FONT_SMALL_BOLD);
        logoutBtn.setBorder(new EmptyBorder(6, 0, 0, 0));
        logoutBtn.setAlignmentX(LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> {
            auth.logout();
            onLogout.run();
        });

        footer.add(userNameLabel);
        footer.add(Box.createVerticalStrut(2));
        footer.add(userRoleLabel);
        footer.add(Box.createVerticalStrut(10));
        footer.add(themeBtn);
        footer.add(Box.createVerticalStrut(4));
        footer.add(logoutBtn);

        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private NavItem addNav(JPanel parent, String key, String label, String badge, Runnable onClick) {
        NavItem item = new NavItem(label, badge, onClick);
        item.setAlignmentX(LEFT_ALIGNMENT);
        navItems.put(key, item);
        parent.add(item);
        parent.add(Box.createVerticalStrut(6));
        return item;
    }

    public void onSessionStarted() {
        User u = auth.current();
        if (u != null) {
            userNameLabel.setText(u.fullName);
            userRoleLabel.setText(u.role);
        }
        staffNavItem.setVisible(auth.isAdmin());
        goDashboard();
    }

    private void selectNav(String key) {
        if (!auth.isLoggedIn()) {
            onLogout.run();
            return;
        }
        activeCard = key;
        for (Map.Entry<String, NavItem> e : navItems.entrySet()) {
            boolean isMatch = e.getKey().equals(key)
                    || (key.equals(CARD_BOOK_FORM) && e.getKey().equals(CARD_BOOKS));
            e.getValue().setActive(isMatch);
        }
        contentCards.show(contentPanel, key);
    }

    @Override
    public void goDashboard() {
        selectNav(CARD_DASHBOARD);
        dashboardView.refresh();
    }

    @Override
    public void goBooks() {
        selectNav(CARD_BOOKS);
        booksView.refresh();
    }

    @Override
    public void goAddBook() {
        selectNav(CARD_BOOK_FORM);
        bookFormView.openForAdd();
    }

    @Override
    public void goEditBook(Book book) {
        selectNav(CARD_BOOK_FORM);
        bookFormView.openForEdit(book);
    }

    @Override
    public void goMembers(boolean openRegisterDialog) {
        selectNav(CARD_MEMBERS);
        membersView.refresh(openRegisterDialog);
    }

    @Override
    public void goLoans(String focusAction) {
        selectNav(CARD_LOANS);
        loansView.refresh(focusAction);
    }

    @Override
    public void goReports() {
        selectNav(CARD_REPORTS);
        reportsView.refresh();
    }

    @Override
    public void goStaffUsers() {
        if (!auth.isAdmin()) {
            Theme.showError(this, "Only an Admin can access Staff users.");
            return;
        }
        selectNav(CARD_STAFF);
        staffUsersView.refresh();
    }
}
