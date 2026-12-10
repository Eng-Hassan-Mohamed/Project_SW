package models;

public class Loan {
    public int id = 0;
    public int bookId = 0;
    public int memberId = 0;
    public int issuedBy = 0;
    public String issuedByName = "";
    public String bookTitle = "";
    public String memberName = "";
    public String issueDate = "";
    public String dueDate = "";
    public String returnDate = "";   
    public double fine = 0.0;
    public int daysLate = 0;         
}
