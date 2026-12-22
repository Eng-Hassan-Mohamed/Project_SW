package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import config.Config;
import models.BookBorrowStat;
import models.CategoryStat;
import models.LibrarianActivity;
import models.Loan;
import models.MonthlyStat;
import services.LibraryService;
import ui.Utils;
import ui.gui.Theme;

/**
 * Admin Reports & Analytics with CSV export for all 5 report types.
 */
public class AdminReportsView extends JPanel {

    private final LibraryService lib;

    private JComboBox<String> reportSelector;
    private DefaultTableModel model;
    private JTable table;
    private JLabel summaryLabel;

    public AdminReportsView(LibraryService lib) {
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Reports & Analytics");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Generate operational reports from live database records and export to CSV");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(sub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        actions.setAlignmentX(LEFT_ALIGNMENT);
        reportSelector = new JComboBox<String>(new String[]{
                "Monthly Borrowing Activity",
                "Most Borrowed Books",
                "Inventory Status by Category",
                "Librarian Activity",
                "Overdue Books"
        });
        Theme.styleCombo(reportSelector);
        reportSelector.setPreferredSize(new Dimension(260, 40));
        reportSelector.addActionListener(e -> loadSelectedReport());

        JButton exportBtn = Theme.primaryButton("Export CSV");
        exportBtn.addActionListener(e -> exportCsv());

        actions.add(reportSelector);
        actions.add(exportBtn);

        top.add(header);
        top.add(Box.createVerticalStrut(14));
        top.add(actions);
        add(top, BorderLayout.NORTH);

        model = new DefaultTableModel() {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);
        add(sp, BorderLayout.CENTER);

        summaryLabel = new JLabel(" ");
        summaryLabel.setFont(Theme.FONT_SMALL);
        summaryLabel.setForeground(Theme.MUTED);
        add(summaryLabel, BorderLayout.SOUTH);
    }

    public void refresh() {
        loadSelectedReport();
    }

    private void loadSelectedReport() {
        String selected = (String) reportSelector.getSelectedItem();
        if (selected == null) return;
        try {
            if ("Monthly Borrowing Activity".equals(selected)) {
                List<MonthlyStat> list = lib.monthlyBorrowingActivity();
                model.setDataVector(null, new String[]{"Month", "Total Issued", "Returned", "Still Active", "Currently Overdue"});
                for (MonthlyStat m : list) {
                    model.addRow(new Object[]{m.month, m.issuedCount, m.returnedCount, m.activeCount, m.overdueCount});
                }
                summaryLabel.setText("Months recorded: " + list.size());
            } else if ("Most Borrowed Books".equals(selected)) {
                List<BookBorrowStat> list = lib.mostBorrowedBooks(50);
                model.setDataVector(null, new String[]{"Rank", "Book ID", "Title", "Author", "Category", "Total Borrows", "Available / Total"});
                int rank = 1;
                for (BookBorrowStat b : list) {
                    model.addRow(new Object[]{rank++, b.bookId, b.title, b.author, b.category, b.borrowCount, b.available + " / " + b.total});
                }
                summaryLabel.setText("Books ranked: " + list.size());
            } else if ("Inventory Status by Category".equals(selected)) {
                List<CategoryStat> list = lib.categoryStats();
                model.setDataVector(null, new String[]{"Category", "Titles", "Total Copies", "Available", "Borrowed", "Utilization"});
                for (CategoryStat c : list) {
                    String util = c.totalCopies == 0 ? "0%" : Math.round((c.borrowedCopies * 100.0) / c.totalCopies) + "%";
                    model.addRow(new Object[]{c.categoryName, c.titlesCount, c.totalCopies, c.availableCopies, c.borrowedCopies, util});
                }
                summaryLabel.setText("Categories: " + list.size());
            } else if ("Librarian Activity".equals(selected)) {
                List<LibrarianActivity> list = lib.librarianActivities();
                model.setDataVector(null, new String[]{"ID", "Full Name", "Username", "Status", "Total Issued", "Active Loans", "Overdue Issued", "Last Login"});
                for (LibrarianActivity la : list) {
                    model.addRow(new Object[]{
                            la.userId, la.fullName, la.username,
                            la.active ? "Active" : "Inactive",
                            la.totalIssued, la.activeLoans, la.overdueIssued,
                            la.lastLoginAt.isEmpty() ? "Never" : la.lastLoginAt
                    });
                }
                summaryLabel.setText("Registered Librarians: " + list.size());
            } else if ("Overdue Books".equals(selected)) {
                List<Loan> list = lib.overdueLoans();
                model.setDataVector(null, new String[]{"Loan ID", "Book", "Member", "Issued By", "Due Date", "Days Late", "Estimated Fine"});
                double totalExpected = 0;
                for (Loan l : list) {
                    double f = l.daysLate * Config.getFinePerDay();
                    totalExpected += f;
                    model.addRow(new Object[]{
                            l.id, l.bookTitle, l.memberName,
                            l.issuedByName.isEmpty() ? "-" : l.issuedByName,
                            l.dueDate, l.daysLate, Utils.money(f)
                    });
                }
                summaryLabel.setText("Overdue loans: " + list.size() + "  |  Total accrued fines: " + Utils.money(totalExpected));
            }
            Theme.styleTable(table, null);
        } catch (Exception e) {
            Theme.showError(this, "Failed to generate report: " + e.getMessage());
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        String baseName = String.valueOf(reportSelector.getSelectedItem()).toLowerCase().replaceAll("[^a-z0-9]+", "_");
        chooser.setSelectedFile(new File(baseName + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            int cols = model.getColumnCount();
            for (int c = 0; c < cols; c++) {
                if (c > 0) bw.write(',');
                bw.write(csvEscape(model.getColumnName(c)));
            }
            bw.newLine();
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < cols; c++) {
                    if (c > 0) bw.write(',');
                    Object val = model.getValueAt(r, c);
                    bw.write(csvEscape(val == null ? "" : val.toString()));
                }
                bw.newLine();
            }
            Theme.showInfo(this, "Report Exported", "CSV exported to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            Theme.showError(this, "Export failed: " + ex.getMessage());
        }
    }

    private static String csvEscape(String s) {
        boolean quote = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r");
        String out = s.replace("\"", "\"\"");
        return quote ? "\"" + out + "\"" : out;
    }
}
