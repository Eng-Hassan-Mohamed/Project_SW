package ui.gui.views;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import models.Book;
import services.LibraryService;
import ui.gui.AppNavigator;
import ui.gui.Theme;

/**
 * 05 Books screen - search, add category, add/edit books.
 */
public class BooksView extends JPanel {

    private final LibraryService lib;
    private final AppNavigator nav;

    private JTextField searchField;
    private DefaultTableModel model;
    private JTable table;
    private JLabel countLabel;
    private List<Book> currentBooks = new ArrayList<Book>();
    private int totalBooksCount = 0;

    public BooksView(LibraryService lib, AppNavigator nav) {
        this.lib = lib;
        this.nav = nav;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(32, 36, 32, 36));

        // Top section: Header + Toolbar
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Books");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Search, add and manage the catalogue");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(subtitle);
        top.add(Box.createVerticalStrut(20));

        // Toolbar
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);

        searchField = Theme.textField("Search by title, author, ISBN or category...");
        searchField.setPreferredSize(new Dimension(400, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadBooks(); }
            @Override public void removeUpdate(DocumentEvent e) { loadBooks(); }
            @Override public void changedUpdate(DocumentEvent e) { loadBooks(); }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);

        JButton addCatBtn = Theme.secondaryButton("+ Add category");
        addCatBtn.addActionListener(e -> onAddCategory());

        JButton addBookBtn = Theme.primaryButton("+ Add book");
        addBookBtn.addActionListener(e -> nav.goAddBook());

        actions.add(addCatBtn);
        actions.add(addBookBtn);

        toolbar.add(searchField, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);
        top.add(toolbar);

        add(top, BorderLayout.NORTH);

        // Table
        String[] cols = {"ID", "ISBN", "Title", "Author", "Category", "Year", "Copies", ""};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        table.getColumnModel().getColumn(4).setPreferredWidth(140);
        table.getColumnModel().getColumn(5).setMaxWidth(75);
        table.getColumnModel().getColumn(6).setMaxWidth(85);
        table.getColumnModel().getColumn(7).setMaxWidth(80);
        table.getColumnModel().getColumn(7).setCellRenderer(Theme.actionCellRenderer(Theme.PRIMARY));

        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                table.setCursor(col == 7 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row >= 0 && row < currentBooks.size() && (col == 7 || e.getClickCount() == 2)) {
                    nav.goEditBook(currentBooks.get(row));
                }
            }
        });

        add(sp, BorderLayout.CENTER);

        countLabel = new JLabel("Showing 0 books");
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.MUTED);
        add(countLabel, BorderLayout.SOUTH);
    }

    public void refresh() {
        searchField.setText("");
        loadBooks();
    }

    private void loadBooks() {
        try {
            String q = searchField.getText().trim();
            List<Book> all = lib.listBooks();
            totalBooksCount = all.size();
            currentBooks = q.isEmpty() ? all : lib.searchBooks(q);

            model.setRowCount(0);
            for (Book b : currentBooks) {
                model.addRow(new Object[]{
                        b.id, b.isbn, b.title, b.author, b.category, b.year,
                        b.available + "/" + b.total, "Edit"
                });
            }
            countLabel.setText("Showing " + currentBooks.size() + " of " + totalBooksCount + " books");
        } catch (Exception e) {
            Theme.showError(this, "Failed to load books: " + e.getMessage());
        }
    }

    private void onAddCategory() {
        String name = JOptionPane.showInputDialog(this, "New category name:", "Add Category", JOptionPane.PLAIN_MESSAGE);
        if (name == null) {
            return;
        }
        try {
            int id = lib.addCategory(name);
            Theme.showInfo(this, "Category Added", "Category added with ID " + id + ".");
            loadBooks();
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }
}
