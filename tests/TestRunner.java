import java.util.ArrayList;
import java.util.List;

import config.Config;
import models.Book;
import models.Loan;
import models.Member;
import models.SystemSettings;
import services.AuthService;
import services.BusinessError;
import services.LibraryService;
import services.PasswordHasher;
import services.StaffAccountRequest;
import services.events.LibraryEvent;
import services.fines.DiscountedFinePolicy;
import services.fines.FinePolicy;
import services.fines.GracePeriodFinePolicy;
import services.fines.StandardFinePolicy;

/**
 * Automated unit tests using Arrange-Act-Assert across normal, boundary, and invalid cases.
 * Tests the service layer independently without requiring a live SQL Server database.
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    private static void assertEquals(String label, Object expected, Object actual) {
        boolean equal = expected == null ? actual == null : expected.equals(actual);
        if (!equal) {
            throw new AssertionError(label + " -> expected: " + expected + ", actual: " + actual);
        }
    }

    private static void assertTrue(String label, boolean condition) {
        if (!condition) {
            throw new AssertionError(label + " -> expected true, got false");
        }
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String label) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                return;
            }
            throw new AssertionError(label + " -> expected " + expectedType.getSimpleName()
                    + ", got " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        throw new AssertionError(label + " -> expected " + expectedType.getSimpleName() + " to be thrown");
    }

    private static void runTest(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (Throwable ex) {
            failed++;
            System.out.println("  [FAIL] " + name + " :: " + ex.getMessage());
        }
    }

    private static Book sampleBook(String isbn, String title, int total) {
        Book book = new Book();
        book.isbn = isbn;
        book.title = title;
        book.author = "Robert Martin";
        book.categoryId = 1;
        book.year = 2008;
        book.total = total;
        return book;
    }

    private static Member sampleMember(String name, String email, String phone) {
        Member member = new Member();
        member.fullName = name;
        member.email = email;
        member.phone = phone;
        return member;
    }

    private static AuthService createAuthWithAdmin(InMemoryFakes.FakeUserRepository userRepo) {
        userRepo.create("admin", "admin@lib.test", "01012345678", "secret123", "Main Admin", "Admin", true);
        AuthService auth = new AuthService(userRepo);
        auth.login("admin", "secret123");
        return auth;
    }

    public static void main(String[] args) {
        System.out.println("Running Library Management System Unit Tests...");

        // --- FinePolicy (Strategy Pattern) Tests ---
        runTest("StandardFinePolicy_zeroAndPositiveDays", () -> {
            FinePolicy policy = new StandardFinePolicy();
            assertEquals("0 days late", 0.0, policy.calculateFine(0, 5.0));
            assertEquals("3 days late", 15.0, policy.calculateFine(3, 5.0));
        });

        runTest("StandardFinePolicy_negativeDaysRejected", () -> {
            FinePolicy policy = new StandardFinePolicy();
            assertThrows(IllegalArgumentException.class,
                    () -> policy.calculateFine(-1, 5.0), "negative days");
        });

        runTest("GracePeriodFinePolicy_boundaryAndLate", () -> {
            FinePolicy policy = new GracePeriodFinePolicy(2);
            assertEquals("day 2 free", 0.0, policy.calculateFine(2, 5.0));
            assertEquals("day 3 charged 1 day", 5.0, policy.calculateFine(3, 5.0));
            assertEquals("day 5 charged 3 days", 15.0, policy.calculateFine(5, 5.0));
        });

        runTest("DiscountedFinePolicy_halfRate", () -> {
            FinePolicy policy = new DiscountedFinePolicy(0.5);
            assertEquals("4 days * 10 * 0.5", 20.0, policy.calculateFine(4, 10.0));
        });

        // --- LibraryService Tests (Normal / Boundary / Invalid + Observer + Strategy + DIP) ---
        runTest("IssueBook_availableBook_decrementsAvailabilityAndNotifiesObserver", () -> {
            // Arrange
            InMemoryFakes.FakeBookRepository bookRepo = new InMemoryFakes.FakeBookRepository();
            InMemoryFakes.FakeMemberRepository memberRepo = new InMemoryFakes.FakeMemberRepository();
            InMemoryFakes.FakeLoanRepository loanRepo = new InMemoryFakes.FakeLoanRepository();
            InMemoryFakes.FakeTransactionManager tx = new InMemoryFakes.FakeTransactionManager();
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            LibraryService service = new LibraryService(
                    bookRepo, memberRepo, loanRepo, auth, new InMemoryFakes.FakeSettingsRepository(),
                    tx, new StandardFinePolicy());

            List<LibraryEvent> events = new ArrayList<LibraryEvent>();
            service.subscribe(events::add);

            int bookId = service.addBook(sampleBook("978-0132350884", "Clean Code", 2));
            int memberId = service.registerMember(sampleMember("Ahmed Ali", "ahmed@uni.edu", "01012345678"));

            // Act
            int loanId = service.issueBook(bookId, memberId, auth.current().id);

            // Assert
            assertTrue("loanId positive", loanId > 0);
            assertEquals("available decremented", 1, bookRepo.getById(bookId).available);
            assertEquals("transaction committed", 1, tx.commits);
            assertEquals("3 events published", 3, events.size());
            assertEquals("last event is BOOK_ISSUED", LibraryEvent.Type.BOOK_ISSUED, events.get(2).type);
        });

        runTest("IssueBook_unavailableBook_throwsBusinessError", () -> {
            // Arrange
            InMemoryFakes.FakeBookRepository bookRepo = new InMemoryFakes.FakeBookRepository();
            InMemoryFakes.FakeMemberRepository memberRepo = new InMemoryFakes.FakeMemberRepository();
            InMemoryFakes.FakeLoanRepository loanRepo = new InMemoryFakes.FakeLoanRepository();
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            LibraryService service = new LibraryService(
                    bookRepo, memberRepo, loanRepo, auth, null,
                    new InMemoryFakes.FakeTransactionManager(), new StandardFinePolicy());

            int bookId = service.addBook(sampleBook("111", "Refactoring", 1));
            int m1 = service.registerMember(sampleMember("Member One", "m1@uni.edu", "01011111111"));
            int m2 = service.registerMember(sampleMember("Member Two", "m2@uni.edu", "01022222222"));
            service.issueBook(bookId, m1, auth.current().id);

            // Act & Assert
            assertThrows(BusinessError.class,
                    () -> service.issueBook(bookId, m2, auth.current().id),
                    "issuing unavailable book");
        });

        runTest("IssueBook_transactionFailure_rollsBack", () -> {
            // Arrange
            InMemoryFakes.FakeBookRepository bookRepo = new InMemoryFakes.FakeBookRepository();
            InMemoryFakes.FakeMemberRepository memberRepo = new InMemoryFakes.FakeMemberRepository();
            InMemoryFakes.FakeLoanRepository loanRepo = new InMemoryFakes.FakeLoanRepository();
            InMemoryFakes.FakeTransactionManager tx = new InMemoryFakes.FakeTransactionManager();
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            LibraryService service = new LibraryService(
                    bookRepo, memberRepo, loanRepo, auth, null, tx, new StandardFinePolicy());

            int bookId = service.addBook(sampleBook("222", "Design Patterns", 1));
            int memberId = service.registerMember(sampleMember("Sara", "sara@uni.edu", "01033333333"));
            bookRepo.failNextChangeAvailable = true;

            // Act & Assert
            assertThrows(BusinessError.class,
                    () -> service.issueBook(bookId, memberId, auth.current().id),
                    "inventory failure triggers rollback");
            assertEquals("rollback called once", 1, tx.rollbacks);
            assertEquals("commit not called", 0, tx.commits);
        });

        runTest("ReturnBook_usesInjectedFinePolicyStrategy", () -> {
            // Arrange
            Config.FINE_PER_DAY = 10.0;
            InMemoryFakes.FakeBookRepository bookRepo = new InMemoryFakes.FakeBookRepository();
            InMemoryFakes.FakeMemberRepository memberRepo = new InMemoryFakes.FakeMemberRepository();
            InMemoryFakes.FakeLoanRepository loanRepo = new InMemoryFakes.FakeLoanRepository();
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            LibraryService service = new LibraryService(
                    bookRepo, memberRepo, loanRepo, auth, null,
                    new InMemoryFakes.FakeTransactionManager(), new GracePeriodFinePolicy(2));

            int bookId = service.addBook(sampleBook("333", "DDD", 1));
            int memberId = service.registerMember(sampleMember("Omar", "omar@uni.edu", "01044444444"));
            int loanId = service.issueBook(bookId, memberId, auth.current().id);
            Loan loan = loanRepo.getById(loanId);
            loan.daysLate = 5;

            // Act
            Loan returned = service.returnBook(loanId);

            // Assert (5 - 2 grace days) * 10 = 30
            assertEquals("grace period fine", 30.0, returned.fine);
            assertEquals("book restored", 1, bookRepo.getById(bookId).available);
        });

        runTest("SaveSystemSettings_invalidLoanDaysRejected", () -> {
            // Arrange
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            LibraryService service = new LibraryService(
                    new InMemoryFakes.FakeBookRepository(),
                    new InMemoryFakes.FakeMemberRepository(),
                    new InMemoryFakes.FakeLoanRepository(),
                    auth, new InMemoryFakes.FakeSettingsRepository(),
                    new InMemoryFakes.FakeTransactionManager(), new StandardFinePolicy());
            SystemSettings bad = new SystemSettings();
            bad.libraryName = "Test Lib";
            bad.defaultLoanDays = 0;
            bad.maxActiveLoans = 3;
            bad.finePerDay = 5.0;

            // Act & Assert
            assertThrows(BusinessError.class, () -> service.saveSystemSettings(bad), "loan days 0 invalid");
        });

        // --- AuthService Tests ---
        runTest("AuthService_createStaffAccountWithParameterObject", () -> {
            // Arrange
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            StaffAccountRequest req = new StaffAccountRequest(
                    "lib_user", "lib@uni.edu", "01055555555", "pass123", "Librarian One", "Librarian", true);

            // Act
            int id = auth.createStaffAccount(req);

            // Assert
            assertTrue("created id > 0", id > 0);
            assertEquals("username saved", "lib_user", userRepo.getById(id).username);
        });

        runTest("AuthService_preventSelfAndLastAdminDeactivation", () -> {
            // Arrange
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            AuthService auth = createAuthWithAdmin(userRepo);
            int adminId = auth.current().id;

            // Act & Assert
            assertThrows(BusinessError.class,
                    () -> auth.setUserActive(adminId, false),
                    "admin cannot deactivate self");
        });

        runTest("AuthService_librarianCannotCallAdminAction", () -> {
            // Arrange
            InMemoryFakes.FakeUserRepository userRepo = new InMemoryFakes.FakeUserRepository();
            userRepo.create("lib1", "lib1@uni.edu", "01066666666", "pass123", "Lib", "Librarian", true);
            AuthService auth = new AuthService(userRepo);
            auth.login("lib1", "pass123");

            // Act & Assert
            assertThrows(BusinessError.class, auth::listUsers, "librarian denied admin action");
        });

        // --- PasswordHasher Tests ---
        runTest("PasswordHasher_hashAndVerify", () -> {
            PasswordHasher.HashedPassword hashed = PasswordHasher.hash("StrongPass!1");
            assertTrue("correct password verifies",
                    PasswordHasher.verify("StrongPass!1", hashed.hash, hashed.salt));
            assertTrue("wrong password rejected",
                    !PasswordHasher.verify("WrongPass", hashed.hash, hashed.salt));
        });

        System.out.println("--------------------------------------------------");
        System.out.println("Test Results: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
