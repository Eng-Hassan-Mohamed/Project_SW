package ui.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import services.AuthService;

/**
 * Unified Login Interface supporting ONLY Admin Login and Librarian Login.
 * Public registration is intentionally disabled; Admin provisions staff accounts.
 */
public class AuthPanel extends JPanel {

    private final AuthService auth;
    private final Runnable onLoginSuccess;
    private final Runnable onTooManyAttempts;

    private String selectedRole = AuthService.ROLE_LIBRARIAN;

    private JButton librarianTabBtn;
    private JButton adminTabBtn;
    private JLabel subtitleLabel;
    private JTextField identifierField;
    private JPasswordField passwordField;
    private JLabel errorLabel;
    private JButton submitBtn;
    private int failedAttempts = 0;

    public AuthPanel(AuthService auth, Runnable onLoginSuccess, Runnable onTooManyAttempts) {
        this.auth = auth;
        this.onLoginSuccess = onLoginSuccess;
        this.onTooManyAttempts = onTooManyAttempts;

        setBackground(Theme.BG);
        setLayout(new GridBagLayout());
        add(buildLoginCard());
        setRoleMode(AuthService.ROLE_LIBRARIAN);
    }

    public void reset() {
        failedAttempts = 0;
        identifierField.setText("");
        passwordField.setText("");
        errorLabel.setText(" ");
        setRoleMode(selectedRole);
        identifierField.requestFocusInWindow();
    }

    private void setRoleMode(String role) {
        this.selectedRole = role;
        boolean isAdmin = AuthService.ROLE_ADMIN.equals(role);

        styleRoleTab(librarianTabBtn, !isAdmin);
        styleRoleTab(adminTabBtn, isAdmin);

        subtitleLabel.setText(isAdmin
                ? "Administrator Console — restricted access"
                : "Librarian Workspace — circulation & catalog");
        submitBtn.setText(isAdmin ? "Sign in as Admin" : "Sign in as Librarian");
        errorLabel.setText(" ");
        identifierField.requestFocusInWindow();
    }

    private JButton createRoleTab(String label, Runnable onClick) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = Boolean.TRUE.equals(getClientProperty("tabActive"));
                if (active) {
                    g2.setColor(Theme.SURFACE);
                    g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 8, 8));
                    g2.setColor(Theme.isDarkMode() ? Theme.ACCENT_GOLD : Theme.PRIMARY);
                    g2.setStroke(new java.awt.BasicStroke(1.2f));
                    g2.draw(new java.awt.geom.RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2f, getHeight() - 2f, 8, 8));
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> onClick.run());
        return btn;
    }

    private void styleRoleTab(JButton btn, boolean active) {
        btn.putClientProperty("tabActive", active);
        btn.setFont(active ? Theme.FONT_BODY_BOLD : Theme.FONT_BODY);
        btn.setForeground(active
                ? (Theme.isDarkMode() ? Theme.ACCENT_GOLD : Theme.PRIMARY)
                : Theme.MUTED);
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.repaint();
    }

    private JPanel buildLoginCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(16, Theme.SURFACE, Theme.BORDER);
        card.setPreferredSize(new Dimension(450, 580));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(22, 34, 26, 34));

        JPanel topBar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        topBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton themeBtn = Theme.themeToggleButton(null, false);
        topBar.add(themeBtn);

        JPanel logo = AppLogo.createLogoPanel(96, true);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Readora", SwingConstants.CENTER);
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        subtitleLabel = new JLabel("Sign in to continue", SwingConstants.CENTER);
        subtitleLabel.setFont(Theme.FONT_SMALL);
        subtitleLabel.setForeground(Theme.MUTED);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Role switcher: Librarian Login vs Admin Login
        Theme.RoundedPanel roleSwitch = new Theme.RoundedPanel(10, Theme.NEUTRAL_BG, Theme.BORDER);
        roleSwitch.setLayout(new GridLayout(1, 2, 6, 0));
        roleSwitch.setBorder(new EmptyBorder(4, 4, 4, 4));
        roleSwitch.setMaximumSize(new Dimension(372, 46));
        roleSwitch.setPreferredSize(new Dimension(372, 46));
        roleSwitch.setAlignmentX(Component.CENTER_ALIGNMENT);

        librarianTabBtn = createRoleTab("Librarian Login", () -> setRoleMode(AuthService.ROLE_LIBRARIAN));
        adminTabBtn = createRoleTab("Admin Login", () -> setRoleMode(AuthService.ROLE_ADMIN));
        Theme.addThemeListener(() -> setRoleMode(selectedRole));

        roleSwitch.add(librarianTabBtn);
        roleSwitch.add(adminTabBtn);

        JLabel userLbl = Theme.fieldLabel("Username or Email");
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        identifierField = Theme.textField("Enter username or email");
        identifierField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        identifierField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel passLbl = Theme.fieldLabel("Password");
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField = Theme.passwordField();
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel formWrap = new JPanel();
        formWrap.setOpaque(false);
        formWrap.setLayout(new BoxLayout(formWrap, BoxLayout.Y_AXIS));
        formWrap.setAlignmentX(Component.CENTER_ALIGNMENT);
        formWrap.setMaximumSize(new Dimension(372, 162));
        formWrap.add(userLbl);
        formWrap.add(Box.createVerticalStrut(6));
        formWrap.add(identifierField);
        formWrap.add(Box.createVerticalStrut(14));
        formWrap.add(passLbl);
        formWrap.add(Box.createVerticalStrut(6));
        formWrap.add(passwordField);

        errorLabel = new JLabel(" ", SwingConstants.CENTER);
        errorLabel.setFont(Theme.FONT_SMALL_BOLD);
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        submitBtn = Theme.primaryButton("Sign in");
        submitBtn.setMaximumSize(new Dimension(372, 42));
        submitBtn.setPreferredSize(new Dimension(372, 42));
        submitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        Runnable doLogin = () -> {
            String u = identifierField.getText().trim();
            String p = new String(passwordField.getPassword());
            if (u.isEmpty() || p.isEmpty()) {
                errorLabel.setText("Please enter both username/email and password.");
                return;
            }
            try {
                if (auth.loginForRole(u, p, selectedRole)) {
                    failedAttempts = 0;
                    errorLabel.setText(" ");
                    onLoginSuccess.run();
                } else {
                    failedAttempts++;
                    int remaining = 3 - failedAttempts;
                    if (remaining <= 0) {
                        Theme.showError(this, "Too many failed login attempts. The application will close.");
                        onTooManyAttempts.run();
                    } else {
                        errorLabel.setText("Invalid credentials (" + remaining + " attempt(s) left).");
                        passwordField.setText("");
                        passwordField.requestFocusInWindow();
                    }
                }
            } catch (Exception ex) {
                errorLabel.setText("<html><center>" + escapeHtml(ex.getMessage()) + "</center></html>");
                passwordField.setText("");
                passwordField.requestFocusInWindow();
            }
        };

        submitBtn.addActionListener(e -> doLogin.run());
        passwordField.addActionListener(e -> doLogin.run());
        identifierField.addActionListener(e -> passwordField.requestFocusInWindow());

        JLabel ruleNote = new JLabel("The application closes after 3 failed login attempts.", SwingConstants.CENTER);
        ruleNote.setFont(Theme.FONT_SMALL);
        ruleNote.setForeground(Theme.MUTED);
        ruleNote.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel adminNote = new JLabel("Staff accounts are created and managed by the Library Admin.", SwingConstants.CENTER);
        adminNote.setFont(Theme.FONT_SMALL);
        adminNote.setForeground(Theme.MUTED);
        adminNote.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(topBar);
        card.add(Box.createVerticalStrut(2));
        card.add(logo);
        card.add(Box.createVerticalStrut(10));
        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(18));
        card.add(roleSwitch);
        card.add(Box.createVerticalStrut(18));
        card.add(formWrap);
        card.add(Box.createVerticalStrut(8));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(submitBtn);
        card.add(Box.createVerticalStrut(14));
        card.add(ruleNote);
        card.add(Box.createVerticalStrut(4));
        card.add(adminNote);

        return card;
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
