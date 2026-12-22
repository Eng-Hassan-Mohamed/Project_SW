package services;

import java.util.ArrayList;
import java.util.List;

import config.Config;
import db.DatabaseTransactionManager;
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
import repositories.IBookRepository;
import repositories.ILoanRepository;
import repositories.IMemberRepository;
import repositories.ISettingsRepository;
import services.events.LibraryEvent;
import services.events.LibraryObserver;
import services.fines.FinePolicy;
import services.fines.StandardFinePolicy;

// ---------------------------------------------------------------------
// LibraryService.java - Business Logic & RBAC Enforcement Layer.
// Applies DIP (repository & transaction interfaces), Strategy (FinePolicy),
// Observer (LibraryObserver), and extracted validation constants/helpers.
// ---------------------------------------------------------------------
public class LibraryService {

    private final IBookRepository books;
    private final IMemberRepository members;
    private final ILoanRepository loans;
    private final AuthService auth;
    private final ISettingsRepository settingsRepo;
    private final TransactionManager transactions;
    private FinePolicy finePolicy;
    private final List<LibraryObserver> observers = new ArrayList<LibraryObserver>();

    public LibraryService(IBookRepository books, IMemberRepository members, ILoanRepository loans) {
        this(books, members, loans, null, null, new DatabaseTransactionManager(), new StandardFinePolicy());
    }

    public LibraryService(IBookRepository books, IMemberRepository members, ILoanRepository loans,
                          AuthService auth, ISettingsRepository settingsRepo) {
        this(books, members, loans, auth, settingsRepo, new DatabaseTransactionManager(), new StandardFinePolicy());
    }

    public LibraryService(IBookRepository books, IMemberRepository members, ILoanRepository loans,
                          AuthService auth, ISettingsRepository settingsRepo,
                          TransactionManager transactions, FinePolicy finePolicy) {
        this.books = books;
        this.members = members;
        this.loans = loans;
        this.auth = auth;
        this.settingsRepo = settingsRepo;
        this.transactions = transactions == null ? new DatabaseTransactionManager() : transactions;
        this.finePolicy = finePolicy == null ? new StandardFinePolicy() : finePolicy;
        loadSettingsIntoConfig();
    }

    // ====================== Strategy & Observer ======================

    public void setFinePolicy(FinePolicy finePolicy) {
        if (finePolicy == null) {
            throw new IllegalArgumentException("finePolicy cannot be null.");
        }
        this.finePolicy = finePolicy;
    }

    public FinePolicy getFinePolicy() {
        return finePolicy;
    }

    public void subscribe(LibraryObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unsubscribe(LibraryObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(LibraryEvent.Type type, String message, int entityId) {
        LibraryEvent event = new LibraryEvent(type, message, entityId);
        for (LibraryObserver observer : new ArrayList<LibraryObserver>(observers)) {
            observer.onEvent(event);
        }
    }

    // ======================== Internal Helpers ========================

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
        if (settingsRepo != null && transactions.isConnected()) {
            try {
                Config.applySettings(settingsRepo.get());
            } catch (Exception ex) {
                // Keep defaults if SystemSettings table isn't initialized yet
                System.err.println("Note: using default settings (" + ex.getMessage() + ")");
            }
        }
    }

    // ============================== Books ==============================

    private void normalizeBook(Book book) {
        book.isbn = ValidationUtils.trim(book.isbn);
        book.title = ValidationUtils.trim(book.title);
        book.author = ValidationUtils.trim(book.author);
    }

    private void validateBook(Book book, int exceptBookId) {
        if (book.isbn.isEmpty() || book.isbn.length() > ValidationConstants.MAX_ISBN_LENGTH) {
            throw new BusinessError("ISBN is required (max " + ValidationConstants.MAX_ISBN_LENGTH + " chars).");
        }
        if (book.title.isEmpty()) {
            throw new BusinessError("Title is required.");
        }
        if (book.author.isEmpty()) {
            throw new BusinessError("Author is required.");
        }
        if (book.year < ValidationConstants.MIN_PUBLISH_YEAR
                || book.year > ValidationConstants.MAX_PUBLISH_YEAR) {
            throw new BusinessError("Publish year must be between "
                    + ValidationConstants.MIN_PUBLISH_YEAR + " and "
                    + ValidationConstants.MAX_PUBLISH_YEAR + ".");
        }
        if (book.total < ValidationConstants.MIN_BOOK_COPIES) {
            throw new BusinessError("Total copies must be at least " + ValidationConstants.MIN_BOOK_COPIES + ".");
        }
        if (!books.categoryExists(book.categoryId)) {
            throw new BusinessError("Category does not exist.");
        }
        if (books.isbnExists(book.isbn, exceptBookId)) {
            throw new BusinessError("A book with this ISBN already exists.");
        }
    }

    public int addBook(Book book) {
        requireAuth();
        normalizeBook(book);
        validateBook(book, 0);
        int bookId = books.add(book);
        notifyObservers(LibraryEvent.Type.BOOK_ADDED, "New book added: " + book.title, bookId);
        return bookId;
    }

    public void updateBook(Book book) {
        requireAuth();
        normalizeBook(book);
        Book existing = books.getById(book.id);
        if (existing == null) {
            throw new BusinessError("Book not found.");
        }
        validateBook(book, book.id);
        int onLoan = existing.total - existing.available;
        if (book.total < onLoan) {
            throw new BusinessError("Total copies cannot be less than copies currently on loan (" + onLoan + ").");
        }
        books.update(book);
    }

    public void deleteBook(int bookId) {
        requireAdmin();
        if (books.getById(bookId) == null) {
            throw new BusinessError("Book not found.");
        }
        if (loans.countAllByBook(bookId) > 0) {
            throw new BusinessError("Cannot delete: this book has loan history.");
        }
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
        return books.search(ValidationUtils.trim(keyword));
    }

    public List<Category> categories() {
        requireAuth();
        return books.getCategories();
    }

    public int addCategory(String name) {
        requireAuth();
        String categoryName = ValidationUtils.trim(name);
        if (categoryName.isEmpty()) {
            throw new BusinessError("Category name is required.");
        }
        if (books.categoryNameExists(categoryName, 0)) {
            throw new BusinessError("Category '" + categoryName + "' already exists.");
        }
        return books.addCategory(categoryName);
    }

    public void renameCategory(int categoryId, String newName) {
        requireAdmin();
        String categoryName = ValidationUtils.trim(newName);
        if (categoryName.isEmpty()) {
            throw new BusinessError("Category name is required.");
        }
        if (!books.categoryExists(categoryId)) {
            throw new BusinessError("Category not found.");
        }
        if (books.categoryNameExists(categoryName, categoryId)) {
            throw new BusinessError("Category '" + categoryName + "' already exists.");
        }
        books.renameCategory(categoryId, categoryName);
    }

    // ============================= Members =============================

    private void normalizeMember(Member member) {
        member.fullName = ValidationUtils.trim(member.fullName);
        member.email = ValidationUtils.trim(member.email);
        member.phone = ValidationUtils.trim(member.phone);
    }

    private void validateMember(Member member) {
        if (member.fullName.isEmpty()) {
            throw new BusinessError("Member name is required.");
        }
        ValidationUtils.validateEmailFormat(member.email, false, "Email is not valid.");
        ValidationUtils.validatePhoneFormat(
                member.phone,
                "Phone must contain " + ValidationConstants.MIN_PHONE_LENGTH
                        + "-" + ValidationConstants.MAX_PHONE_LENGTH + " digits only.");
    }

    public int registerMember(Member member) {
        requireAuth();
        normalizeMember(member);
        validateMember(member);
        int memberId = members.add(member);
        notifyObservers(LibraryEvent.Type.MEMBER_REGISTERED, "Member registered: " + member.fullName, memberId);
        return memberId;
    }

    public void updateMember(Member member) {
        requireAuth();
        normalizeMember(member);
        if (members.getById(member.id) == null) {
            throw new BusinessError("Member not found.");
        }
        validateMember(member);
        members.update(member);
    }

    public void setMemberActive(int memberId, boolean active) {
        requireAuth();
        if (members.getById(memberId) == null) {
            throw new BusinessError("Member not found.");
        }
        if (!active && loans.countActiveByMember(memberId) > 0) {
            throw new BusinessError("Cannot deactivate a member who still has unreturned books.");
        }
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
        return members.search(ValidationUtils.trim(keyword));
    }

    // ============================== Loans ==============================

    private void validateLoanEligibility(int bookId, int memberId) {
        Member member = members.getById(memberId);
        if (member == null) {
            throw new BusinessError("Member not found.");
        }
        if (!member.active) {
            throw new BusinessError("Member account is inactive.");
        }

        Book book = books.getById(bookId);
        if (book == null) {
            throw new BusinessError("Book not found.");
        }
        if (book.available <= 0) {
            throw new BusinessError("No available copies of this book right now.");
        }

        int maxActive = Config.getMaxActiveLoans();
        if (loans.countActiveByMember(memberId) >= maxActive) {
            throw new BusinessError("Member reached the maximum of " + maxActive + " active loans.");
        }
        if (loans.countOverdueByMember(memberId) > 0) {
            throw new BusinessError("Member has overdue books and must return them first.");
        }
        if (loans.hasActiveLoanForBook(memberId, bookId)) {
            throw new BusinessError("Member already has a copy of this book.");
        }
    }

    public int issueBook(int bookId, int memberId, int staffUserId) {
        requireAuth();
        validateLoanEligibility(bookId, memberId);

        transactions.beginTransaction();
        int loanId;
        try {
            loanId = loans.issue(bookId, memberId, Config.getLoanDays(), staffUserId);
            if (!books.changeAvailable(bookId, -1)) {
                throw new BusinessError("The last copy was just taken. Try again.");
            }
            transactions.commit();
        } catch (RuntimeException ex) {
            transactions.rollback();
            throw ex;
        }

        notifyObservers(LibraryEvent.Type.BOOK_ISSUED,
                "Book #" + bookId + " issued to member #" + memberId, loanId);
        return loanId;
    }

    public double calculateFine(int daysLate) {
        return finePolicy.calculateFine(Math.max(0, daysLate), Config.getFinePerDay());
    }

    public Loan returnBook(int loanId) {
        requireAuth();
        Loan loan = loans.getById(loanId);
        if (loan == null) {
            throw new BusinessError("Loan not found.");
        }
        if (!loan.returnDate.isEmpty()) {
            throw new BusinessError("This loan was already returned.");
        }

        double fine = calculateFine(loan.daysLate);

        transactions.beginTransaction();
        try {
            loans.markReturned(loanId, fine);
            if (!books.changeAvailable(loan.bookId, +1)) {
                throw new BusinessError("Inventory error while returning the book.");
            }
            transactions.commit();
        } catch (RuntimeException ex) {
            transactions.rollback();
            throw ex;
        }

        loan.fine = fine;
        loan.returnDate = "today";
        notifyObservers(LibraryEvent.Type.BOOK_RETURNED,
                "Book #" + loan.bookId + " returned (fine: " + fine + ")", loanId);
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
            SystemSettings defaults = new SystemSettings();
            defaults.libraryName = Config.getLibraryName();
            defaults.defaultLoanDays = Config.getLoanDays();
            defaults.maxActiveLoans = Config.getMaxActiveLoans();
            defaults.finePerDay = Config.getFinePerDay();
            return defaults;
        }
        SystemSettings settings = settingsRepo.get();
        Config.applySettings(settings);
        return settings;
    }

    public void saveSystemSettings(SystemSettings settings) {
        requireAdmin();
        if (settings == null) {
            throw new BusinessError("Settings cannot be null.");
        }
        String libraryName = ValidationUtils.trim(settings.libraryName);
        String libraryEmail = ValidationUtils.trim(settings.libraryEmail);
        String libraryPhone = ValidationUtils.trim(settings.libraryPhone);
        String libraryAddress = ValidationUtils.trim(settings.libraryAddress);

        if (libraryName.isEmpty()) {
            throw new BusinessError("Library name is required.");
        }
        ValidationUtils.validateEmailFormat(libraryEmail, true, "Library email is not valid.");
        if (settings.defaultLoanDays < ValidationConstants.MIN_LOAN_DAYS
                || settings.defaultLoanDays > ValidationConstants.MAX_LOAN_DAYS) {
            throw new BusinessError("Default borrowing duration must be between "
                    + ValidationConstants.MIN_LOAN_DAYS + " and "
                    + ValidationConstants.MAX_LOAN_DAYS + " days.");
        }
        if (settings.maxActiveLoans < ValidationConstants.MIN_ACTIVE_LOANS_LIMIT
                || settings.maxActiveLoans > ValidationConstants.MAX_ACTIVE_LOANS_LIMIT) {
            throw new BusinessError("Maximum active loans must be between "
                    + ValidationConstants.MIN_ACTIVE_LOANS_LIMIT + " and "
                    + ValidationConstants.MAX_ACTIVE_LOANS_LIMIT + ".");
        }
        if (settings.finePerDay < ValidationConstants.MIN_FINE_PER_DAY
                || settings.finePerDay > ValidationConstants.MAX_FINE_PER_DAY) {
            throw new BusinessError("Fine per day must be 0 or greater.");
        }

        settings.libraryName = libraryName;
        settings.libraryEmail = libraryEmail;
        settings.libraryPhone = libraryPhone;
        settings.libraryAddress = libraryAddress;

        if (settingsRepo != null && auth != null && auth.current() != null) {
            settingsRepo.save(settings, auth.current().id);
        }
        Config.applySettings(settings);
    }
}
