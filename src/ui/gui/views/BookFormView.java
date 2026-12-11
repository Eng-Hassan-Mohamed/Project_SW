package ui.gui.views;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import models.Book;
import models.Category;
import services.AuthService;
import services.LibraryService;
import ui.gui.AppNavigator;
import ui.gui.Theme;

/**
 * 06 Add / Edit Book screen.
 */
public class BookFormView extends JPanel {

    private final AuthService auth;
    private final LibraryService lib;
    private final AppNavigator nav;

    private Book editingBook = null;

    private JLabel titleLabel;
    private JLabel subLabel;
    private JTextField isbnField;
    private JTextField titleField;
    private JTextField authorField;
    private JComboBox<CategoryItem> categoryBox;
    private JTextField yearField;
    private JTextField copiesField;
    private JButton deleteBtn;

    private static class CategoryItem {
        final int id;
        final String name;

        CategoryItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public BookFormView(AuthService auth, LibraryService lib, AppNavigator nav) {
        this.auth = auth;
        this.lib = lib;
        this.nav = nav;

        setBackground(Theme.BG);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(32, 36, 32, 36));

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        JButton backBtn = Theme.linkButton("← Back to books");
        backBtn.setAlignmentX(LEFT_ALIGNMENT);
        backBtn.addActionListener(e -> nav.goBooks());

        titleLabel = new JLabel("Add book");
        titleLabel.setFont(Theme.FONT_TITLE);
        titleLabel.setForeground(Theme.INK);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        subLabel = new JLabel("Fill in the details and save");
        subLabel.setFont(Theme.FONT_BODY);
        subLabel.setForeground(Theme.MUTED);
        subLabel.setAlignmentX(LEFT_ALIGNMENT);

        root.add(backBtn);
        root.add(Box.createVerticalStrut(12));
        root.add(titleLabel);
        root.add(Box.createVerticalStrut(4));
        root.add(subLabel);
        root.add(Box.createVerticalStrut(22));

        // Form card
        Theme.RoundedPanel card = new Theme.RoundedPanel(12, Theme.SURFACE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(28, 28, 28, 28));
        card.setMaximumSize(new Dimension(640, 520));
        card.setPreferredSize(new Dimension(640, 500));
        card.setAlignmentX(LEFT_ALIGNMENT);

        isbnField = Theme.textField("e.g. 9780132350884");
        titleField = Theme.textField("Book title");
        authorField = Theme.textField("Author name");
        categoryBox = new JComboBox<CategoryItem>();
        Theme.styleCombo(categoryBox);
        yearField = Theme.textField("e.g. 2024");
        copiesField = Theme.textField("e.g. 3");

        addField(card, "ISBN", isbnField);
        card.add(Box.createVerticalStrut(14));
        addField(card, "Title", titleField);
        card.add(Box.createVerticalStrut(14));
        addField(card, "Author", authorField);
        card.add(Box.createVerticalStrut(14));

        JPanel twoCols = new JPanel(new GridLayout(1, 2, 18, 0));
        twoCols.setOpaque(false);
        twoCols.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        twoCols.setAlignmentX(LEFT_ALIGNMENT);

        JPanel catCol = new JPanel();
        catCol.setOpaque(false);
        catCol.setLayout(new BoxLayout(catCol, BoxLayout.Y_AXIS));
        JLabel catLbl = Theme.fieldLabel("Category");
        catLbl.setAlignmentX(LEFT_ALIGNMENT);
        categoryBox.setAlignmentX(LEFT_ALIGNMENT);
        catCol.add(catLbl);
        catCol.add(Box.createVerticalStrut(6));
        catCol.add(categoryBox);

        JPanel yearCol = new JPanel();
        yearCol.setOpaque(false);
        yearCol.setLayout(new BoxLayout(yearCol, BoxLayout.Y_AXIS));
        JLabel yrLbl = Theme.fieldLabel("Publish year");
        yrLbl.setAlignmentX(LEFT_ALIGNMENT);
        yearField.setAlignmentX(LEFT_ALIGNMENT);
        yearCol.add(yrLbl);
        yearCol.add(Box.createVerticalStrut(6));
        yearCol.add(yearField);

        twoCols.add(catCol);
        twoCols.add(yearCol);
        card.add(twoCols);
        card.add(Box.createVerticalStrut(14));

        copiesField.setMaximumSize(new Dimension(280, 40));
        addField(card, "Total copies", copiesField);
        card.add(Box.createVerticalStrut(24));

        JPanel btnBar = new JPanel(new BorderLayout());
        btnBar.setOpaque(false);
        btnBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnBar.setAlignmentX(LEFT_ALIGNMENT);

        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftBtns.setOpaque(false);
        JButton saveBtn = Theme.primaryButton("Save book");
        saveBtn.addActionListener(e -> onSave());
        JButton cancelBtn = Theme.secondaryButton("Cancel");
        cancelBtn.addActionListener(e -> nav.goBooks());
        leftBtns.add(saveBtn);
        leftBtns.add(cancelBtn);

        deleteBtn = Theme.dangerButton("Delete book");
        deleteBtn.addActionListener(e -> onDelete());

        btnBar.add(leftBtns, BorderLayout.WEST);
        btnBar.add(deleteBtn, BorderLayout.EAST);
        card.add(btnBar);

        root.add(card);
        add(root, BorderLayout.NORTH);
    }

    private void addField(JPanel parent, String label, JTextField field) {
        JLabel lbl = Theme.fieldLabel(label);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        if (field.getMaximumSize().width == Integer.MAX_VALUE || field != copiesField) {
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        }
        parent.add(lbl);
        parent.add(Box.createVerticalStrut(6));
        parent.add(field);
    }

    public void openForAdd() {
        editingBook = null;
        titleLabel.setText("Add book");
        subLabel.setText("Fill in the details and save");
        loadCategories(0);
        isbnField.setText("");
        titleField.setText("");
        authorField.setText("");
        yearField.setText("");
        copiesField.setText("1");
        deleteBtn.setVisible(false);
        isbnField.requestFocusInWindow();
    }

    public void openForEdit(Book b) {
        editingBook = b;
        titleLabel.setText("Edit book #" + b.id);
        subLabel.setText("Update book details or total copies");
        loadCategories(b.categoryId);
        isbnField.setText(b.isbn);
        titleField.setText(b.title);
        authorField.setText(b.author);
        yearField.setText(String.valueOf(b.year));
        copiesField.setText(String.valueOf(b.total));
        deleteBtn.setVisible(auth.isAdmin());
        titleField.requestFocusInWindow();
    }

    private void loadCategories(int selectedId) {
        categoryBox.removeAllItems();
        try {
            for (Category c : lib.categories()) {
                CategoryItem item = new CategoryItem(c.id, c.name);
                categoryBox.addItem(item);
                if (c.id == selectedId) {
                    categoryBox.setSelectedItem(item);
                }
            }
        } catch (Exception e) {
            Theme.showError(this, "Could not load categories: " + e.getMessage());
        }
    }

    private void onSave() {
        CategoryItem cat = (CategoryItem) categoryBox.getSelectedItem();
        if (cat == null) {
            Theme.showError(this, "Please create/select a category first.");
            return;
        }
        int year;
        int total;
        try {
            year = Integer.parseInt(yearField.getText().trim());
        } catch (NumberFormatException ex) {
            Theme.showError(this, "Publish year must be a valid number (e.g. 2024).");
            return;
        }
        try {
            total = Integer.parseInt(copiesField.getText().trim());
        } catch (NumberFormatException ex) {
            Theme.showError(this, "Total copies must be a valid number.");
            return;
        }

        Book b = editingBook == null ? new Book() : editingBook;
        b.isbn = isbnField.getText().trim();
        b.title = titleField.getText().trim();
        b.author = authorField.getText().trim();
        b.categoryId = cat.id;
        b.year = year;
        b.total = total;

        try {
            if (editingBook == null) {
                int id = lib.addBook(b);
                Theme.showInfo(this, "Book Added", "Book added with ID " + id + ".");
            } else {
                lib.updateBook(b);
                Theme.showInfo(this, "Book Updated", "Book #" + b.id + " updated successfully.");
            }
            nav.goBooks();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    private void onDelete() {
        if (editingBook == null) return;
        if (!Theme.confirm(this, "Delete Book",
                "Are you sure you want to delete '" + editingBook.title + "'?")) {
            return;
        }
        try {
            lib.deleteBook(editingBook.id);
            Theme.showInfo(this, "Deleted", "Book deleted.");
            nav.goBooks();
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
