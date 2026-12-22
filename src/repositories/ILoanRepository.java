package repositories;

import java.util.List;

import models.BookBorrowStat;
import models.CategoryStat;
import models.LibrarianActivity;
import models.Loan;
import models.MonthlyStat;
import models.Stats;

/**
 * Abstraction for loan persistence and borrowing analytics (DIP).
 */
public interface ILoanRepository {
    int issue(int bookId, int memberId, int loanDays, int issuedByUserId);
    void markReturned(int loanId, double fine);
    Loan getById(int loanId);
    List<Loan> getActive();
    List<Loan> getRecent(int limit);
    List<Loan> getAllFiltered(String statusFilter, String keyword);
    List<Loan> getByIssuedBy(int userId, int limit);
    List<Loan> getOverdue();
    List<Loan> getByMember(int memberId);
    int countActiveByMember(int memberId);
    int countOverdueByMember(int memberId);
    int countAllByBook(int bookId);
    boolean hasActiveLoanForBook(int memberId, int bookId);
    Stats getStats();
    List<MonthlyStat> getMonthlyActivity();
    List<BookBorrowStat> getMostBorrowedBooks(int limit);
    List<CategoryStat> getCategoryStats();
    List<LibrarianActivity> getLibrarianActivities();
}
