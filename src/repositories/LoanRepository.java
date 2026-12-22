package repositories;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import db.Database;
import models.BookBorrowStat;
import models.CategoryStat;
import models.LibrarianActivity;
import models.Loan;
import models.MonthlyStat;
import models.Stats;

// Data access for the Loans table (+ statistics and analytics).
public class LoanRepository implements ILoanRepository {

    private static final String SELECT_LOAN =
            "SELECT l.LoanId, l.BookId, l.MemberId, l.IssuedBy, "
            + "       ISNULL(u.FullName, '') AS IssuedByName, "
            + "       b.Title AS BookTitle, m.FullName AS MemberName, "
            + "       CONVERT(VARCHAR(10), l.IssueDate, 120) AS IssueDate, "
            + "       CONVERT(VARCHAR(10), l.DueDate, 120)   AS DueDate, "
            + "       ISNULL(CONVERT(VARCHAR(10), l.ReturnDate, 120), '') AS ReturnDate, "
            + "       l.FineAmount, "
            + "       CASE WHEN l.ReturnDate IS NULL AND l.DueDate < CAST(GETDATE() AS DATE) "
            + "            THEN DATEDIFF(DAY, l.DueDate, CAST(GETDATE() AS DATE)) ELSE 0 END AS DaysLate "
            + "FROM Loans l "
            + "JOIN Books   b ON b.BookId   = l.BookId "
            + "JOIN Members m ON m.MemberId = l.MemberId "
            + "LEFT JOIN Users u ON u.UserId = l.IssuedBy ";

    private Loan toLoan(HashMap<String, String> r) {
        Loan l = new Loan();
        l.id = Database.toInt(r, "LoanId");
        l.bookId = Database.toInt(r, "BookId");
        l.memberId = Database.toInt(r, "MemberId");
        l.issuedBy = Database.toInt(r, "IssuedBy");
        l.issuedByName = Database.toStr(r, "IssuedByName");
        l.bookTitle = Database.toStr(r, "BookTitle");
        l.memberName = Database.toStr(r, "MemberName");
        l.issueDate = Database.toStr(r, "IssueDate");
        l.dueDate = Database.toStr(r, "DueDate");
        l.returnDate = Database.toStr(r, "ReturnDate");
        l.fine = Database.toDouble(r, "FineAmount");
        l.daysLate = Database.toInt(r, "DaysLate");
        return l;
    }

    private List<Loan> runLoanQuery(String tail, String... params) {
        List<Loan> list = new ArrayList<Loan>();
        for (HashMap<String, String> r : Database.query(SELECT_LOAN + tail, params)) {
            list.add(toLoan(r));
        }
        return list;
    }

    private int scalarCount(String sql, String... params) {
        List<HashMap<String, String>> rows = Database.query(sql, params);
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "Cnt");
    }

    public int issue(int bookId, int memberId, int loanDays, int issuedByUserId) {
        List<HashMap<String, String>> rows = Database.query(
                "INSERT INTO Loans (BookId, MemberId, IssuedBy, DueDate) OUTPUT INSERTED.LoanId "
                + "VALUES (CAST(? AS INT), CAST(? AS INT), CAST(? AS INT), "
                + "        DATEADD(DAY, CAST(? AS INT), CAST(GETDATE() AS DATE)))",
                String.valueOf(bookId), String.valueOf(memberId), String.valueOf(issuedByUserId),
                String.valueOf(loanDays));
        return rows.isEmpty() ? 0 : Database.toInt(rows.get(0), "LoanId");
    }

    public void markReturned(int loanId, double fine) {
        Database.execute(
                "UPDATE Loans SET ReturnDate = CAST(GETDATE() AS DATE), "
                + "       FineAmount = CAST(? AS DECIMAL(10,2)) "
                + "WHERE LoanId = CAST(? AS INT) AND ReturnDate IS NULL",
                String.valueOf(fine), String.valueOf(loanId));
    }

    public Loan getById(int loanId) {
        List<Loan> list = runLoanQuery("WHERE l.LoanId = CAST(? AS INT)", String.valueOf(loanId));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Loan> getActive() {
        return runLoanQuery("WHERE l.ReturnDate IS NULL ORDER BY l.DueDate");
    }

    public List<Loan> getRecent(int limit) {
        List<Loan> list = new ArrayList<Loan>();
        String sql = "SELECT TOP (CAST(? AS INT)) l.LoanId, l.BookId, l.MemberId, l.IssuedBy, "
                + "       ISNULL(u.FullName, '') AS IssuedByName, "
                + "       b.Title AS BookTitle, m.FullName AS MemberName, "
                + "       CONVERT(VARCHAR(10), l.IssueDate, 120) AS IssueDate, "
                + "       CONVERT(VARCHAR(10), l.DueDate, 120)   AS DueDate, "
                + "       ISNULL(CONVERT(VARCHAR(10), l.ReturnDate, 120), '') AS ReturnDate, "
                + "       l.FineAmount, "
                + "       CASE WHEN l.ReturnDate IS NULL AND l.DueDate < CAST(GETDATE() AS DATE) "
                + "            THEN DATEDIFF(DAY, l.DueDate, CAST(GETDATE() AS DATE)) ELSE 0 END AS DaysLate "
                + "FROM Loans l "
                + "JOIN Books   b ON b.BookId   = l.BookId "
                + "JOIN Members m ON m.MemberId = l.MemberId "
                + "LEFT JOIN Users u ON u.UserId = l.IssuedBy "
                + "ORDER BY l.LoanId DESC";
        for (HashMap<String, String> r : Database.query(sql, String.valueOf(limit))) {
            list.add(toLoan(r));
        }
        return list;
    }

    public List<Loan> getAllFiltered(String statusFilter, String keyword) {
        StringBuilder tail = new StringBuilder("WHERE 1=1 ");
        List<String> params = new ArrayList<String>();
        if ("ACTIVE".equalsIgnoreCase(statusFilter)) {
            tail.append("AND l.ReturnDate IS NULL ");
        } else if ("RETURNED".equalsIgnoreCase(statusFilter)) {
            tail.append("AND l.ReturnDate IS NOT NULL ");
        } else if ("OVERDUE".equalsIgnoreCase(statusFilter)) {
            tail.append("AND l.ReturnDate IS NULL AND l.DueDate < CAST(GETDATE() AS DATE) ");
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String k = keyword.trim();
            String like = "%" + k + "%";
            tail.append("AND (CAST(l.LoanId AS VARCHAR(20)) = ? OR b.Title LIKE ? OR m.FullName LIKE ? OR ISNULL(u.FullName,'') LIKE ?) ");
            params.add(k);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        tail.append("ORDER BY l.LoanId DESC");
        return runLoanQuery(tail.toString(), params.toArray(new String[0]));
    }

    public List<Loan> getByIssuedBy(int userId, int limit) {
        List<Loan> list = new ArrayList<Loan>();
        String sql = "SELECT TOP (CAST(? AS INT)) l.LoanId, l.BookId, l.MemberId, l.IssuedBy, "
                + "       ISNULL(u.FullName, '') AS IssuedByName, "
                + "       b.Title AS BookTitle, m.FullName AS MemberName, "
                + "       CONVERT(VARCHAR(10), l.IssueDate, 120) AS IssueDate, "
                + "       CONVERT(VARCHAR(10), l.DueDate, 120)   AS DueDate, "
                + "       ISNULL(CONVERT(VARCHAR(10), l.ReturnDate, 120), '') AS ReturnDate, "
                + "       l.FineAmount, "
                + "       CASE WHEN l.ReturnDate IS NULL AND l.DueDate < CAST(GETDATE() AS DATE) "
                + "            THEN DATEDIFF(DAY, l.DueDate, CAST(GETDATE() AS DATE)) ELSE 0 END AS DaysLate "
                + "FROM Loans l "
                + "JOIN Books   b ON b.BookId   = l.BookId "
                + "JOIN Members m ON m.MemberId = l.MemberId "
                + "LEFT JOIN Users u ON u.UserId = l.IssuedBy "
                + "WHERE l.IssuedBy = CAST(? AS INT) "
                + "ORDER BY l.LoanId DESC";
        for (HashMap<String, String> r : Database.query(sql, String.valueOf(limit), String.valueOf(userId))) {
            list.add(toLoan(r));
        }
        return list;
    }

    public List<Loan> getOverdue() {
        return runLoanQuery(
                "WHERE l.ReturnDate IS NULL AND l.DueDate < CAST(GETDATE() AS DATE) ORDER BY l.DueDate");
    }

    public List<Loan> getByMember(int memberId) {
        return runLoanQuery("WHERE l.MemberId = CAST(? AS INT) ORDER BY l.LoanId DESC",
                String.valueOf(memberId));
    }

    public int countActiveByMember(int memberId) {
        return scalarCount(
                "SELECT COUNT(*) AS Cnt FROM Loans WHERE MemberId = CAST(? AS INT) AND ReturnDate IS NULL",
                String.valueOf(memberId));
    }

    public int countOverdueByMember(int memberId) {
        return scalarCount(
                "SELECT COUNT(*) AS Cnt FROM Loans WHERE MemberId = CAST(? AS INT) "
                + "AND ReturnDate IS NULL AND DueDate < CAST(GETDATE() AS DATE)",
                String.valueOf(memberId));
    }

    public int countAllByBook(int bookId) {
        return scalarCount("SELECT COUNT(*) AS Cnt FROM Loans WHERE BookId = CAST(? AS INT)",
                String.valueOf(bookId));
    }

    public boolean hasActiveLoanForBook(int memberId, int bookId) {
        return scalarCount(
                "SELECT COUNT(*) AS Cnt FROM Loans WHERE MemberId = CAST(? AS INT) "
                + "AND BookId = CAST(? AS INT) AND ReturnDate IS NULL",
                String.valueOf(memberId), String.valueOf(bookId)) > 0;
    }

    public Stats getStats() {
        List<HashMap<String, String>> rows = Database.query(
                "SELECT "
                + " (SELECT COUNT(*) FROM Books) AS Titles, "
                + " (SELECT ISNULL(SUM(TotalCopies), 0) FROM Books) AS Copies, "
                + " (SELECT ISNULL(SUM(AvailableCopies), 0) FROM Books) AS Available, "
                + " (SELECT COUNT(*) FROM Categories) AS CategoriesCount, "
                + " (SELECT COUNT(*) FROM Members WHERE IsActive = 1) AS Members, "
                + " (SELECT COUNT(*) FROM Users WHERE Role = 'Librarian' AND IsActive = 1) AS ActiveLibrarians, "
                + " (SELECT COUNT(*) FROM Loans) AS TotalLoans, "
                + " (SELECT COUNT(*) FROM Loans WHERE ReturnDate IS NULL) AS ActiveLoans, "
                + " (SELECT COUNT(*) FROM Loans WHERE ReturnDate IS NULL "
                + "      AND DueDate < CAST(GETDATE() AS DATE)) AS Overdue, "
                + " (SELECT ISNULL(SUM(FineAmount), 0) FROM Loans) AS Fines");
        Stats s = new Stats();
        if (rows.isEmpty()) {
            return s;
        }
        HashMap<String, String> r = rows.get(0);
        s.titles = Database.toInt(r, "Titles");
        s.copies = Database.toInt(r, "Copies");
        s.availableCopies = Database.toInt(r, "Available");
        s.borrowedCopies = Math.max(0, s.copies - s.availableCopies);
        s.categoriesCount = Database.toInt(r, "CategoriesCount");
        s.members = Database.toInt(r, "Members");
        s.activeLibrarians = Database.toInt(r, "ActiveLibrarians");
        s.totalLoans = Database.toInt(r, "TotalLoans");
        s.activeLoans = Database.toInt(r, "ActiveLoans");
        s.overdueLoans = Database.toInt(r, "Overdue");
        s.totalFines = Database.toDouble(r, "Fines");
        return s;
    }

    public List<MonthlyStat> getMonthlyActivity() {
        String sql = "SELECT CONVERT(CHAR(7), IssueDate, 120) AS MonthKey, "
                + "       COUNT(*) AS IssuedCount, "
                + "       SUM(CASE WHEN ReturnDate IS NOT NULL THEN 1 ELSE 0 END) AS ReturnedCount, "
                + "       SUM(CASE WHEN ReturnDate IS NULL THEN 1 ELSE 0 END) AS ActiveCount, "
                + "       SUM(CASE WHEN ReturnDate IS NULL AND DueDate < CAST(GETDATE() AS DATE) THEN 1 ELSE 0 END) AS OverdueCount "
                + "FROM Loans "
                + "GROUP BY CONVERT(CHAR(7), IssueDate, 120) "
                + "ORDER BY MonthKey ASC";
        List<MonthlyStat> list = new ArrayList<MonthlyStat>();
        for (HashMap<String, String> r : Database.query(sql)) {
            MonthlyStat m = new MonthlyStat();
            m.month = Database.toStr(r, "MonthKey");
            m.issuedCount = Database.toInt(r, "IssuedCount");
            m.returnedCount = Database.toInt(r, "ReturnedCount");
            m.activeCount = Database.toInt(r, "ActiveCount");
            m.overdueCount = Database.toInt(r, "OverdueCount");
            list.add(m);
        }
        return list;
    }

    public List<BookBorrowStat> getMostBorrowedBooks(int limit) {
        String sql = "SELECT TOP (CAST(? AS INT)) b.BookId, b.Title, b.Author, c.Name AS Category, "
                + "       COUNT(l.LoanId) AS BorrowCount, b.AvailableCopies, b.TotalCopies "
                + "FROM Books b "
                + "JOIN Categories c ON c.CategoryId = b.CategoryId "
                + "LEFT JOIN Loans l ON l.BookId = b.BookId "
                + "GROUP BY b.BookId, b.Title, b.Author, c.Name, b.AvailableCopies, b.TotalCopies "
                + "ORDER BY BorrowCount DESC, b.Title ASC";
        List<BookBorrowStat> list = new ArrayList<BookBorrowStat>();
        for (HashMap<String, String> r : Database.query(sql, String.valueOf(limit))) {
            BookBorrowStat s = new BookBorrowStat();
            s.bookId = Database.toInt(r, "BookId");
            s.title = Database.toStr(r, "Title");
            s.author = Database.toStr(r, "Author");
            s.category = Database.toStr(r, "Category");
            s.borrowCount = Database.toInt(r, "BorrowCount");
            s.available = Database.toInt(r, "AvailableCopies");
            s.total = Database.toInt(r, "TotalCopies");
            list.add(s);
        }
        return list;
    }

    public List<CategoryStat> getCategoryStats() {
        String sql = "SELECT c.CategoryId, c.Name AS CategoryName, "
                + "       COUNT(b.BookId) AS TitlesCount, "
                + "       ISNULL(SUM(b.TotalCopies), 0) AS TotalCopies, "
                + "       ISNULL(SUM(b.AvailableCopies), 0) AS AvailableCopies "
                + "FROM Categories c "
                + "LEFT JOIN Books b ON b.CategoryId = c.CategoryId "
                + "GROUP BY c.CategoryId, c.Name "
                + "ORDER BY TotalCopies DESC, c.Name ASC";
        List<CategoryStat> list = new ArrayList<CategoryStat>();
        for (HashMap<String, String> r : Database.query(sql)) {
            CategoryStat cs = new CategoryStat();
            cs.categoryId = Database.toInt(r, "CategoryId");
            cs.categoryName = Database.toStr(r, "CategoryName");
            cs.titlesCount = Database.toInt(r, "TitlesCount");
            cs.totalCopies = Database.toInt(r, "TotalCopies");
            cs.availableCopies = Database.toInt(r, "AvailableCopies");
            cs.borrowedCopies = Math.max(0, cs.totalCopies - cs.availableCopies);
            list.add(cs);
        }
        return list;
    }

    public List<LibrarianActivity> getLibrarianActivities() {
        String sql = "SELECT u.UserId, u.Username, u.FullName, ISNULL(u.Email, '') AS Email, "
                + "       ISNULL(u.Phone, '') AS Phone, CAST(u.IsActive AS INT) AS IsActive, "
                + "       ISNULL(CONVERT(VARCHAR(19), u.LastLoginAt, 120), '') AS LastLoginAt, "
                + "       COUNT(l.LoanId) AS TotalIssued, "
                + "       SUM(CASE WHEN l.LoanId IS NOT NULL AND l.ReturnDate IS NULL THEN 1 ELSE 0 END) AS ActiveLoans, "
                + "       SUM(CASE WHEN l.LoanId IS NOT NULL AND l.ReturnDate IS NULL AND l.DueDate < CAST(GETDATE() AS DATE) THEN 1 ELSE 0 END) AS OverdueIssued "
                + "FROM Users u "
                + "LEFT JOIN Loans l ON l.IssuedBy = u.UserId "
                + "WHERE u.Role = 'Librarian' "
                + "GROUP BY u.UserId, u.Username, u.FullName, u.Email, u.Phone, u.IsActive, u.LastLoginAt "
                + "ORDER BY TotalIssued DESC, u.UserId ASC";
        List<LibrarianActivity> list = new ArrayList<LibrarianActivity>();
        for (HashMap<String, String> r : Database.query(sql)) {
            LibrarianActivity la = new LibrarianActivity();
            la.userId = Database.toInt(r, "UserId");
            la.username = Database.toStr(r, "Username");
            la.fullName = Database.toStr(r, "FullName");
            la.email = Database.toStr(r, "Email");
            la.phone = Database.toStr(r, "Phone");
            la.active = Database.toInt(r, "IsActive") == 1;
            la.lastLoginAt = Database.toStr(r, "LastLoginAt");
            la.totalIssued = Database.toInt(r, "TotalIssued");
            la.activeLoans = Database.toInt(r, "ActiveLoans");
            la.overdueIssued = Database.toInt(r, "OverdueIssued");
            list.add(la);
        }
        return list;
    }
}
