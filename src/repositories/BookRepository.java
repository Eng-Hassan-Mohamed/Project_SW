package repositories;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import db.Database;
import models.Book;
import models.Category;

// Data access for Books and Categories.
public class BookRepository implements IBookRepository {

    private static final String SELECT_BOOK =
            "SELECT b.BookId, b.ISBN, b.Title, b.Author, b.CategoryId, c.Name AS Category, "
            + "       b.PublishYear, b.TotalCopies, b.AvailableCopies "
            + "FROM Books b JOIN Categories c ON c.CategoryId = b.CategoryId ";

    private Book toBook(HashMap<String, String> r) {
        Book b = new Book();
        b.id = Database.toInt(r, "BookId");
        b.isbn = Database.toStr(r, "ISBN");
        b.title = Database.toStr(r, "Title");
        b.author = Database.toStr(r, "Author");
        b.categoryId = Database.toInt(r, "CategoryId");
        b.category = Database.toStr(r, "Category");
        b.year = Database.toInt(r, "PublishYear");
        b.total = Database.toInt(r, "TotalCopies");
        b.available = Database.toInt(r, "AvailableCopies");
        return b;
    }

    // Returns the new BookId.
    public int add(Book b) {
        List<HashMap<String, String>> rows = Database.query(
                "INSERT INTO Books (ISBN, Title, Author, CategoryId, PublishYear, TotalCopies, AvailableCopies) "
                + "OUTPUT INSERTED.BookId "
                + "VALUES (?, ?, ?, CAST(? AS INT), CAST(? AS INT), CAST(? AS INT), CAST(? AS INT))",
                b.isbn, b.title, b.author, String.valueOf(b.categoryId), String.valueOf(b.year),
                String.valueOf(b.total), String.valueOf(b.total));
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "BookId");
    }

    public void update(Book b) {
        // AvailableCopies is shifted by the same amount TotalCopies changes,
        // so copies that are currently on loan stay consistent.
        Database.execute(
                "UPDATE Books SET ISBN = ?, Title = ?, Author = ?, "
                + "  CategoryId = CAST(? AS INT), PublishYear = CAST(? AS INT), "
                + "  AvailableCopies = AvailableCopies + (CAST(? AS INT) - TotalCopies), "
                + "  TotalCopies = CAST(? AS INT) "
                + "WHERE BookId = CAST(? AS INT)",
                b.isbn, b.title, b.author, String.valueOf(b.categoryId), String.valueOf(b.year),
                String.valueOf(b.total), String.valueOf(b.total), String.valueOf(b.id));
    }

    public void remove(int bookId) {
        Database.execute("DELETE FROM Books WHERE BookId = CAST(? AS INT)", String.valueOf(bookId));
    }

    // Returns null if the book does not exist.
    public Book getById(int bookId) {
        List<HashMap<String, String>> rows = Database.query(
                SELECT_BOOK + "WHERE b.BookId = CAST(? AS INT)", String.valueOf(bookId));
        if (rows.isEmpty()) {
            return null;
        }
        return toBook(rows.get(0));
    }

    public List<Book> getAll() {
        List<Book> list = new ArrayList<Book>();
        for (HashMap<String, String> r : Database.query(SELECT_BOOK + "ORDER BY b.BookId")) {
            list.add(toBook(r));
        }
        return list;
    }

    // Search by title / author / ISBN / category.
    public List<Book> search(String keyword) {
        String like = "%" + keyword + "%";
        List<Book> list = new ArrayList<Book>();
        for (HashMap<String, String> r : Database.query(
                SELECT_BOOK
                + "WHERE b.Title LIKE ? OR b.Author LIKE ? OR b.ISBN LIKE ? OR c.Name LIKE ? "
                + "ORDER BY b.Title",
                like, like, like, like)) {
            list.add(toBook(r));
        }
        return list;
    }

    // exceptBookId is used when editing (use 0 when adding).
    public boolean isbnExists(String isbn, int exceptBookId) {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT COUNT(*) AS Cnt FROM Books WHERE ISBN = ? AND BookId <> CAST(? AS INT)",
                isbn, String.valueOf(exceptBookId));
        return !rows.isEmpty() && Database.toInt(rows.get(0), "Cnt") > 0;
    }

    // +1 / -1 on AvailableCopies. Returns false if it would break the limits.
    public boolean changeAvailable(int bookId, int delta) {
        int n = Database.execute(
                "UPDATE Books SET AvailableCopies = AvailableCopies + CAST(? AS INT) "
                + "WHERE BookId = CAST(? AS INT) "
                + "  AND AvailableCopies + CAST(? AS INT) BETWEEN 0 AND TotalCopies",
                String.valueOf(delta), String.valueOf(bookId), String.valueOf(delta));
        return n > 0;
    }

    public List<Category> getCategories() {
        List<Category> list = new ArrayList<Category>();
        for (HashMap<String, String> r : Database.query(
                "SELECT CategoryId, Name FROM Categories ORDER BY CategoryId")) {
            Category c = new Category();
            c.id = Database.toInt(r, "CategoryId");
            c.name = Database.toStr(r, "Name");
            list.add(c);
        }
        return list;
    }

    public int addCategory(String name) {
        List<HashMap<String, String>> rows = Database.query(
                "INSERT INTO Categories (Name) OUTPUT INSERTED.CategoryId VALUES (?)", name);
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "CategoryId");
    }

    public void renameCategory(int categoryId, String newName) {
        Database.execute(
                "UPDATE Categories SET Name = ? WHERE CategoryId = CAST(? AS INT)",
                newName, String.valueOf(categoryId));
    }

    public boolean categoryNameExists(String name, int exceptCategoryId) {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT COUNT(*) AS Cnt FROM Categories WHERE Name = ? AND CategoryId <> CAST(? AS INT)",
                name, String.valueOf(exceptCategoryId));
        return !rows.isEmpty() && Database.toInt(rows.get(0), "Cnt") > 0;
    }

    public boolean categoryExists(int categoryId) {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT COUNT(*) AS Cnt FROM Categories WHERE CategoryId = CAST(? AS INT)",
                String.valueOf(categoryId));
        return !rows.isEmpty() && Database.toInt(rows.get(0), "Cnt") > 0;
    }
}
