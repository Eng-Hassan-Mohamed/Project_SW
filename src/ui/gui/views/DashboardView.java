package ui.gui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import models.Loan;
import models.Stats;
import services.LibraryService;
import ui.gui.AppNavigator;
import ui.gui.Theme;

/**
 * 04 Dashboard screen.
 */
public class DashboardView extends JPanel {

    private final LibraryService lib;
    private final AppNavigator nav;

    private Theme.RoundedPanel overdueBanner;
    private JLabel bannerMsg;

    private JLabel valTitles;
    private JLabel valMembers;
    private JLabel valActiveLoans;
    private JLabel valOverdue;

    private DefaultTableModel recentModel;

    public DashboardView(LibraryService lib, AppNavigator nav) {
        this.lib = lib;
        this.nav = nav;

        setBackground(Theme.BG);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        // Page Header
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Dashboard");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        JLabel subtitle = new JLabel("Overview of the library today");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.MUTED);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        root.add(header);
        root.add(Box.createVerticalStrut(20));

        // Warning Banner (hidden when overdue == 0)
        overdueBanner = new Theme.RoundedPanel(10, Theme.WARNING_BG, Theme.WARNING_BORDER);
        overdueBanner.setLayout(new BorderLayout());
        overdueBanner.setBorder(new EmptyBorder(12, 18, 12, 18));
        overdueBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        overdueBanner.setAlignmentX(LEFT_ALIGNMENT);

        bannerMsg = new JLabel(" ");
        bannerMsg.setFont(Theme.FONT_BODY_BOLD);
        bannerMsg.setForeground(Theme.WARNING);
        JButton viewReportBtn = Theme.linkButton("View report");
        viewReportBtn.addActionListener(e -> nav.goReports());

        overdueBanner.add(bannerMsg, BorderLayout.WEST);
        overdueBanner.add(viewReportBtn, BorderLayout.EAST);
        root.add(overdueBanner);
        root.add(Box.createVerticalStrut(20));

        // Stats Row (4 cards)
        JPanel statsRow = new JPanel(new GridLayout(1, 4, 20, 0));
        statsRow.setOpaque(false);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));
        statsRow.setAlignmentX(LEFT_ALIGNMENT);

        valTitles = new JLabel("0");
        valMembers = new JLabel("0");
        valActiveLoans = new JLabel("0");
        valOverdue = new JLabel("0");

        statsRow.add(statCard("Book titles", valTitles, Theme.INK));
        statsRow.add(statCard("Active members", valMembers, Theme.INK));
        statsRow.add(statCard("Active loans", valActiveLoans, Theme.INK));
        statsRow.add(statCard("Overdue loans", valOverdue, Theme.DANGER));

        root.add(statsRow);
        root.add(Box.createVerticalStrut(24));

        // Quick Actions Section
        JLabel qaTitle = new JLabel("Quick actions");
        qaTitle.setFont(Theme.FONT_H2);
        qaTitle.setForeground(Theme.INK);
        qaTitle.setAlignmentX(LEFT_ALIGNMENT);
        root.add(qaTitle);
        root.add(Box.createVerticalStrut(12));

        JPanel qaRow = new JPanel(new GridLayout(1, 4, 20, 0));
        qaRow.setOpaque(false);
        qaRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        qaRow.setAlignmentX(LEFT_ALIGNMENT);

        qaRow.add(actionCard("Issue book", "Lend a book to a member", () -> nav.goLoans("ISSUE")));
        qaRow.add(actionCard("Return book", "Close a loan and see the fine", () -> nav.goLoans("RETURN")));
        qaRow.add(actionCard("Add book", "Add a new title", nav::goAddBook));
        qaRow.add(actionCard("Register member", "Add a new member", () -> nav.goMembers(true)));

        root.add(qaRow);
        root.add(Box.createVerticalStrut(24));

        // Recently Issued Table
        JLabel recentTitle = new JLabel("Recently issued");
        recentTitle.setFont(Theme.FONT_H2);
        recentTitle.setForeground(Theme.INK);
        recentTitle.setAlignmentX(LEFT_ALIGNMENT);
        root.add(recentTitle);
        root.add(Box.createVerticalStrut(12));

        String[] cols = {"Loan", "Book", "Member", "Due date", "Status"};
        recentModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(recentModel);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);
        table.getColumnModel().getColumn(0).setPreferredWidth(70);
        table.getColumnModel().getColumn(0).setMaxWidth(90);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);
        table.getColumnModel().getColumn(2).setPreferredWidth(210);
        table.getColumnModel().getColumn(3).setPreferredWidth(140);
        table.getColumnModel().getColumn(4).setPreferredWidth(140);
        table.getColumnModel().getColumn(4).setCellRenderer(Theme.chipCellRenderer());
        sp.setAlignmentX(LEFT_ALIGNMENT);
        sp.setPreferredSize(new Dimension(800, 260));

        root.add(sp);

        add(root, BorderLayout.CENTER);
    }

    private JPanel statCard(String label, JLabel valueLbl, Color valueColor) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL_BOLD);
        lbl.setForeground(Theme.MUTED);

        valueLbl.setFont(Theme.FONT_STAT);
        valueLbl.setForeground(valueColor);

        card.add(lbl);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLbl);
        return card;
    }

    private JPanel actionCard(String title, String desc, Runnable onClick) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_H3);
        t.setForeground(Theme.PRIMARY);

        JLabel d = new JLabel(desc);
        d.setFont(Theme.FONT_SMALL);
        d.setForeground(Theme.MUTED);

        card.add(t);
        card.add(Box.createVerticalStrut(6));
        card.add(d);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBackground(Theme.HEADER_BG);
                card.setBorderColor(Theme.PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(Theme.SURFACE);
                card.setBorderColor(Theme.BORDER);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }
        });
        return card;
    }

    public void refresh() {
        try {
            Stats s = lib.statistics();
            valTitles.setText(String.valueOf(s.titles));
            valMembers.setText(String.valueOf(s.members));
            valActiveLoans.setText(String.valueOf(s.activeLoans));
            valOverdue.setText(String.valueOf(s.overdueLoans));
            valOverdue.setForeground(s.overdueLoans > 0 ? Theme.DANGER : Theme.INK);

            if (s.overdueLoans > 0) {
                String word = s.overdueLoans == 1 ? "loan is" : "loans are";
                bannerMsg.setText(s.overdueLoans + " " + word + " overdue. Contact the member to return the book.");
                overdueBanner.setVisible(true);
            } else {
                overdueBanner.setVisible(false);
            }

            recentModel.setRowCount(0);
            List<Loan> recent = lib.recentLoans(8);
            for (Loan l : recent) {
                String status;
                if (!l.returnDate.isEmpty()) {
                    status = "Returned";
                } else if (l.daysLate > 0) {
                    status = "Overdue";
                } else {
                    status = "On loan";
                }
                recentModel.addRow(new Object[]{l.id, l.bookTitle, l.memberName, l.dueDate, status});
            }
        } catch (Exception e) {
            Theme.showError(this, "Failed to load dashboard: " + e.getMessage());
        }
    }
}
