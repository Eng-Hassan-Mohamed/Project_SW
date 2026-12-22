import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import db.TransactionManager;
import models.Book;
import models.BookBorrowStat;
import models.Category;
import models.CategoryStat;
import models.LibrarianActivity;
import models.Loan;
import models.Member;
import models.MonthlyStat;
import models.Stats;
import models.SystemSettings;
import models.User;
import repositories.IBookRepository;
import repositories.ILoanRepository;
import repositories.IMemberRepository;
import repositories.ISettingsRepository;
import repositories.IUserRepository;

/**
 * In-memory fake repositories and transaction manager for isolated unit testing (no DB required).
 */
public final class InMemoryFakes {

    private InMemoryFakes() {}

    public static class FakeTransactionManager implements TransactionManager {
        public int begins = 0;
        public int commits = 0;
        public int rollbacks = 0;

        @Override public boolean isConnected() { return false; }
        @Override public void beginTransaction() { begins++; }
        @Override public void commit() { commits++; }
        @Override public void rollback() { rollbacks++; }
    }

    public static class FakeBookRepository implements IBookRepository {
        private int nextBookId = 1;
        private int nextCatId = 1;
        public final Map<Integer, Book> books = new HashMap<Integer, Book>();
        public final Map<Integer, Category> categories = new HashMap<Integer, Category>();
        public boolean failNextChangeAvailable = false;

        public FakeBookRepository() {
            addCategory("Software Engineering");
        }

        @Override
        public int add(Book book) {
            Book copy = new Book();
            copy.id = nextBookId++;
            copy.isbn = book.isbn;
            copy.title = book.title;
            copy.author = book.author;
            copy.categoryId = book.categoryId;
            copy.year = book.year;
            copy.total = book.total;
            copy.available = book.total;
            books.put(copy.id, copy);
            return copy.id;
        }

        @Override
        public void update(Book book) {
            Book existing = books.get(book.id);
            if (existing != null) {
                int diff = book.total - existing.total;
                existing.isbn = book.isbn;
                existing.title = book.title;
                existing.author = book.author;
                existing.categoryId = book.categoryId;
                existing.year = book.year;
                existing.total = book.total;
                existing.available += diff;
            }
        }

        @Override public void remove(int bookId) { books.remove(bookId); }
        @Override public Book getById(int bookId) { return books.get(bookId); }
        @Override public List<Book> getAll() { return new ArrayList<Book>(books.values()); }
        @Override public List<Book> search(String keyword) { return getAll(); }

        @Override
        public boolean isbnExists(String isbn, int exceptBookId) {
            for (Book b : books.values()) {
                if (b.id != exceptBookId && b.isbn.equals(isbn)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean changeAvailable(int bookId, int delta) {
            if (failNextChangeAvailable) {
                failNextChangeAvailable = false;
                return false;
            }
            Book b = books.get(bookId);
            if (b == null) {
                return false;
            }
            int updated = b.available + delta;
            if (updated < 0 || updated > b.total) {
                return false;
            }
            b.available = updated;
            return true;
        }

        @Override public List<Category> getCategories() { return new ArrayList<Category>(categories.values()); }

        @Override
        public int addCategory(String name) {
            Category c = new Category();
            c.id = nextCatId++;
            c.name = name;
            categories.put(c.id, c);
            return c.id;
        }

        @Override
        public void renameCategory(int categoryId, String newName) {
            Category c = categories.get(categoryId);
            if (c != null) {
                c.name = newName;
            }
        }

        @Override
        public boolean categoryNameExists(String name, int exceptCategoryId) {
            for (Category c : categories.values()) {
                if (c.id != exceptCategoryId && c.name.equalsIgnoreCase(name)) {
                    return true;
                }
            }
            return false;
        }

        @Override public boolean categoryExists(int categoryId) { return categories.containsKey(categoryId); }
    }

    public static class FakeMemberRepository implements IMemberRepository {
        private int nextId = 1;
        public final Map<Integer, Member> members = new HashMap<Integer, Member>();

        @Override
        public int add(Member member) {
            Member copy = new Member();
            copy.id = nextId++;
            copy.fullName = member.fullName;
            copy.email = member.email;
            copy.phone = member.phone;
            copy.active = true;
            members.put(copy.id, copy);
            return copy.id;
        }

        @Override
        public void update(Member member) {
            Member existing = members.get(member.id);
            if (existing != null) {
                existing.fullName = member.fullName;
                existing.email = member.email;
                existing.phone = member.phone;
            }
        }

        @Override
        public void setActive(int memberId, boolean active) {
            Member existing = members.get(memberId);
            if (existing != null) {
                existing.active = active;
            }
        }

        @Override public Member getById(int memberId) { return members.get(memberId); }
        @Override public List<Member> getAll() { return new ArrayList<Member>(members.values()); }
        @Override public List<Member> search(String keyword) { return getAll(); }
    }

    public static class FakeLoanRepository implements ILoanRepository {
        private int nextId = 1;
        public final Map<Integer, Loan> loans = new HashMap<Integer, Loan>();

        @Override
        public int issue(int bookId, int memberId, int loanDays, int issuedByUserId) {
            Loan loan = new Loan();
            loan.id = nextId++;
            loan.bookId = bookId;
            loan.memberId = memberId;
            loan.issuedBy = issuedByUserId;
            loan.returnDate = "";
            loan.daysLate = 0;
            loan.fine = 0;
            loans.put(loan.id, loan);
            return loan.id;
        }

        @Override
        public void markReturned(int loanId, double fine) {
            Loan loan = loans.get(loanId);
            if (loan != null) {
                loan.returnDate = "today";
                loan.fine = fine;
            }
        }

        @Override public Loan getById(int loanId) { return loans.get(loanId); }

        @Override
        public List<Loan> getActive() {
            List<Loan> result = new ArrayList<Loan>();
            for (Loan l : loans.values()) {
                if (l.returnDate.isEmpty()) {
                    result.add(l);
                }
            }
            return result;
        }

        @Override public List<Loan> getRecent(int limit) { return new ArrayList<Loan>(loans.values()); }
        @Override public List<Loan> getAllFiltered(String statusFilter, String keyword) { return getRecent(100); }
        @Override public List<Loan> getByIssuedBy(int userId, int limit) { return new ArrayList<Loan>(); }

        @Override
        public List<Loan> getOverdue() {
            List<Loan> result = new ArrayList<Loan>();
            for (Loan l : loans.values()) {
                if (l.returnDate.isEmpty() && l.daysLate > 0) {
                    result.add(l);
                }
            }
            return result;
        }

        @Override
        public List<Loan> getByMember(int memberId) {
            List<Loan> result = new ArrayList<Loan>();
            for (Loan l : loans.values()) {
                if (l.memberId == memberId) {
                    result.add(l);
                }
            }
            return result;
        }

        @Override
        public int countActiveByMember(int memberId) {
            int count = 0;
            for (Loan l : loans.values()) {
                if (l.memberId == memberId && l.returnDate.isEmpty()) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public int countOverdueByMember(int memberId) {
            int count = 0;
            for (Loan l : loans.values()) {
                if (l.memberId == memberId && l.returnDate.isEmpty() && l.daysLate > 0) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public int countAllByBook(int bookId) {
            int count = 0;
            for (Loan l : loans.values()) {
                if (l.bookId == bookId) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public boolean hasActiveLoanForBook(int memberId, int bookId) {
            for (Loan l : loans.values()) {
                if (l.memberId == memberId && l.bookId == bookId && l.returnDate.isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        @Override public Stats getStats() { return new Stats(); }
        @Override public List<MonthlyStat> getMonthlyActivity() { return new ArrayList<MonthlyStat>(); }
        @Override public List<BookBorrowStat> getMostBorrowedBooks(int limit) { return new ArrayList<BookBorrowStat>(); }
        @Override public List<CategoryStat> getCategoryStats() { return new ArrayList<CategoryStat>(); }
        @Override public List<LibrarianActivity> getLibrarianActivities() { return new ArrayList<LibrarianActivity>(); }
    }

    public static class FakeUserRepository implements IUserRepository {
        private int nextId = 1;
        public final Map<Integer, User> users = new HashMap<Integer, User>();
        public final Map<Integer, String> passwords = new HashMap<Integer, String>();

        @Override
        public User authenticate(String identifier, String password) {
            for (User u : users.values()) {
                if (u.active && (u.username.equalsIgnoreCase(identifier) || u.email.equalsIgnoreCase(identifier))) {
                    if (password.equals(passwords.get(u.id))) {
                        return u;
                    }
                }
            }
            return null;
        }

        @Override
        public int create(String username, String password, String fullName, String role) {
            return create(username, "", "", password, fullName, role, true);
        }

        @Override
        public int create(String username, String email, String phone, String password,
                          String fullName, String role, boolean active) {
            User u = new User();
            u.id = nextId++;
            u.username = username;
            u.email = email;
            u.phone = phone;
            u.fullName = fullName;
            u.role = role;
            u.active = active;
            users.put(u.id, u);
            passwords.put(u.id, password);
            return u.id;
        }

        @Override
        public void update(int userId, String username, String email, String phone,
                           String fullName, boolean active) {
            User u = users.get(userId);
            if (u != null) {
                u.username = username;
                u.email = email;
                u.phone = phone;
                u.fullName = fullName;
                u.active = active;
            }
        }

        @Override public void resetPassword(int userId, String newPassword) { passwords.put(userId, newPassword); }

        @Override public boolean usernameExists(String username) { return usernameExists(username, 0); }

        @Override
        public boolean usernameExists(String username, int exceptUserId) {
            for (User u : users.values()) {
                if (u.id != exceptUserId && u.username.equalsIgnoreCase(username)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean emailExists(String email, int exceptUserId) {
            for (User u : users.values()) {
                if (u.id != exceptUserId && u.email.equalsIgnoreCase(email)) {
                    return true;
                }
            }
            return false;
        }

        @Override public User getById(int userId) { return users.get(userId); }
        @Override public List<User> getAll() { return new ArrayList<User>(users.values()); }
        @Override public List<User> search(String roleFilter, String keyword, String statusFilter) { return getAll(); }

        @Override
        public void setActive(int userId, boolean active) {
            User u = users.get(userId);
            if (u != null) {
                u.active = active;
            }
        }

        @Override
        public int countAdmins() {
            int count = 0;
            for (User u : users.values()) {
                if (u.active && "Admin".equalsIgnoreCase(u.role)) {
                    count++;
                }
            }
            return count;
        }
    }

    public static class FakeSettingsRepository implements ISettingsRepository {
        public SystemSettings stored = new SystemSettings();

        @Override public SystemSettings get() { return stored; }
        @Override public void save(SystemSettings settings, int updatedByUserId) { stored = settings; }
    }
}
