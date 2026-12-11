package ui.gui;

import models.Book;

/**
 * Navigation callbacks shared between AppShell and its views.
 */
public interface AppNavigator {
    void goDashboard();
    void goBooks();
    void goAddBook();
    void goEditBook(Book book);
    void goMembers(boolean openRegisterDialog);
    void goLoans(String focusAction); // null, "ISSUE", or "RETURN"
    void goReports();
    void goStaffUsers();
}
