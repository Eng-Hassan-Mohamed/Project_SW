package services;

import java.util.List;

import config.Config;
import db.Database;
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
import repositories.BookRepository;
import repositories.LoanRepository;
import repositories.MemberRepository;
import repositories.SettingsRepository;

// ---------------------------------------------------------------------
// LibraryService.java - Business Logic & RBAC Enforcement Layer.
// ---------------------------------------------------------------------
public class LibraryService {

    private final BookRepository books;
    private final MemberRepository members;
    private final LoanRepository loans;
    private final AuthService auth;
    private final SettingsRepository settingsRepo;

    public LibraryService(BookRepository books, MemberRepository members, LoanRepository loans) {
        this(books, members, loans, null, null);
    }

    public LibraryService(BookRepository books, MemberRepository members, LoanRepository loans,
                          AuthService auth, SettingsRepository settingsRepo) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.auth = auth;
        this.settingsRepo = settingsRepo;
        loadSettingsIntoConfig();
    }

    private void requireAuth() {
        if (auth != null) {
            auth.requireAuthenticated();
        }
    }

    private void requireAdmin() {
        if (auth != null) {
            auth.requireAdmin();
        }
    }

    private void loadSettingsIntoConfig() {
        if (settingsRepo != null && Database.isConnected()) {
            try {
                Config.applySettings(settingsRepo.get());
            } catch (Exception ignored) {
                // Keep defaults if SystemSettings table isn't initialized yet
            }
        }
    }

    private boolean allDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    // ============================== Books ==============================

    private void validateBook(Book b, int exceptBookId) {
        if (b.isbn.isEmpty() || b.isbn.length() > 20) throw new BusinessError("ISBN is required (max 20 chars).");
        if (b.title.isEmpty()) throw new BusinessError("Title is required.");
        if (b.author.isEmpty()) throw new BusinessError("Author is required.");
        if (b.year < 1000 || b.year > 2100) throw new BusinessError("Publish year must be between 1000 and 2100.");
        if (b.total < 1) throw new BusinessError("Total copies must be at least 1.");
        if (!books.categoryExists(b.categoryId)) throw new BusinessError("Category does not exist.");
        if (books.isbnExists(b.isbn, exceptBookId)) throw new BusinessError("A book with this ISBN already exists.");
    }

    public int addBook(Book b) {
        requireAuth();
        b.isbn = trim(b.isbn);
        b.title = trim(b.title);
        b.author = trim(b.author);
        validateBook(b, 0);
        return books.add(b);
    }

    public void updateBook(Book b) {
        requireAuth();
        b.isbn = trim(b.isbn);
        b.title = trim(b.title);
        b.author = trim(b.author);
        Book old = books.getById(b.id);
        if (old == null) throw new BusinessError("Book not found.");
        validateBook(b, b.id);
        int onLoan = old.total - old.available;
        if (b.total < onLoan)
            throw new BusinessError("Total copies cannot be less than copies currently on loan (" + onLoan + ").");
        books.update(b);
    }

    public void deleteBook(int bookId) {
        requireAdmin();
        if (books.getById(bookId) == null) throw new BusinessError("Book not found.");
        if (loans.countAllByBook(bookId) > 0)
            throw new BusinessError("Cannot delete: this book has loan history.");
        books.remove(bookId);
    }

    public Book getBook(int bookId) {
        requireAuth();
        return books.getById(bookId);
    }

    public List<Book> listBooks() {
        requireAuth();
        return books.getAll();
    }

    public List<Book> searchBooks(String keyword) {
        requireAuth();
        return books.search(trim(keyword));
    }

    public List<Category> categories() {
        requireAuth();
        return books.getCategories();
    }

    public int addCategory(String name) {
        requireAuth();
        String n = trim(name);
        if (n.isEmpty()) throw new BusinessError("Category name is required.");
        if (books.categoryNameExists(n, 0)) throw new BusinessError("Category '" + n + "' already exists.");
        return books.addCategory(n);
    }

    public void renameCategory(int categoryId, String newName) {
        requireAdmin();
        String n = trim(newName);
        if (n.isEmpty()) throw new BusinessError("Category name is required.");
        if (!books.categoryExists(categoryId)) throw new BusinessError("Category not found.");
        if (books.categoryNameExists(n, categoryId)) throw new BusinessError("Category '" + n + "' already exists.");
        books.renameCategory(categoryId, n);
    }

    // ============================= Members =============================

    private void validateMember(Member m) {
        if (m.fullName.isEmpty()) throw new BusinessError("Member name is required.");
        if (!m.email.isEmpty() && m.email.indexOf('@') == -1)
            throw new BusinessError("Email is not valid.");
        if (!m.phone.isEmpty() && (!allDigits(m.phone) || m.phone.length() < 7 || m.phone.length() > 15))
            throw new BusinessError("Phone must contain 7-15 digits only.");
    }

    public int registerMember(Member m) {
        requireAuth();
        m.fullName = trim(m.fullName);
        m.email = trim(m.email);
        m.phone = trim(m.phone);
        validateMember(m);
        return members.add(m);
    }

    public void updateMember(Member m) {
        requireAuth();
        m.fullName = trim(m.fullName);
        m.email = trim(m.email);
        m.phone = trim(m.phone);
        if (members.getById(m.id) == null) throw new BusinessError("Member not found.");
        validateMember(m);
        members.update(m);
    }

    public void setMemberActive(int memberId, boolean active) {
        requireAuth();
        if (members.getById(memberId) == null) throw new BusinessError("Member not found.");
        if (!active && loans.countActiveByMember(memberId) > 0)
            throw new BusinessError("Cannot deactivate a member who still has unreturned books.");
        members.setActive(memberId, active);
    }

    public Member getMember(int memberId) {
        requireAuth();
        return members.getById(memberId);
    }

    public List<Member> listMembers() {
        requireAuth();
        return members.getAll();
    }

    public List<Member> searchMembers(String keyword) {
        requireAuth();
        return members.search(trim(keyword));
    }

    // ============================== Loans ==============================

    public int issueBook(int bookId, int memberId, int staffUserId) {
        requireAuth();
        Member member = members.getById(memberId);
        if (member == null) throw new BusinessError("Member not found.");
        if (!member.active) throw new BusinessError("Member account is inactive.");

        Book book = books.getById(bookId);
        if (book == null) throw new BusinessError("Book not found.");
        if (book.available <= 0) throw new BusinessError("No available copies of this book right now.");

        int maxActive = Config.getMaxActiveLoans();
        if (loans.countActiveByMember(memberId) >= maxActive)
            throw new BusinessError("Member reached the maximum of " + maxActive + " active loans.");
        if (loans.countOverdueByMember(memberId) > 0)
            throw new BusinessError("Member has overdue books and must return them first.");
        if (loans.hasActiveLoanForBook(memberId, bookId))
            throw new BusinessError("Member already has a copy of this book.");

        Database.beginTransaction();
        try {
            int loanId = loans.issue(bookId, memberId, Config.getLoanDays(), staffUserId);
            if (!books.changeAvailable(bookId, -1))
                throw new BusinessError("The last copy was just taken. Try again.");
            Database.commit();
            return loanId;
        } catch (RuntimeException e) {
            Database.rollback();
            throw e;
        }
    }

    public Loan returnBook(int loanId) {
        requireAuth();
        Loan loan = loans.getById(loanId);
        if (loan == null) throw new BusinessError("Loan not found.");
        if (!loan.returnDate.isEmpty()) throw new BusinessError("This loan was already returned.");

        double fine = loan.daysLate * Config.getFinePerDay();

        Database.beginTransaction();
        try {
            loans.markReturned(loanId, fine);
            if (!books.changeAvailable(loan.bookId, +1))
                throw new BusinessError("Inventory error while returning the book.");
            Database.commit();
        } catch (RuntimeException e) {
            Database.rollback();
            throw e;
        }

        loan.fine = fine;
        loan.returnDate = "today";
        return loan;
    }

    public List<Loan> activeLoans() {
        requireAuth();
        return loans.getActive();
    }

    public List<Loan> recentLoans(int limit) {
        requireAuth();
        return loans.getRecent(limit);
    }

    public List<Loan> overdueLoans() {
        requireAuth();
        return loans.getOverdue();
    }

    public List<Loan> memberHistory(int memberId) {
        requireAuth();
        return loans.getByMember(memberId);
    }

    public Stats statistics() {
        requireAuth();
        return loans.getStats();
    }

    // ====================== Admin Analytics & Settings ======================

    public List<Loan> allLoans(String statusFilter, String keyword) {
        requireAdmin();
        return loans.getAllFiltered(statusFilter, keyword);
    }

    public List<Loan> loansIssuedBy(int userId, int limit) {
        requireAdmin();
        return loans.getByIssuedBy(userId, limit);
    }

    public List<MonthlyStat> monthlyBorrowingActivity() {
        requireAdmin();
        return loans.getMonthlyActivity();
    }

    public List<BookBorrowStat> mostBorrowedBooks(int limit) {
        requireAdmin();
        return loans.getMostBorrowedBooks(limit);
    }

    public List<CategoryStat> categoryStats() {
        requireAdmin();
        return loans.getCategoryStats();
    }

    public List<LibrarianActivity> librarianActivities() {
        requireAdmin();
        return loans.getLibrarianActivities();
    }

    public SystemSettings getSystemSettings() {
        requireAuth();
        if (settingsRepo == null) {
            SystemSettings s = new SystemSettings();
            s.libraryName = Config.getLibraryName();
            s.defaultLoanDays = Config.getLoanDays();
            s.maxActiveLoans = Config.getMaxActiveLoans();
            s.finePerDay = Config.getFinePerDay();
            return s;
        }
        SystemSettings s = settingsRepo.get();
        Config.applySettings(s);
        return s;
    }

    public void saveSystemSettings(SystemSettings s) {
        requireAdmin();
        if (s == null) throw new BusinessError("Settings cannot be null.");
        String name = trim(s.libraryName);
        String email = trim(s.libraryEmail);
        String phone = trim(s.libraryPhone);
        String addr = trim(s.libraryAddress);

        if (name.isEmpty()) throw new BusinessError("Library name is required.");
        if (!email.isEmpty() && (!email.contains("@") || !email.contains(".")))
            throw new BusinessError("Library email is not valid.");
        if (s.defaultLoanDays < 1 || s.defaultLoanDays > 365)
            throw new BusinessError("Default borrowing duration must be between 1 and 365 days.");
        if (s.maxActiveLoans < 1 || s.maxActiveLoans > 50)
            throw new BusinessError("Maximum active loans must be between 1 and 50.");
        if (s.finePerDay < 0 || s.finePerDay > 10000)
            throw new BusinessError("Fine per day must be 0 or greater.");

        s.libraryName = name;
        s.libraryEmail = email;
        s.libraryPhone = phone;
        s.libraryAddress = addr;

        if (settingsRepo != null && auth != null && auth.current() != null) {
            settingsRepo.save(s, auth.current().id);
        }
        Config.applySettings(s);
    }
}
