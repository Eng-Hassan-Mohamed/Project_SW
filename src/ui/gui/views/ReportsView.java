package ui.gui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import config.Config;
import models.Loan;
import models.Stats;
import services.LibraryService;
import ui.Utils;
import ui.gui.Theme;

/**
 * 09 Reports screen - library statistics and overdue loans with calculated fines.
 */
public class ReportsView extends JPanel {

    private final LibraryService lib;

    private JLabel valTitles;
    private JLabel valCopies;
    private JLabel valAvailable;
    private JLabel valMembers;
    private JLabel valActiveLoans;
    private JLabel valOverdue;
    private JLabel valFines;

    private DefaultTableModel model;

    public ReportsView(LibraryService lib) {
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Reports");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Overdue loans and library statistics");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(subtitle);
        top.add(Box.createVerticalStrut(20));

        // Stats Row 1 (4 cards)
        JPanel row1 = new JPanel(new GridLayout(1, 4, 20, 0));
        row1.setOpaque(false);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        row1.setAlignmentX(LEFT_ALIGNMENT);

        valTitles = new JLabel("0");
        valCopies = new JLabel("0");
        valAvailable = new JLabel("0");
        valMembers = new JLabel("0");

        row1.add(statCard("Book titles", valTitles, Theme.INK));
        row1.add(statCard("Total copies", valCopies, Theme.INK));
        row1.add(statCard("Available copies", valAvailable, Theme.PRIMARY));
        row1.add(statCard("Active members", valMembers, Theme.INK));

        top.add(row1);
        top.add(Box.createVerticalStrut(14));

        // Stats Row 2 (3 cards)
        JPanel row2 = new JPanel(new GridLayout(1, 3, 20, 0));
        row2.setOpaque(false);
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        row2.setAlignmentX(LEFT_ALIGNMENT);

        valActiveLoans = new JLabel("0");
        valOverdue = new JLabel("0");
        valFines = new JLabel("0.00");

        row2.add(statCard("Active loans", valActiveLoans, Theme.INK));
        row2.add(statCard("Overdue loans", valOverdue, Theme.DANGER));
        row2.add(statCard("Total fines recorded", valFines, Theme.WARNING));

        top.add(row2);
        add(top, BorderLayout.NORTH);

        // Overdue Loans table
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);

        JLabel tableTitle = new JLabel("Overdue loans");
        tableTitle.setFont(Theme.FONT_H2);
        tableTitle.setForeground(Theme.INK);
        center.add(tableTitle, BorderLayout.NORTH);

        String[] cols = {"Loan", "Book", "Member", "Due date", "Days late", "Fine"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(200);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(110);
        table.getColumnModel().getColumn(5).setPreferredWidth(120);

        center.add(sp, BorderLayout.CENTER);

        JLabel fineNote = new JLabel("Fine = days late x " + Utils.money(Config.FINE_PER_DAY) + " per day.");
        fineNote.setFont(Theme.FONT_SMALL);
        fineNote.setForeground(Theme.MUTED);
        center.add(fineNote, BorderLayout.SOUTH);

        add(center, BorderLayout.CENTER);
    }

    private JPanel statCard(String label, JLabel valueLbl, Color valueColor) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Theme.MUTED);

        valueLbl.setFont(Theme.FONT_STAT);
        valueLbl.setForeground(valueColor);

        card.add(lbl);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLbl);
        return card;
    }

    public void refresh() {
        try {
            Stats s = lib.statistics();
            valTitles.setText(String.valueOf(s.titles));
            valCopies.setText(String.valueOf(s.copies));
            valAvailable.setText(String.valueOf(s.availableCopies));
            valMembers.setText(String.valueOf(s.members));
            valActiveLoans.setText(String.valueOf(s.activeLoans));
            valOverdue.setText(String.valueOf(s.overdueLoans));
            valOverdue.setForeground(s.overdueLoans > 0 ? Theme.DANGER : Theme.INK);
            valFines.setText(Utils.money(s.totalFines));

            model.setRowCount(0);
            List<Loan> overdue = lib.overdueLoans();
            for (Loan l : overdue) {
                double expectedFine = l.daysLate * Config.FINE_PER_DAY;
                model.addRow(new Object[]{
                        l.id, l.bookTitle, l.memberName, l.dueDate, l.daysLate, Utils.money(expectedFine)
                });
            }
        } catch (Exception e) {
            Theme.showError(this, "Failed to load reports: " + e.getMessage());
        }
    }
}
