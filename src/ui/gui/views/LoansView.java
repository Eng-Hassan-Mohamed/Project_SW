package ui.gui.views;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import config.Config;
import models.Book;
import models.Loan;
import models.Member;
import models.Stats;
import services.AuthService;
import services.LibraryService;
import ui.Utils;
import ui.gui.AppNavigator;
import ui.gui.SearchPicker;
import ui.gui.Theme;

/**
 * 08 Loans screen - issue book, return book, active loans table.
 */
public class LoansView extends JPanel {

    private final AuthService auth;
    private final LibraryService lib;
    private final AppNavigator nav;

    private Theme.RoundedPanel overdueBanner;
    private JLabel bannerMsg;

    private SearchPicker<Member> memberPicker;
    private SearchPicker<Book> bookPicker;
    private JTextField returnLoanIdField;

    private DefaultTableModel model;
    private JTable table;
    private List<Loan> activeList = new ArrayList<Loan>();

    public LoansView(AuthService auth, LibraryService lib, AppNavigator nav) {
        this.auth = auth;
        this.lib = lib;
        this.nav = nav;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Loans");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Issue and return books");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(subtitle);
        top.add(Box.createVerticalStrut(18));

        // Overdue banner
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
        top.add(overdueBanner);
        top.add(Box.createVerticalStrut(18));

        // Two side-by-side cards: Issue a book | Return a book
        JPanel cardsRow = new JPanel(new GridLayout(1, 2, 20, 0));
        cardsRow.setOpaque(false);
        cardsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 206));
        cardsRow.setAlignmentX(LEFT_ALIGNMENT);

        cardsRow.add(buildIssueCard());
        cardsRow.add(buildReturnCard());
        top.add(cardsRow);

        add(top, BorderLayout.NORTH);

        // Active loans section
        JPanel tableWrap = new JPanel(new BorderLayout(0, 10));
        tableWrap.setOpaque(false);

        JLabel tblTitle = new JLabel("Active loans");
        tblTitle.setFont(Theme.FONT_H2);
        tblTitle.setForeground(Theme.INK);
        tableWrap.add(tblTitle, BorderLayout.NORTH);

        String[] cols = {"Loan", "Book", "Member", "Issued", "Due", "Late", ""};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(240);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(120);
        table.getColumnModel().getColumn(5).setPreferredWidth(95);
        table.getColumnModel().getColumn(6).setMaxWidth(95);
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.actionCellRenderer(Theme.PRIMARY));

        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                table.setCursor(col == 6 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || row >= activeList.size()) return;
                Loan l = activeList.get(row);
                returnLoanIdField.setText(String.valueOf(l.id));
                if (col == 6) {
                    doReturnLoan(l.id);
                }
            }
        });

        tableWrap.add(sp, BorderLayout.CENTER);
        add(tableWrap, BorderLayout.CENTER);
    }

    private JPanel buildIssueCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = new JLabel("Issue a book");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JPanel fields = new JPanel(new GridLayout(1, 2, 14, 0));
        fields.setOpaque(false);
        fields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        fields.setAlignmentX(LEFT_ALIGNMENT);

        memberPicker = new SearchPicker<Member>(
                "Search name, ID, phone...",
                m -> m.id,
                m -> "#" + m.id + " - " + m.fullName,
                m -> m.id + " #" + m.id + " " + m.fullName + " " + m.phone + " " + m.email);

        bookPicker = new SearchPicker<Book>(
                "Search title, author, ISBN...",
                b -> b.id,
                b -> "#" + b.id + " - " + b.title + " (" + b.available + "/" + b.total + ")",
                b -> b.id + " #" + b.id + " " + b.title + " " + b.author + " " + b.isbn + " " + b.category);

        JPanel mCol = new JPanel();
        mCol.setOpaque(false);
        mCol.setLayout(new BoxLayout(mCol, BoxLayout.Y_AXIS));
        JLabel mLbl = Theme.fieldLabel("Member");
        mLbl.setAlignmentX(LEFT_ALIGNMENT);
        memberPicker.setAlignmentX(LEFT_ALIGNMENT);
        mCol.add(mLbl);
        mCol.add(Box.createVerticalStrut(6));
        mCol.add(memberPicker);

        JPanel bCol = new JPanel();
        bCol.setOpaque(false);
        bCol.setLayout(new BoxLayout(bCol, BoxLayout.Y_AXIS));
        JLabel bLbl = Theme.fieldLabel("Book");
        bLbl.setAlignmentX(LEFT_ALIGNMENT);
        bookPicker.setAlignmentX(LEFT_ALIGNMENT);
        bCol.add(bLbl);
        bCol.add(Box.createVerticalStrut(6));
        bCol.add(bookPicker);

        fields.add(mCol);
        fields.add(bCol);

        JButton issueBtn = Theme.primaryButton("Issue book");
        issueBtn.setAlignmentX(LEFT_ALIGNMENT);
        issueBtn.addActionListener(e -> onIssue());

        card.add(title);
        card.add(Box.createVerticalStrut(14));
        card.add(fields);
        card.add(Box.createVerticalStrut(16));
        card.add(issueBtn);
        return card;
    }

    private JPanel buildReturnCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = new JLabel("Return a book");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lbl = Theme.fieldLabel("Loan ID (or click Return in the table)");
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        returnLoanIdField = Theme.textField("Enter Loan ID");
        returnLoanIdField.setMaximumSize(new Dimension(260, 40));
        returnLoanIdField.setAlignmentX(LEFT_ALIGNMENT);
        returnLoanIdField.addActionListener(e -> onReturnByInput());

        JButton returnBtn = Theme.primaryButton("Return book");
        returnBtn.setAlignmentX(LEFT_ALIGNMENT);
        returnBtn.addActionListener(e -> onReturnByInput());

        card.add(title);
        card.add(Box.createVerticalStrut(14));
        card.add(lbl);
        card.add(Box.createVerticalStrut(6));
        card.add(returnLoanIdField);
        card.add(Box.createVerticalStrut(16));
        card.add(returnBtn);
        return card;
    }

    public void refresh(String focusAction) {
        loadData();
        if ("ISSUE".equals(focusAction)) {
            memberPicker.focusInput();
        } else if ("RETURN".equals(focusAction)) {
            returnLoanIdField.requestFocusInWindow();
        }
    }

    private void loadData() {
        try {
            Stats s = lib.statistics();
            if (s.overdueLoans > 0) {
                String word = s.overdueLoans == 1 ? "loan is" : "loans are";
                bannerMsg.setText(s.overdueLoans + " " + word + " overdue. Contact the member to return the book.");
                overdueBanner.setVisible(true);
            } else {
                overdueBanner.setVisible(false);
            }

            List<Member> activeMembers = new ArrayList<Member>();
            for (Member m : lib.listMembers()) {
                if (m.active) {
                    activeMembers.add(m);
                }
            }
            memberPicker.setItems(activeMembers);
            bookPicker.setItems(lib.listBooks());

            activeList = lib.activeLoans();
            model.setRowCount(0);
            for (Loan l : activeList) {
                String lateStr = l.daysLate > 0 ? l.daysLate + (l.daysLate == 1 ? " day" : " days") : "-";
                model.addRow(new Object[]{
                        l.id, l.bookTitle, l.memberName, l.issueDate, l.dueDate, lateStr, "Return"
                });
            }
        } catch (Exception e) {
            Theme.showError(this, "Failed to load loans: " + e.getMessage());
        }
    }

    private void onIssue() {
        Member m = memberPicker.getSelectedItem();
        Book b = bookPicker.getSelectedItem();
        if (m == null || b == null) {
            Theme.showError(this, "Please search and select both an active member and a book.");
            return;
        }
        try {
            int loanId = lib.issueBook(b.id, m.id, auth.current().id);
            Theme.showInfo(this, "Book Issued",
                    "Book issued successfully.\nLoan ID: " + loanId + "\nReturn within " + Config.LOAN_DAYS + " days.");
            memberPicker.clearSelection();
            bookPicker.clearSelection();
            loadData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void onReturnByInput() {
        String txt = returnLoanIdField.getText().trim();
        int loanId;
        try {
            loanId = Integer.parseInt(txt);
        } catch (NumberFormatException ex) {
            Theme.showError(this, "Please enter a valid Loan ID.");
            return;
        }
        doReturnLoan(loanId);
    }

    private void doReturnLoan(int loanId) {
        if (!Theme.confirm(this, "Confirm Return", "Mark Loan #" + loanId + " as returned?")) {
            return;
        }
        try {
            Loan l = lib.returnBook(loanId);
            String msg = "Book returned: " + l.bookTitle + "\n";
            if (l.fine > 0) {
                msg += "Late by " + l.daysLate + " day(s).\nFINE = " + Utils.money(l.fine);
            } else {
                msg += "Returned on time. No fine.";
            }
            Theme.showInfo(this, "Book Returned", msg);
            returnLoanIdField.setText("");
            loadData();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
