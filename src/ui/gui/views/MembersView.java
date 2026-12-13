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
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import models.Loan;
import models.Member;
import services.LibraryService;
import ui.Utils;
import ui.gui.Theme;

/**
 * 07 Members screen - register, search, edit, toggle active, and view loan history.
 */
public class MembersView extends JPanel {

    private final LibraryService lib;

    private JTextField searchField;
    private DefaultTableModel model;
    private JTable table;
    private List<Member> currentMembers = new ArrayList<Member>();

    public MembersView(LibraryService lib) {
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Members");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Register and manage library members");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(subtitle);
        top.add(Box.createVerticalStrut(20));

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);

        searchField = Theme.textField("Search by name, email or phone...");
        searchField.setPreferredSize(new Dimension(400, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadMembers(); }
            @Override public void removeUpdate(DocumentEvent e) { loadMembers(); }
            @Override public void changedUpdate(DocumentEvent e) { loadMembers(); }
        });

        JButton registerBtn = Theme.primaryButton("+ Register member");
        registerBtn.addActionListener(e -> openMemberDialog(null));

        toolbar.add(searchField, BorderLayout.WEST);
        toolbar.add(registerBtn, BorderLayout.EAST);
        top.add(toolbar);

        add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "Name", "Email", "Phone", "Joined", "Status", "Edit", "Toggle", "History"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(58);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(210);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(110);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setCellRenderer(Theme.chipCellRenderer());
        table.getColumnModel().getColumn(6).setMaxWidth(65);
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.actionCellRenderer(Theme.PRIMARY));
        table.getColumnModel().getColumn(7).setMaxWidth(100);
        table.getColumnModel().getColumn(7).setCellRenderer(Theme.actionCellRenderer(Theme.WARNING));
        table.getColumnModel().getColumn(8).setMaxWidth(80);
        table.getColumnModel().getColumn(8).setCellRenderer(Theme.actionCellRenderer(Theme.MUTED));

        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                table.setCursor(col >= 6 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || row >= currentMembers.size()) return;
                Member m = currentMembers.get(row);
                if (col == 6 || (e.getClickCount() == 2 && col < 6)) {
                    openMemberDialog(m);
                } else if (col == 7) {
                    toggleMember(m);
                } else if (col == 8) {
                    showHistoryDialog(m);
                }
            }
        });

        add(sp, BorderLayout.CENTER);
    }

    public void refresh(boolean openRegisterDialog) {
        searchField.setText("");
        loadMembers();
        if (openRegisterDialog) {
            SwingUtilities.invokeLater(() -> openMemberDialog(null));
        }
    }

    private void loadMembers() {
        try {
            String q = searchField.getText().trim();
            currentMembers = q.isEmpty() ? lib.listMembers() : lib.searchMembers(q);
            model.setRowCount(0);
            for (Member m : currentMembers) {
                model.addRow(new Object[]{
                        m.id,
                        m.fullName,
                        m.email,
                        m.phone,
                        m.joinDate,
                        m.active ? "Active" : "Inactive",
                        "Edit",
                        m.active ? "Deactivate" : "Activate",
                        "History"
                });
            }
        } catch (Exception e) {
            Theme.showError(this, "Failed to load members: " + e.getMessage());
        }
    }

    private void toggleMember(Member m) {
        boolean next = !m.active;
        String verb = next ? "activate" : "deactivate";
        if (!Theme.confirm(this, "Confirm", "Do you want to " + verb + " member '" + m.fullName + "'?")) {
            return;
        }
        try {
            lib.setMemberActive(m.id, next);
            loadMembers();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void openMemberDialog(Member existing) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, existing == null ? "Register Member" : "Edit Member #" + existing.id, true);
        dlg.setSize(440, 355);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(24, 24, 24, 24));

        JTextField nameField = Theme.textField("Full name");
        JTextField emailField = Theme.textField("Email (optional)");
        JTextField phoneField = Theme.textField("Phone (7-15 digits, optional)");
        if (existing != null) {
            nameField.setText(existing.fullName);
            emailField.setText(existing.email);
            phoneField.setText(existing.phone);
        }

        addDialogField(body, "Full name *", nameField);
        body.add(Box.createVerticalStrut(12));
        addDialogField(body, "Email", emailField);
        body.add(Box.createVerticalStrut(12));
        addDialogField(body, "Phone", phoneField);
        body.add(Box.createVerticalStrut(20));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);

        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());

        JButton save = Theme.primaryButton(existing == null ? "Register" : "Save changes");
        save.addActionListener(e -> {
            Member m = existing == null ? new Member() : existing;
            m.fullName = nameField.getText().trim();
            m.email = emailField.getText().trim();
            m.phone = phoneField.getText().trim();
            try {
                if (existing == null) {
                    int id = lib.registerMember(m);
                    Theme.showInfo(dlg, "Registered", "Member registered with ID " + id + ".");
                } else {
                    lib.updateMember(m);
                    Theme.showInfo(dlg, "Updated", "Member updated.");
                }
                dlg.dispose();
                loadMembers();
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

    private void addDialogField(JPanel p, String label, JTextField field) {
        JLabel lbl = Theme.fieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.setAlignmentX(LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(5));
        p.add(field);
    }

    private void showHistoryDialog(Member m) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Loan History - " + m.fullName, true);
        dlg.setSize(760, 420);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(20, 20, 20, 20));

        String[] cols = {"Loan", "Book", "Issued", "Due", "Returned", "Late", "Fine"};
        DefaultTableModel histModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        try {
            List<Loan> list = lib.memberHistory(m.id);
            for (Loan l : list) {
                histModel.addRow(new Object[]{
                        l.id,
                        l.bookTitle,
                        l.issueDate,
                        l.dueDate,
                        l.returnDate.isEmpty() ? "-" : l.returnDate,
                        l.daysLate > 0 ? l.daysLate + " d" : "-",
                        Utils.money(l.fine)
                });
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
            return;
        }

        JTable tbl = new JTable(histModel);
        JScrollPane sp = new JScrollPane(tbl);
        Theme.styleTable(tbl, sp);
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
}
