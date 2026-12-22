package repositories;

import java.util.List;

import models.Book;
import models.Category;

/**
 * Abstraction for book and category persistence (DIP).
 */
public interface IBookRepository {
    int add(Book book);
    void update(Book book);
    void remove(int bookId);
    Book getById(int bookId);
    List<Book> getAll();
    List<Book> search(String keyword);
    boolean isbnExists(String isbn, int exceptBookId);
    boolean changeAvailable(int bookId, int delta);
    List<Category> getCategories();
    int addCategory(String name);
    void renameCategory(int categoryId, String newName);
    boolean categoryNameExists(String name, int exceptCategoryId);
    boolean categoryExists(int categoryId);
}
