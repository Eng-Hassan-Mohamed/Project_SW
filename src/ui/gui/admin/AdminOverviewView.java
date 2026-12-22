package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

import models.Stats;
import services.LibraryService;
import ui.gui.Theme;

/**
 * Admin Overview Dashboard: 8 live DB KPIs + 4 real-data charts.
 */
public class AdminOverviewView extends JPanel {

    private final LibraryService lib;

    private JLabel valTitles;
    private JLabel valCopies;
    private JLabel valAvailable;
    private JLabel valBorrowed;
    private JLabel valLibrarians;
    private JLabel valTotalOps;
    private JLabel valOverdue;
    private JLabel valCategories;

    private AdminCharts.MonthlyActivityChart monthlyChart;
    private AdminCharts.MostBorrowedChart mostBorrowedChart;
    private AdminCharts.CategoryDistributionChart categoryChart;
    private AdminCharts.InventoryStatsChart inventoryChart;

    public AdminOverviewView(LibraryService lib) {
        this.lib = lib;
        setBackground(Theme.BG);
        setLayout(new BorderLayout());

        JPanel root = new JPanel();
        root.setBackground(Theme.BG);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(new EmptyBorder(28, 32, 32, 32));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        header.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Admin Overview");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        JLabel sub = new JLabel("Real-time library statistics, circulation analytics, and staff overview");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.MUTED);
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(sub);

        JButton refreshBtn = Theme.secondaryButton("Refresh Data");
        refreshBtn.addActionListener(e -> refresh());

        header.add(titles, BorderLayout.WEST);
        header.add(refreshBtn, BorderLayout.EAST);
        root.add(header);
        root.add(Box.createVerticalStrut(20));

        // KPI Row 1 (4 cards)
        JPanel row1 = new JPanel(new GridLayout(1, 4, 16, 0));
        row1.setOpaque(false);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        row1.setAlignmentX(LEFT_ALIGNMENT);

        valTitles = new JLabel("0");
        valCopies = new JLabel("0");
        valAvailable = new JLabel("0");
        valBorrowed = new JLabel("0");

        row1.add(kpiCard("Total Books (Titles)", valTitles, Theme.INK));
        row1.add(kpiCard("Total Book Copies", valCopies, Theme.INK));
        row1.add(kpiCard("Available Books", valAvailable, Theme.SUCCESS));
        row1.add(kpiCard("Borrowed Books", valBorrowed, Theme.PRIMARY));

        root.add(row1);
        root.add(Box.createVerticalStrut(14));

        // KPI Row 2 (4 cards)
        JPanel row2 = new JPanel(new GridLayout(1, 4, 16, 0));
        row2.setOpaque(false);
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        row2.setAlignmentX(LEFT_ALIGNMENT);

        valLibrarians = new JLabel("0");
        valTotalOps = new JLabel("0");
        valOverdue = new JLabel("0");
        valCategories = new JLabel("0");

        row2.add(kpiCard("Active Librarians", valLibrarians, Theme.PRIMARY));
        row2.add(kpiCard("Total Borrowing Ops", valTotalOps, Theme.INK));
        row2.add(kpiCard("Overdue Books", valOverdue, Theme.DANGER));
        row2.add(kpiCard("Total Categories", valCategories, Theme.INK));

        root.add(row2);
        root.add(Box.createVerticalStrut(22));

        // 2x2 Charts Grid
        JPanel chartsGrid = new JPanel(new GridLayout(2, 2, 18, 18));
        chartsGrid.setOpaque(false);
        chartsGrid.setAlignmentX(LEFT_ALIGNMENT);

        monthlyChart = new AdminCharts.MonthlyActivityChart();
        mostBorrowedChart = new AdminCharts.MostBorrowedChart();
        categoryChart = new AdminCharts.CategoryDistributionChart();
        inventoryChart = new AdminCharts.InventoryStatsChart();

        chartsGrid.add(chartCard("Borrowing Activity Over Time", "Monthly book issues vs returns", monthlyChart));
        chartsGrid.add(chartCard("Most Borrowed Books", "Top titles by historical loan count", mostBorrowedChart));
        chartsGrid.add(chartCard("Book Categories Distribution", "Copy share across categories", categoryChart));
        chartsGrid.add(chartCard("Library Inventory Statistics", "Shelf availability vs active & overdue loans", inventoryChart));

        root.add(chartsGrid);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel kpiCard(String label, JLabel valueLbl, Color color) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Theme.MUTED);

        valueLbl.setFont(Theme.FONT_STAT);
        valueLbl.setForeground(color);

        card.add(lbl);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLbl);
        return card;
    }

    private JPanel chartCard(String title, String subtitle, JPanel chartPanel) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setPreferredSize(new Dimension(440, 290));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_H3);
        t.setForeground(Theme.INK);
        JLabel s = new JLabel(subtitle);
        s.setFont(Theme.FONT_SMALL);
        s.setForeground(Theme.MUTED);
        head.add(t);
        head.add(Box.createVerticalStrut(2));
        head.add(s);

        card.add(head, BorderLayout.NORTH);
        card.add(chartPanel, BorderLayout.CENTER);
        return card;
    }

    public void refresh() {
        try {
            Stats s = lib.statistics();
            valTitles.setText(String.valueOf(s.titles));
            valCopies.setText(String.valueOf(s.copies));
            valAvailable.setText(String.valueOf(s.availableCopies));
            valBorrowed.setText(String.valueOf(s.borrowedCopies));
            valLibrarians.setText(String.valueOf(s.activeLibrarians));
            valTotalOps.setText(String.valueOf(s.totalLoans));
            valOverdue.setText(String.valueOf(s.overdueLoans));
            valOverdue.setForeground(s.overdueLoans > 0 ? Theme.DANGER : Theme.INK);
            valCategories.setText(String.valueOf(s.categoriesCount));

            monthlyChart.setData(lib.monthlyBorrowingActivity());
            mostBorrowedChart.setData(lib.mostBorrowedBooks(5));
            categoryChart.setData(lib.categoryStats());
            inventoryChart.setStats(s);
        } catch (Exception e) {
            Theme.showError(this, "Failed to load admin overview: " + e.getMessage());
        }
    }
}
