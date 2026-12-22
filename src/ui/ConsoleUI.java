package ui;

import java.util.List;

import config.Config;
import models.Book;
import models.Category;
import models.Loan;
import models.Member;
import models.Stats;
import models.User;
import services.AuthService;
import services.LibraryService;

// ---------------------------------------------------------------------
// ConsoleUI.java - Presentation Layer (menus + printing only, no rules).
// ---------------------------------------------------------------------
public class ConsoleUI {

    private AuthService auth;
    private LibraryService lib;

    public ConsoleUI(AuthService auth, LibraryService lib) {
        this.auth = auth;
        this.lib = lib;
    }

    // ============================ helpers ============================

    private static void header(String title) {
        Utils.clearScreen();
        System.out.println("==============================================================");
        System.out.println("  " + title);
        System.out.println("==============================================================");
    }

    private static String line(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append('-');
        }
        return sb.toString();
    }

    private static void printBooks(List<Book> list) {
        if (list.isEmpty()) {
            System.out.println("  (no books found)");
            return;
        }
        System.out.println(String.format("%-5s%-15s%-30s%-20s%-17s%-6s%s",
                "ID", "ISBN", "Title", "Author", "Category", "Year", "Avail/Total"));
        System.out.println(line(100));
        for (Book b : list) {
            System.out.println(String.format("%-5d%-15s%-30s%-20s%-17s%-6d%s",
                    b.id, Utils.fit(b.isbn, 14), Utils.fit(b.title, 29), Utils.fit(b.author, 19),
                    Utils.fit(b.category, 16), b.year, b.available + "/" + b.total));
        }
    }

    private static void printMembers(List<Member> list) {
        if (list.isEmpty()) {
            System.out.println("  (no members found)");
            return;
        }
        System.out.println(String.format("%-5s%-24s%-28s%-14s%-12s%s",
                "ID", "Name", "Email", "Phone", "Joined", "Active"));
        System.out.println(line(92));
        for (Member m : list) {
            System.out.println(String.format("%-5d%-24s%-28s%-14s%-12s%s",
                    m.id, Utils.fit(m.fullName, 23), Utils.fit(m.email, 27), m.phone,
                    m.joinDate, m.active ? "Yes" : "No"));
        }
    }

    private static void printLoans(List<Loan> list) {
        if (list.isEmpty()) {
            System.out.println("  (no loans found)");
            return;
        }
        System.out.println(String.format("%-6s%-26s%-20s%-12s%-12s%-12s%-6s%s",
                "Loan", "Book", "Member", "Issued", "Due", "Returned", "Late", "Fine"));
        System.out.println(line(106));
        for (Loan l : list) {
            System.out.println(String.format("%-6d%-26s%-20s%-12s%-12s%-12s%-6d%s",
                    l.id, Utils.fit(l.bookTitle, 25), Utils.fit(l.memberName, 19), l.issueDate,
                    l.dueDate, l.returnDate.isEmpty() ? "-" : l.returnDate, l.daysLate,
                    Utils.money(l.fine)));
        }
    }

    // ============================ flow ============================

    public void run() {
        for (int attempt = 0; attempt < 3; attempt++) {
            if (loginScreen()) {
                mainMenu();
                return;
            }
            System.out.println("  Wrong username or password.");
            Utils.pause();
        }
        System.out.println("Too many failed attempts. Goodbye.");
    }

    private boolean loginScreen() {
        header("READORA - Damanhur University Library - Login");
        String user = Utils.readLine("  Username: ");
        String pass = Utils.readPassword("  Password: ");
        return auth.login(user, pass);
    }

    private void mainMenu() {
        while (true) {
            header("MAIN MENU   (logged in: " + auth.current().fullName + " - " + auth.current().role + ")");
            System.out.println("  1. Books\n  2. Members\n  3. Loans (issue / return)\n  4. Reports");
            if (auth.isAdmin()) {
                System.out.println("  5. Staff users (Admin)");
            }
            System.out.println("  0. Logout / Exit\n");
            int c = Utils.readInt("  Choose: ", 0, auth.isAdmin() ? 5 : 4);
            switch (c) {
                case 1: booksMenu(); break;
                case 2: membersMenu(); break;
                case 3: loansMenu(); break;
                case 4: reportsMenu(); break;
                case 5: usersMenu(); break;
                case 0:
                    auth.logout();
                    return;
            }
        }
    }

    // Each menu runs the chosen action inside try/catch, so a business or
    // database error is shown to the user instead of crashing the program.

    private void booksMenu() {
        while (true) {
            header("BOOKS");
            System.out.println("  1. List all books\n  2. Search books\n  3. Add book\n  4. Edit book\n"
                    + "  5. Delete book (Admin)\n  6. Add category\n  0. Back\n");
            int choice = Utils.readInt("  Choose: ", 0, 6);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1: listBooks(); break;
                    case 2: searchBooks(); break;
                    case 3: addBook(); break;
                    case 4: editBook(); break;
                    case 5: deleteBook(); break;
                    case 6: addCategory(); break;
                }
            } catch (Exception e) {
                System.out.println("\n  ERROR: " + e.getMessage());
            }
            Utils.pause();
        }
    }

    private void membersMenu() {
        while (true) {
            header("MEMBERS");
            System.out.println("  1. List all members\n  2. Search members\n  3. Register member\n"
                    + "  4. Edit member\n  5. Activate / deactivate member\n  0. Back\n");
            int choice = Utils.readInt("  Choose: ", 0, 5);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1: listMembers(); break;
                    case 2: searchMembers(); break;
                    case 3: addMember(); break;
                    case 4: editMember(); break;
                    case 5: toggleMember(); break;
                }
            } catch (Exception e) {
                System.out.println("\n  ERROR: " + e.getMessage());
            }
            Utils.pause();
        }
    }

    private void loansMenu() {
        while (true) {
            header("LOANS");
            System.out.println("  1. Issue a book\n  2. Return a book\n  3. Active loans\n"
                    + "  4. Member loan history\n  0. Back\n");
            int choice = Utils.readInt("  Choose: ", 0, 4);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1: issueBook(); break;
                    case 2: returnBook(); break;
                    case 3: showActiveLoans(); break;
                    case 4: showMemberHistory(); break;
                }
            } catch (Exception e) {
                System.out.println("\n  ERROR: " + e.getMessage());
            }
            Utils.pause();
        }
    }

    private void reportsMenu() {
        while (true) {
            header("REPORTS");
            System.out.println("  1. Overdue loans\n  2. Library statistics\n  0. Back\n");
            int choice = Utils.readInt("  Choose: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1: showOverdue(); break;
                    case 2: showStatistics(); break;
                }
            } catch (Exception e) {
                System.out.println("\n  ERROR: " + e.getMessage());
            }
            Utils.pause();
        }
    }

    private void usersMenu() {
        while (true) {
            header("STAFF USERS (Admin)");
            System.out.println("  1. List users\n  2. Add user\n  0. Back\n");
            int choice = Utils.readInt("  Choose: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1: listUsers(); break;
                    case 2: addUser(); break;
                }
            } catch (Exception e) {
                System.out.println("\n  ERROR: " + e.getMessage());
            }
            Utils.pause();
        }
    }

    // ============================ books ============================

    private void listBooks() {
        header("ALL BOOKS");
        printBooks(lib.listBooks());
    }

    private void searchBooks() {
        String k = Utils.readNonEmpty("  Keyword (title/author/ISBN/category): ");
        printBooks(lib.searchBooks(k));
    }

    private void addBook() {
        header("ADD BOOK");
        Book b = new Book();
        b.isbn = Utils.readNonEmpty("  ISBN: ");
        b.title = Utils.readNonEmpty("  Title: ");
        b.author = Utils.readNonEmpty("  Author: ");
        System.out.println("\n  Categories:");
        for (Category c : lib.categories()) {
            System.out.println("    " + c.id + ". " + c.name);
        }
        b.categoryId = Utils.readInt("  Category ID: ", 1, 1000000);
        b.year = Utils.readInt("  Publish year: ", 1000, 2100);
        b.total = Utils.readInt("  Number of copies: ", 1, 100000);
        int id = lib.addBook(b);
        System.out.println("\n  Book added with ID " + id + ".");
    }

    private void editBook() {
        int id = Utils.readInt("  Book ID to edit: ", 1, 1000000);
        Book b = lib.getBook(id);
        if (b == null) {
            System.out.println("  Book not found.");
            return;
        }
        System.out.println("  (press Enter to keep the current value)");
        String s;
        s = Utils.readLine("  ISBN [" + b.isbn + "]: ");
        if (!s.isEmpty()) b.isbn = s;
        s = Utils.readLine("  Title [" + b.title + "]: ");
        if (!s.isEmpty()) b.title = s;
        s = Utils.readLine("  Author [" + b.author + "]: ");
        if (!s.isEmpty()) b.author = s;
        s = Utils.readLine("  Category ID [" + b.categoryId + "]: ");
        if (!s.isEmpty()) b.categoryId = Integer.parseInt(s);
        s = Utils.readLine("  Year [" + b.year + "]: ");
        if (!s.isEmpty()) b.year = Integer.parseInt(s);
        s = Utils.readLine("  Total copies [" + b.total + "]: ");
        if (!s.isEmpty()) b.total = Integer.parseInt(s);
        lib.updateBook(b);
        System.out.println("\n  Book updated.");
    }

    private void deleteBook() {
        if (!auth.isAdmin()) {
            System.out.println("  Only an Admin can delete books.");
            return;
        }
        int id = Utils.readInt("  Book ID to delete: ", 1, 1000000);
        if (Utils.confirm("  Are you sure?")) {
            lib.deleteBook(id);
            System.out.println("\n  Book deleted.");
        }
    }

    private void addCategory() {
        String n = Utils.readNonEmpty("  New category name: ");
        int id = lib.addCategory(n);
        System.out.println("\n  Category added with ID " + id + ".");
    }

    // =========================== members ===========================

    private void listMembers() {
        header("ALL MEMBERS");
        printMembers(lib.listMembers());
    }

    private void searchMembers() {
        String k = Utils.readNonEmpty("  Keyword (name/email/phone): ");
        printMembers(lib.searchMembers(k));
    }

    private void addMember() {
        header("REGISTER MEMBER");
        Member m = new Member();
        m.fullName = Utils.readNonEmpty("  Full name: ");
        m.email = Utils.readLine("  Email (optional): ");
        m.phone = Utils.readLine("  Phone (optional, digits only): ");
        int id = lib.registerMember(m);
        System.out.println("\n  Member registered with ID " + id + ".");
    }

    private void editMember() {
        int id = Utils.readInt("  Member ID to edit: ", 1, 1000000);
        Member m = lib.getMember(id);
        if (m == null) {
            System.out.println("  Member not found.");
            return;
        }
        System.out.println("  (press Enter to keep the current value)");
        String s;
        s = Utils.readLine("  Name [" + m.fullName + "]: ");
        if (!s.isEmpty()) m.fullName = s;
        s = Utils.readLine("  Email [" + m.email + "]: ");
        if (!s.isEmpty()) m.email = s;
        s = Utils.readLine("  Phone [" + m.phone + "]: ");
        if (!s.isEmpty()) m.phone = s;
        lib.updateMember(m);
        System.out.println("\n  Member updated.");
    }

    private void toggleMember() {
        int id = Utils.readInt("  Member ID: ", 1, 1000000);
        Member m = lib.getMember(id);
        if (m == null) {
            System.out.println("  Member not found.");
            return;
        }
        boolean newState = !m.active;
        lib.setMemberActive(id, newState);
        System.out.println("\n  Member is now " + (newState ? "ACTIVE" : "INACTIVE") + ".");
    }

    // ============================ loans ============================

    private void issueBook() {
        header("ISSUE BOOK");
        int memberId = Utils.readInt("  Member ID: ", 1, 1000000);
        int bookId = Utils.readInt("  Book ID: ", 1, 1000000);
        int loanId = lib.issueBook(bookId, memberId, auth.current().id);
        System.out.println("\n  Book issued. Loan ID = " + loanId + ". Return within "
                + Config.LOAN_DAYS + " days.");
    }

    private void returnBook() {
        header("RETURN BOOK");
        int loanId = Utils.readInt("  Loan ID: ", 1, 1000000);
        Loan l = lib.returnBook(loanId);
        System.out.println("\n  Book returned: " + l.bookTitle);
        if (l.fine > 0) {
            System.out.println("  Late by " + l.daysLate + " day(s). FINE = " + Utils.money(l.fine));
        } else {
            System.out.println("  Returned on time. No fine.");
        }
    }

    private void showActiveLoans() {
        header("ACTIVE LOANS");
        printLoans(lib.activeLoans());
    }

    private void showMemberHistory() {
        int id = Utils.readInt("  Member ID: ", 1, 1000000);
        printLoans(lib.memberHistory(id));
    }

    // ===================== reports & staff users =====================

    private void showOverdue() {
        header("OVERDUE LOANS");
        printLoans(lib.overdueLoans());
    }

    private void showStatistics() {
        header("LIBRARY STATISTICS");
        Stats s = lib.statistics();
        System.out.println("  Book titles ............ " + s.titles);
        System.out.println("  Total copies ........... " + s.copies);
        System.out.println("  Available copies ....... " + s.availableCopies);
        System.out.println("  Active members ......... " + s.members);
        System.out.println("  Active loans ........... " + s.activeLoans);
        System.out.println("  Overdue loans .......... " + s.overdueLoans);
        System.out.println("  Total fines recorded ... " + Utils.money(s.totalFines));
    }

    private void listUsers() {
        header("STAFF USERS");
        System.out.println(String.format("%-5s%-18s%-28s%s", "ID", "Username", "Full name", "Role"));
        System.out.println(line(64));
        for (User u : auth.listUsers()) {
            System.out.println(String.format("%-5d%-18s%-28s%s", u.id, u.username, u.fullName, u.role));
        }
    }

    private void addUser() {
        header("ADD STAFF USER");
        String username = Utils.readNonEmpty("  Username: ");
        String password = Utils.readPassword("  Password (min 6): ");
        String fullName = Utils.readNonEmpty("  Full name: ");
        int r = Utils.readInt("  Role (1 = Librarian, 2 = Admin): ", 1, 2);
        int id = auth.createUser(username, password, fullName, r == 2 ? "Admin" : "Librarian");
        System.out.println("\n  User created with ID " + id + ".");
    }
}
