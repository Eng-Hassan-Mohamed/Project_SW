package ui.gui.admin;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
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
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import models.Book;
import models.Category;
import models.Stats;
import services.LibraryService;
import ui.gui.Theme;

/**
 * Admin Books & Inventory Management view:
 * View, search, filter by category/availability, add/edit/delete books, and manage categories.
 */
public class AdminBooksView extends JPanel {

    private final LibraryService lib;

    private JLabel kpiTitles;
    private JLabel kpiTotalCopies;
    private JLabel kpiAvailable;
    private JLabel kpiOnLoan;

    private JTextField searchField;
    private JComboBox<String> categoryFilter;
    private JComboBox<String> availabilityFilter;

    private DefaultTableModel model;
    private JTable table;
    private List<Book> visibleBooks = new ArrayList<Book>();
    private boolean suppressingFilterEvents = false;

    private static class CatItem {
        final int id;
        final String name;

        CatItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public AdminBooksView(LibraryService lib) {
        this.lib = lib;

        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Books & Inventory Management");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.INK);
        JLabel sub = new JLabel("Manage titles, categories, copy counts, and monitor shelf availability");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.MUTED);
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(sub);

        JPanel hdrBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        hdrBtns.setOpaque(false);
        JButton catBtn = Theme.secondaryButton("Manage Categories");
        catBtn.addActionListener(e -> openCategoriesDialog());
        JButton addBookBtn = Theme.primaryButton("+ Add Book");
        addBookBtn.addActionListener(e -> openBookDialog(null));
        hdrBtns.add(catBtn);
        hdrBtns.add(addBookBtn);

        header.add(titles, BorderLayout.WEST);
        header.add(hdrBtns, BorderLayout.EAST);
        top.add(header);
        top.add(Box.createVerticalStrut(16));

        // Summary KPI strip
        JPanel strip = new JPanel(new GridLayout(1, 4, 14, 0));
        strip.setOpaque(false);
        strip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        strip.setAlignmentX(LEFT_ALIGNMENT);
        kpiTitles = new JLabel("0");
        kpiTotalCopies = new JLabel("0");
        kpiAvailable = new JLabel("0");
        kpiOnLoan = new JLabel("0");
        strip.add(miniCard("Total Titles", kpiTitles));
        strip.add(miniCard("Total Copies", kpiTotalCopies));
        strip.add(miniCard("Available Copies", kpiAvailable));
        strip.add(miniCard("Currently On Loan", kpiOnLoan));
        top.add(strip);
        top.add(Box.createVerticalStrut(16));

        // Filter bar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        toolbar.setOpaque(false);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);

        searchField = Theme.textField("Search ISBN, title, author, category...");
        searchField.setPreferredSize(new Dimension(320, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });

        categoryFilter = new JComboBox<String>();
        Theme.styleCombo(categoryFilter);
        categoryFilter.setPreferredSize(new Dimension(180, 40));
        categoryFilter.addActionListener(e -> {
            if (!suppressingFilterEvents) applyFilters();
        });

        availabilityFilter = new JComboBox<String>(new String[]{"All Stock", "Available Only", "Out of Stock"});
        Theme.styleCombo(availabilityFilter);
        availabilityFilter.setPreferredSize(new Dimension(150, 40));
        availabilityFilter.addActionListener(e -> {
            if (!suppressingFilterEvents) applyFilters();
        });

        toolbar.add(searchField);
        toolbar.add(categoryFilter);
        toolbar.add(availabilityFilter);
        top.add(toolbar);

        add(top, BorderLayout.NORTH);

        String[] cols = {"ID", "ISBN", "Title", "Author", "Category", "Year", "Avail", "Total", "Borrowed", "Edit", "Delete"};
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleTable(table, sp);

        table.getColumnModel().getColumn(0).setMaxWidth(54);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(210);
        table.getColumnModel().getColumn(3).setPreferredWidth(150);
        table.getColumnModel().getColumn(4).setPreferredWidth(135);
        table.getColumnModel().getColumn(5).setMaxWidth(64);
        table.getColumnModel().getColumn(6).setMaxWidth(64);
        table.getColumnModel().getColumn(7).setMaxWidth(64);
        table.getColumnModel().getColumn(8).setMaxWidth(80);
        table.getColumnModel().getColumn(9).setMaxWidth(64);
        table.getColumnModel().getColumn(9).setCellRenderer(Theme.actionCellRenderer(Theme.PRIMARY));
        table.getColumnModel().getColumn(10).setMaxWidth(74);
        table.getColumnModel().getColumn(10).setCellRenderer(Theme.actionCellRenderer(Theme.DANGER));

        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                table.setCursor(col >= 9 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || row >= visibleBooks.size()) return;
                Book b = visibleBooks.get(row);
                if (col == 9 || (e.getClickCount() == 2 && col < 9)) {
                    openBookDialog(b);
                } else if (col == 10) {
                    deleteBook(b);
                }
            }
        });

        add(sp, BorderLayout.CENTER);
    }

    private JPanel miniCard(String label, JLabel valLbl) {
        Theme.RoundedPanel card = new Theme.RoundedPanel(10, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel l = new JLabel(label);
        l.setFont(Theme.FONT_SMALL_BOLD);
        l.setForeground(Theme.MUTED);
        valLbl.setFont(Theme.FONT_H2);
        valLbl.setForeground(Theme.INK);
        card.add(l, BorderLayout.WEST);
        card.add(valLbl, BorderLayout.EAST);
        return card;
    }

    public void refresh() {
        reloadCategoriesFilter();
        applyFilters();
    }

    private void reloadCategoriesFilter() {
        suppressingFilterEvents = true;
        String prev = (String) categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All Categories");
        try {
            for (Category c : lib.categories()) {
                categoryFilter.addItem(c.name);
            }
            if (prev != null) {
                categoryFilter.setSelectedItem(prev);
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        } finally {
            suppressingFilterEvents = false;
        }
    }

    private void applyFilters() {
        try {
            Stats s = lib.statistics();
            kpiTitles.setText(String.valueOf(s.titles));
            kpiTotalCopies.setText(String.valueOf(s.copies));
            kpiAvailable.setText(String.valueOf(s.availableCopies));
            kpiOnLoan.setText(String.valueOf(s.borrowedCopies));

            String q = searchField.getText().trim();
            List<Book> base = q.isEmpty() ? lib.listBooks() : lib.searchBooks(q);
            String catSel = (String) categoryFilter.getSelectedItem();
            String availSel = (String) availabilityFilter.getSelectedItem();

            visibleBooks = new ArrayList<Book>();
            model.setRowCount(0);
            for (Book b : base) {
                if (catSel != null && !"All Categories".equals(catSel) && !catSel.equals(b.category)) {
                    continue;
                }
                if ("Available Only".equals(availSel) && b.available <= 0) {
                    continue;
                }
                if ("Out of Stock".equals(availSel) && b.available > 0) {
                    continue;
                }
                visibleBooks.add(b);
                int onLoan = Math.max(0, b.total - b.available);
                model.addRow(new Object[]{
                        b.id, b.isbn, b.title, b.author, b.category, b.year,
                        b.available, b.total, onLoan, "Edit", "Delete"
                });
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    private void deleteBook(Book b) {
        if (!Theme.confirm(this, "Confirm Delete",
                "Delete book '" + b.title + "' (ISBN: " + b.isbn + ")?")) {
            return;
        }
        try {
            lib.deleteBook(b.id);
            Theme.showInfo(this, "Deleted", "Book deleted successfully.");
            applyFilters();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void openBookDialog(Book existing) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, existing == null ? "Add Book" : "Edit Book #" + existing.id, true);
        dlg.setSize(480, 480);
        dlg.setLocationRelativeTo(this);

        JPanel body = new JPanel();
        body.setBackground(Theme.SURFACE);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(24, 24, 24, 24));

        JTextField isbnField = Theme.textField("e.g. 9780132350884");
        JTextField titleField = Theme.textField("Book title");
        JTextField authorField = Theme.textField("Author name");
        JComboBox<CatItem> catBox = new JComboBox<CatItem>();
        Theme.styleCombo(catBox);
        JTextField yearField = Theme.textField("e.g. 2024");
        JTextField copiesField = Theme.textField("e.g. 3");

        try {
            for (Category c : lib.categories()) {
                CatItem ci = new CatItem(c.id, c.name);
                catBox.addItem(ci);
                if (existing != null && c.id == existing.categoryId) {
                    catBox.setSelectedItem(ci);
                }
            }
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
            return;
        }

        if (existing != null) {
            isbnField.setText(existing.isbn);
            titleField.setText(existing.title);
            authorField.setText(existing.author);
            yearField.setText(String.valueOf(existing.year));
            copiesField.setText(String.valueOf(existing.total));
        } else {
            copiesField.setText("1");
        }

        addField(body, "ISBN *", isbnField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Title *", titleField);
        body.add(Box.createVerticalStrut(10));
        addField(body, "Author *", authorField);
        body.add(Box.createVerticalStrut(10));

        JLabel catLbl = Theme.fieldLabel("Category *");
        catLbl.setAlignmentX(LEFT_ALIGNMENT);
        catBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        catBox.setAlignmentX(LEFT_ALIGNMENT);
        body.add(catLbl);
        body.add(Box.createVerticalStrut(5));
        body.add(catBox);
        body.add(Box.createVerticalStrut(10));

        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JPanel yCol = new JPanel();
        yCol.setOpaque(false);
        yCol.setLayout(new BoxLayout(yCol, BoxLayout.Y_AXIS));
        addField(yCol, "Publish Year *", yearField);

        JPanel cCol = new JPanel();
        cCol.setOpaque(false);
        cCol.setLayout(new BoxLayout(cCol, BoxLayout.Y_AXIS));
        addField(cCol, "Total Copies *", copiesField);

        row.add(yCol);
        row.add(cCol);
        body.add(row);
        body.add(Box.createVerticalStrut(20));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.setAlignmentX(LEFT_ALIGNMENT);
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton save = Theme.primaryButton(existing == null ? "Add Book" : "Save Changes");
        save.addActionListener(e -> {
            CatItem ci = (CatItem) catBox.getSelectedItem();
            if (ci == null) {
                Theme.showError(dlg, "Please add a category first.");
                return;
            }
            int yr;
            int tot;
            try {
                yr = Integer.parseInt(yearField.getText().trim());
                tot = Integer.parseInt(copiesField.getText().trim());
            } catch (NumberFormatException ex) {
                Theme.showError(dlg, "Year and Total Copies must be valid numbers.");
                return;
            }
            Book b = existing == null ? new Book() : existing;
            b.isbn = isbnField.getText().trim();
            b.title = titleField.getText().trim();
            b.author = authorField.getText().trim();
            b.categoryId = ci.id;
            b.year = yr;
            b.total = tot;
            try {
                if (existing == null) {
                    lib.addBook(b);
                } else {
                    lib.updateBook(b);
                }
                dlg.dispose();
                applyFilters();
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

    private void openCategoriesDialog() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Manage Book Categories", true);
        dlg.setSize(480, 420);
        dlg.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(20, 20, 20, 20));

        DefaultTableModel catModel = new DefaultTableModel(new String[]{"ID", "Category Name"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable catTable = new JTable(catModel);
        JScrollPane sp = new JScrollPane(catTable);
        Theme.styleTable(catTable, sp);
        catTable.getColumnModel().getColumn(0).setMaxWidth(70);

        Runnable reload = () -> {
            catModel.setRowCount(0);
            for (Category c : lib.categories()) {
                catModel.addRow(new Object[]{c.id, c.name});
            }
        };
        reload.run();

        JPanel addBar = new JPanel(new BorderLayout(8, 0));
        addBar.setOpaque(false);
        JTextField newCatField = Theme.textField("New category name...");
        JButton addBtn = Theme.primaryButton("+ Add");
        addBtn.addActionListener(e -> {
            try {
                lib.addCategory(newCatField.getText());
                newCatField.setText("");
                reload.run();
                refresh();
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        addBar.add(newCatField, BorderLayout.CENTER);
        addBar.add(addBtn, BorderLayout.EAST);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.setOpaque(false);
        JButton renameBtn = Theme.secondaryButton("Rename Selected");
        renameBtn.addActionListener(e -> {
            int row = catTable.getSelectedRow();
            if (row < 0) {
                Theme.showError(dlg, "Select a category row first.");
                return;
            }
            int id = (Integer) catModel.getValueAt(row, 0);
            String cur = (String) catModel.getValueAt(row, 1);
            String updated = JOptionPane.showInputDialog(dlg, "Rename category:", cur);
            if (updated == null) return;
            try {
                lib.renameCategory(id, updated);
                reload.run();
                refresh();
            } catch (Exception ex) {
                Theme.showError(dlg, ex.getMessage());
            }
        });
        JButton closeBtn = Theme.secondaryButton("Close");
        closeBtn.addActionListener(e -> dlg.dispose());
        bottom.add(renameBtn);
        bottom.add(closeBtn);

        root.add(addBar, BorderLayout.NORTH);
        root.add(sp, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        dlg.setContentPane(root);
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
