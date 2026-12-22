package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import models.LibrarianActivity;
import models.Loan;
import models.User;
import services.AuthService;
import services.LibraryService;
import services.PasswordHasher;
import ui.gui.Theme;

/**
 * Admin Librarian & Staff Management:
 * Create, edit, search/filter, activate/deactivate, reset passwords, view profiles & activity,
 * and allow Admin to create additional Admin accounts.
 */
public class AdminLibrariansView extends JPanel {

    private final AuthService auth;
    private final LibraryService lib;

    private JTextField searchField;
    private JComboBox<String> roleFilterBox;
    private JComboBox<String> statusFilterBox;
    private DefaultTableModel model;
    private JTable table;
    private List<User> currentList = new ArrayList<User>();

    public AdminLibrariansView(AuthService auth, LibraryService lib) {
        this.auth = auth;
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        // Header + Creation buttons
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Librarian & Staff Management");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        JLabel sub = new JLabel("Provision Librarian accounts, monitor activity, manage status, and reset passwords");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.MUTED);
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(sub);

        JPanel createBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        createBtns.setOpaque(false);
        JButton addAdminBtn = Theme.secondaryButton("+ Add Admin");
        addAdminBtn.addActionListener(e -> openCreateAdminDialog());
        JButton addLibBtn = Theme.primaryButton("+ Add Librarian");
        addLibBtn.addActionListener(e -> openCreateLibrarianDialog());
        createBtns.add(addAdminBtn);
        createBtns.add(addLibBtn);

        header.add(titles, BorderLayout.WEST);
        header.add(createBtns, BorderLayout.EAST);
        top.add(header);
        top.add(Box.createVerticalStrut(18));

        // Row 1: Search + Filters
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        filterBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        filterBar.setAlignmentX(LEFT_ALIGNMENT);

        searchField = Theme.textField("Search name, username, email, phone...");
        searchField.setPreferredSize(new Dimension(360, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadUsers(); }
            @Override public void removeUpdate(DocumentEvent e) { loadUsers(); }
            @Override public void changedUpdate(DocumentEvent e) { loadUsers(); }
        });

        roleFilterBox = new JComboBox<String>(new String[]{"Librarians", "All Staff", "Admins"});
        Theme.styleCombo(roleFilterBox);
        roleFilterBox.setPreferredSize(new Dimension(150, 40));
        roleFilterBox.addActionListener(e -> loadUsers());

        statusFilterBox = new JComboBox<String>(new String[]{"All Status", "Active", "Inactive"});
        Theme.styleCombo(statusFilterBox);
        statusFilterBox.setPreferredSize(new Dimension(140, 40));
        statusFilterBox.addActionListener(e -> loadUsers());

        filterBar.add(searchField);
        filterBar.add(roleFilterBox);
        filterBar.add(statusFilterBox);

        // Row 2: Selected Account Actions (separate row so buttons never overlap filters)
        JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        rowActions.setOpaque(false);
        rowActions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        rowActions.setAlignmentX(LEFT_ALIGNMENT);

        JLabel actionsHint = new JLabel("Selected row:");
        actionsHint.setFont(Theme.FONT_SMALL_BOLD);
        actionsHint.setForeground(Theme.MUTED);

        JButton profileBtn = Theme.secondaryButton("View Profile & Activity");
        profileBtn.addActionListener(e -> {
            User u = selectedUser();
            if (u != null) openProfileDialog(u);
        });
        JButton editBtn = Theme.secondaryButton("Edit");
        editBtn.addActionListener(e -> {
            User u = selectedUser();
            if (u != null) openEditDialog(u);
        });
        JButton resetPwBtn = Theme.secondaryButton("Reset Password");
        resetPwBtn.addActionListener(e -> {
            User u = selectedUser();
            if (u != null) openResetPasswordDialog(u);
        });
        JButton toggleBtn = Theme.secondaryButton("Activate / Deactivate");
        toggleBtn.addActionListener(e -> {
            User u = selectedUser();
            if (u != null) toggleStatus(u);
        });

        rowActions.add(actionsHint);
        rowActions.add(profileBtn);
        rowActions.add(editBtn);
        rowActions.add(resetPwBtn);
        rowActions.add(toggleBtn);

        top.add(filterBar);
        top.add(Box.createVerticalStrut(10));
        top.add(rowActions);

        add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "Full Name", "Username", "Email", "Phone", "Role", "Status", "Last Login"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(58);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(190);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(110);
        table.getColumnModel().getColumn(5).setCellRenderer(Theme.chipCellRenderer());
        table.getColumnModel().getColumn(6).setPreferredWidth(110);
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.chipCellRenderer());
        table.getColumnModel().getColumn(7).setPreferredWidth(150);

        add(sp, BorderLayout.CENTER);
    }

    public void refresh() {
        searchField.setText("");
        loadUsers();
    }

    private void loadUsers() {
        try {
            String roleSel = (String) roleFilterBox.getSelectedItem();
            String roleFilter = "Librarians".equals(roleSel)
                    ? AuthService.ROLE_LIBRARIAN
                    : ("Admins".equals(roleSel) ? AuthService.ROLE_ADMIN : "ALL");

            String statusSel = (String) statusFilterBox.getSelectedItem();
            String statusFilter = "Active".equals(statusSel)
                    ? "ACTIVE"
                    : ("Inactive".equals(statusSel) ? "INACTIVE" : "ALL");

            currentList = auth.listStaff(roleFilter, searchField.getText().trim(), statusFilter);
            model.setRowCount(0);
            for (User u : currentList) {
                model.addRow(new Object[]{
                        u.id,
                        u.fullName,
                        u.username,
                        u.email.isEmpty() ? "-" : u.email,
                        u.phone.isEmpty() ? "-" : u.phone,
                        u.role,
                        u.active ? "Active" : "Inactive",
                        u.lastLoginAt.isEmpty() ? "Never" : u.lastLoginAt
                });
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    private User selectedUser() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            Theme.showError(this, "Please select a user row first.");
            return null;
        }
        return currentList.get(row);
    }

    private void toggleStatus(User u) {
        boolean next = !u.active;
        if (!Theme.confirm(this, "Confirm Status Change",
                (next ? "Activate" : "Deactivate") + " account '" + u.username + "' (" + u.fullName + ")?")) {
            return;
        }
        try {
            auth.setUserActive(u.id, next);
            loadUsers();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void openCreateLibrarianDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Create Librarian Account", true);
        dlg.setSize(470, 560);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(24, 24, 24, 24));

        JTextField fullNameField = Theme.textField("Full name");
        JTextField usernameField = Theme.textField("Unique username (min 3 chars)");
        JTextField emailField = Theme.textField("librarian@library.edu");
        JTextField phoneField = Theme.textField("Optional (7-15 digits)");
        JTextField passwordField = Theme.textField("Min 6 characters");
        JCheckBox activeCheck = new JCheckBox("Account Active immediately", true);
        activeCheck.setOpaque(false);
        activeCheck.setFont(Theme.FONT_BODY);

        addField(body, "Full Name *", fullNameField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Username *", usernameField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Email *", emailField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Phone Number (optional)", phoneField);
        body.add(Box.createVerticalStrut(10));

        JLabel pwLbl = Theme.fieldLabel("Initial Password *");
        pwLbl.setAlignmentX(LEFT_ALIGNMENT);
        body.add(pwLbl);
        body.add(Box.createVerticalStrut(5));

        JPanel pwRow = new JPanel(new BorderLayout(8, 0));
        pwRow.setOpaque(false);
        pwRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        pwRow.setAlignmentX(LEFT_ALIGNMENT);
        JButton genBtn = Theme.secondaryButton("Generate");
        genBtn.addActionListener(e -> passwordField.setText(PasswordHasher.generateTempPassword(10)));
        pwRow.add(passwordField, BorderLayout.CENTER);
        pwRow.add(genBtn, BorderLayout.EAST);
        body.add(pwRow);
        body.add(Box.createVerticalStrut(12));

        activeCheck.setAlignmentX(LEFT_ALIGNMENT);
        body.add(activeCheck);
        body.add(Box.createVerticalStrut(20));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton create = Theme.primaryButton("Create Librarian");
        create.addActionListener(e -> {
            try {
                String u = usernameField.getText().trim();
                String em = emailField.getText().trim();
                String pw = passwordField.getText();
                int id = auth.createLibrarian(u, em, phoneField.getText().trim(),
                        pw, fullNameField.getText().trim(), activeCheck.isSelected());
                dlg.dispose();
                loadUsers();
                Theme.showInfo(this, "Librarian Created",
                        "Librarian account created (ID: " + id + ").\n\n"
                        + "Share these login credentials securely:\n"
                        + "Username: " + u + "\n"
                        + "Email: " + em + "\n"
                        + "Password: " + pw);
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(create);
        body.add(btns);

        dlg.setContentPane(body);
        dlg.setVisible(true);
    }

    private void openCreateAdminDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Create Additional Admin Account", true);
        dlg.setSize(460, 480);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(24, 24, 24, 24));

        JTextField fullNameField = Theme.textField("Full name");
        JTextField usernameField = Theme.textField("Username (min 3 chars)");
        JTextField emailField = Theme.textField("admin@library.edu (optional)");
        JPasswordField passwordField = Theme.passwordField();

        addField(body, "Full Name *", fullNameField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Username *", usernameField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Email", emailField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Password (min 6 chars) *", passwordField);
        body.add(Box.createVerticalStrut(20));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton create = Theme.primaryButton("Create Admin");
        create.addActionListener(e -> {
            try {
                int id = auth.createAdmin(
                        usernameField.getText().trim(),
                        emailField.getText().trim(),
                        "",
                        new String(passwordField.getPassword()),
                        fullNameField.getText().trim());
                dlg.dispose();
                roleFilterBox.setSelectedItem("All Staff");
                loadUsers();
                Theme.showInfo(this, "Admin Created", "Admin account created with ID " + id + ".");
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(create);
        body.add(btns);

        dlg.setContentPane(body);
        dlg.setVisible(true);
    }

    private void openEditDialog(User u) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Edit " + u.role + " #" + u.id, true);
        dlg.setSize(450, 440);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(24, 24, 24, 24));

        JTextField fullNameField = Theme.textField("Full name");
        fullNameField.setText(u.fullName);
        JTextField usernameField = Theme.textField("Username");
        usernameField.setText(u.username);
        JTextField emailField = Theme.textField("Email");
        emailField.setText(u.email);
        JTextField phoneField = Theme.textField("Phone");
        phoneField.setText(u.phone);
        JCheckBox activeCheck = new JCheckBox("Account Active", u.active);
        activeCheck.setOpaque(false);
        activeCheck.setFont(Theme.FONT_BODY);

        addField(body, "Full Name *", fullNameField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Username *", usernameField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Email" + (AuthService.ROLE_LIBRARIAN.equals(u.role) ? " *" : ""), emailField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Phone", phoneField);
        body.add(Box.createVerticalStrut(12));
        activeCheck.setAlignmentX(LEFT_ALIGNMENT);
        body.add(activeCheck);
        body.add(Box.createVerticalStrut(18));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = Theme.primaryButton("Save Changes");
        save.addActionListener(e -> {
            try {
                auth.updateLibrarian(
                        u.id,
                        usernameField.getText().trim(),
                        emailField.getText().trim(),
                        phoneField.getText().trim(),
                        fullNameField.getText().trim(),
                        activeCheck.isSelected());
                dlg.dispose();
                loadUsers();
                Theme.showInfo(this, "Updated", "Account updated successfully.");
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);
        body.add(btns);

        dlg.setContentPane(body);
        dlg.setVisible(true);
    }

    private void openResetPasswordDialog(User u) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Reset Password - " + u.username, true);
        dlg.setSize(420, 230);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(22, 24, 22, 24));

        JLabel info = new JLabel("Set a new password for " + u.fullName + " (" + u.username + ")");
        info.setFont(Theme.FONT_BODY);
        info.setForeground(Theme.INK);
        info.setAlignmentX(LEFT_ALIGNMENT);

        JTextField pwField = Theme.textField("Min 6 characters");
        JPanel pwRow = new JPanel(new BorderLayout(8, 0));
        pwRow.setOpaque(false);
        pwRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        pwRow.setAlignmentX(LEFT_ALIGNMENT);
        JButton genBtn = Theme.secondaryButton("Generate");
        genBtn.addActionListener(e -> pwField.setText(PasswordHasher.generateTempPassword(10)));
        pwRow.add(pwField, BorderLayout.CENTER);
        pwRow.add(genBtn, BorderLayout.EAST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = Theme.primaryButton("Reset Password");
        save.addActionListener(e -> {
            String newPw = pwField.getText();
            try {
                auth.resetUserPassword(u.id, newPw);
                dlg.dispose();
                Theme.showInfo(this, "Password Reset",
                        "Password updated for '" + u.username + "'.\nNew password: " + newPw);
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(save);

        body.add(info);
        body.add(Box.createVerticalStrut(14));
        body.add(pwRow);
        body.add(Box.createVerticalStrut(20));
        body.add(btns);

        dlg.setContentPane(body);
        dlg.setVisible(true);
    }

    private void openProfileDialog(User u) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Staff Profile & Activity - " + u.fullName, true);
        dlg.setSize(780, 520);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Profile summary card
        Theme.RoundedPanel profileCard = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        profileCard.setLayout(new GridLayout(2, 3, 16, 12));
        profileCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        profileCard.add(metaItem("Full Name", u.fullName));
        profileCard.add(metaItem("Username / Role", u.username + " (" + u.role + ")"));
        profileCard.add(metaItem("Status", u.active ? "Active" : "Inactive"));
        profileCard.add(metaItem("Email", u.email.isEmpty() ? "-" : u.email));
        profileCard.add(metaItem("Phone", u.phone.isEmpty() ? "-" : u.phone));
        profileCard.add(metaItem("Last Login", u.lastLoginAt.isEmpty() ? "Never" : u.lastLoginAt));

        // Activity metrics + recent loans issued
        List<Loan> issuedLoans = new ArrayList<Loan>();
        int totalIssued = 0;
        int activeLoans = 0;
        int overdueLoans = 0;
        try {
            for (LibrarianActivity la : lib.librarianActivities()) {
                if (la.userId == u.id) {
                    totalIssued = la.totalIssued;
                    activeLoans = la.activeLoans;
                    overdueLoans = la.overdueIssued;
                    break;
                }
            }
            issuedLoans = lib.loansIssuedBy(u.id, 30);
            if (AuthService.ROLE_ADMIN.equals(u.role)) {
                totalIssued = issuedLoans.size();
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
            return;
        }

        JPanel statsStrip = new JPanel(new GridLayout(1, 3, 14, 0));
        statsStrip.setOpaque(false);
        statsStrip.add(miniStat("Total Loans Issued", String.valueOf(totalIssued)));
        statsStrip.add(miniStat("Currently Active", String.valueOf(activeLoans)));
        statsStrip.add(miniStat("Overdue Issued", String.valueOf(overdueLoans)));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(profileCard);
        top.add(Box.createVerticalStrut(12));
        top.add(statsStrip);
        root.add(top, BorderLayout.NORTH);

        String[] cols = {"Loan ID", "Book", "Member", "Issued", "Due", "Returned", "Status"};
        DefaultTableModel actModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Loan l : issuedLoans) {
            String st = !l.returnDate.isEmpty() ? "Returned" : (l.daysLate > 0 ? "Overdue" : "Active");
            actModel.addRow(new Object[]{
                    l.id, l.bookTitle, l.memberName, l.issueDate, l.dueDate,
                    l.returnDate.isEmpty() ? "-" : l.returnDate, st
            });
        }
        JTable tbl = new JTable(actModel);
        JScrollPane sp = new JScrollPane(tbl);
        Theme.styleTable(tbl, sp);
        tbl.getColumnModel().getColumn(6).setCellRenderer(Theme.chipCellRenderer());
        root.add(sp, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        JButton close = Theme.secondaryButton("Close");
        close.addActionListener(e -> dlg.dispose());
        bottom.add(close);
        root.add(bottom, BorderLayout.SOUTH);

        dlg.setContentPane(root);
        dlg.setVisible(true);
    }

    private JPanel metaItem(String label, String val) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setFont(Theme.FONT_SMALL);
        l.setForeground(Theme.MUTED);
        JLabel v = new JLabel(val);
        v.setFont(Theme.FONT_BODY_BOLD);
        v.setForeground(Theme.INK);
        p.add(l);
        p.add(Box.createVerticalStrut(2));
        p.add(v);
        return p;
    }

    private JPanel miniStat(String label, String val) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(10, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel l = new JLabel(label);
        l.setFont(Theme.FONT_SMALL_BOLD);
        l.setForeground(Theme.MUTED);
        JLabel v = new JLabel(val);
        v.setFont(Theme.FONT_H2);
        v.setForeground(Theme.PRIMARY);
        card.add(l, BorderLayout.WEST);
        card.add(v, BorderLayout.EAST);
        return card;
    }

    private void addField(JPanel p, String label, JTextField field) {
        JLabel lbl = Theme.fieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.setAlignmentX(LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(5));
        p.add(field);
    }
}
