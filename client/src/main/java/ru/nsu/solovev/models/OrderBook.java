package ru.nsu.solovev.models;

public class OrderBook {
    private String isbn;
    private int copies_count;
    private String book_name;

    public OrderBook() {}

    public OrderBook(String isbn, int copiesCount) {
        this.isbn = isbn;
        this.copies_count = copiesCount;
    }

    public OrderBook(String isbn, int copiesCount, String bookName) {
        this.isbn = isbn;
        this.copies_count = copiesCount;
        this.book_name = bookName;
    }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public int getCopiesCount() { return copies_count; }
    public void setCopiesCount(int copiesCount) { this.copies_count = copiesCount; }

    public String getBookName() { return book_name; }
    public void setBookName(String bookName) { this.book_name = bookName; }
}