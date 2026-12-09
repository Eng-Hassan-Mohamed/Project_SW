package models;

public class Book {
    public int id = 0;
    public String isbn = "";
    public String title = "";
    public String author = "";
    public int categoryId = 0;
    public String category = "";   // category name (filled by SELECT ... JOIN)
    public int year = 0;
    public int total = 0;
    public int available = 0;
}
