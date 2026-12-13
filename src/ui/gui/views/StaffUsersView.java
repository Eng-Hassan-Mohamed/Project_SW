package ui.gui.views;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import models.User;
import services.AuthService;
import ui.gui.Theme;

/**
 * 10 Staff users screen (Admin only).
 */
public class StaffUsersView extends JPanel {

    private final AuthService auth;
    private DefaultTableModel model;
    private JTable table;
    private List<User> currentUsers = new ArrayList<User>();

    public StaffUsersView(AuthService auth) {
        this.auth = auth;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Staff users");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);

        JLabel subtitle = new JLabel("Admin only");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.MUTED);

        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(subtitle);

        JButton addUserBtn = Theme.primaryButton("+ Add user");
        addUserBtn.addActionListener(e -> openAddUserDialog());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        right.setOpaque(false);
        right.add(addUserBtn);

        top.add(titles, BorderLayout.WEST);
        top.add(right, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "Username", "Full name", "Role", "Status", ""};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(65);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        table.getColumnModel().getColumn(3).setPreferredWidth(140);
        table.getColumnModel().getColumn(3).setCellRenderer(Theme.chipCellRenderer());
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setCellRenderer(Theme.chipCellRenderer());
        table.getColumnModel().getColumn(5).setMaxWidth(110);
        table.getColumnModel().getColumn(5).setCellRenderer(Theme.actionCellRenderer(Theme.WARNING));

        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                table.setCursor(col == 5 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || row >= currentUsers.size() || col != 5) return;
                User u = currentUsers.get(row);
                boolean next = !u.active;
                if (!Theme.confirm(StaffUsersView.this, "Confirm",
                        (next ? "Activate" : "Deactivate") + " staff user '" + u.username + "'?")) {
                    return;
                }
                try {
                    auth.setUserActive(u.id, next);
                    refresh();
                } catch (Exception ex) {
                    Theme.showError(StaffUsersView.this, ex.getMessage());
                }
            }
        });

        add(sp, BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            currentUsers = auth.listUsers();
            model.setRowCount(0);
            for (User u : currentUsers) {
                model.addRow(new Object[]{
                        u.id,
                        u.username,
                        u.fullName,
                        u.role,
                        u.active ? "Active" : "Inactive",
                        u.active ? "Deactivate" : "Activate"
                });
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    private void openAddUserDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Add Staff User", true);
        dlg.setSize(440, 415);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(24, 24, 24, 24));

        JTextField userField = Theme.textField("Username (min 3 chars)");
        JPasswordField passField = Theme.passwordField();
        JTextField fullNameField = Theme.textField("Full name");
        JComboBox<String> roleBox = new JComboBox<String>(new String[]{"Librarian", "Admin"});
        Theme.styleCombo(roleBox);

        addField(body, "Username *", userField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Password (min 6 chars) *", passField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Full name *", fullNameField);
        body.add(Box.createVerticalStrut(10));

        JLabel roleLbl = Theme.fieldLabel("Role *");
        roleLbl.setAlignmentX(LEFT_ALIGNMENT);
        roleBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        roleBox.setAlignmentX(LEFT_ALIGNMENT);
        body.add(roleLbl);
        body.add(Box.createVerticalStrut(5));
        body.add(roleBox);
        body.add(Box.createVerticalStrut(20));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);

        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());

        JButton create = Theme.primaryButton("Create user");
        create.addActionListener(e -> {
            try {
                int id = auth.createUser(
                        userField.getText().trim(),
                        new String(passField.getPassword()),
                        fullNameField.getText().trim(),
                        (String) roleBox.getSelectedItem());
                Theme.showInfo(dlg, "Created", "Staff user created with ID " + id + ".");
                dlg.dispose();
                refresh();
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
