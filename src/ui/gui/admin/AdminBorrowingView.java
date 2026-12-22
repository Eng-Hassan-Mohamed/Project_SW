package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import config.Config;
import models.Loan;
import services.LibraryService;
import ui.Utils;
import ui.gui.Theme;

/**
 * Admin Borrowing Management: view all borrowing records, active, returned, overdue, and history.
 */
public class AdminBorrowingView extends JPanel {

    private final LibraryService lib;

    private JTextField searchField;
    private JComboBox<String> statusFilter;
    private DefaultTableModel model;
    private JLabel countLabel;

    public AdminBorrowingView(LibraryService lib) {
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Borrowing & Circulation Monitor");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Audit all borrowing records, active loans, returned books, and overdue accounts");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);

        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(sub);
        top.add(Box.createVerticalStrut(18));

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        searchField = Theme.textField("Search Loan ID, book, member, or librarian...");
        searchField.setPreferredSize(new Dimension(340, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadLoans(); }
            @Override public void removeUpdate(DocumentEvent e) { loadLoans(); }
            @Override public void changedUpdate(DocumentEvent e) { loadLoans(); }
        });

        statusFilter = new JComboBox<String>(new String[]{"All Records", "Active", "Overdue", "Returned"});
        Theme.styleCombo(statusFilter);
        statusFilter.setPreferredSize(new Dimension(150, 40));
        statusFilter.addActionListener(e -> loadLoans());

        left.add(searchField);
        left.add(statusFilter);

        JButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> loadLoans());

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(refreshBtn, BorderLayout.EAST);
        top.add(toolbar);

        add(top, BorderLayout.NORTH);

        String[] cols = {"Loan", "Book", "Member", "Issued By", "Issue Date", "Due Date", "Return Date", "Late", "Fine", "Status"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(2).setPreferredWidth(145);
        table.getColumnModel().getColumn(3).setPreferredWidth(135);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
        table.getColumnModel().getColumn(7).setMaxWidth(75);
        table.getColumnModel().getColumn(8).setMaxWidth(85);
        table.getColumnModel().getColumn(9).setPreferredWidth(105);
        table.getColumnModel().getColumn(9).setCellRenderer(Theme.chipCellRenderer());

        add(sp, BorderLayout.CENTER);

        countLabel = new JLabel("0 records");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.MUTED);
        add(countLabel, BorderLayout.SOUTH);
    }

    public void refresh() {
        searchField.setText("");
        loadLoans();
    }

    private void loadLoans() {
        try {
            String sel = (String) statusFilter.getSelectedItem();
            String st = "All Records".equals(sel) ? "ALL" : sel.toUpperCase();
            List<Loan> list = lib.allLoans(st, searchField.getText().trim());
            model.setRowCount(0);
            for (Loan l : list) {
                String status;
                double fineVal = l.fine;
                if (!l.returnDate.isEmpty()) {
                    status = "Returned";
                } else if (l.daysLate > 0) {
                    status = "Overdue";
                    fineVal = l.daysLate * Config.getFinePerDay();
                } else {
                    status = "Active";
                }
                model.addRow(new Object[]{
                        l.id,
                        l.bookTitle,
                        l.memberName,
                        l.issuedByName.isEmpty() ? "-" : l.issuedByName,
                        l.issueDate,
                        l.dueDate,
                        l.returnDate.isEmpty() ? "-" : l.returnDate,
                        l.daysLate > 0 ? l.daysLate + " d" : "-",
                        Utils.money(fineVal),
                        status
                });
            }
            countLabel.setText("Showing " + list.size() + " borrowing record(s)");
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }
}
