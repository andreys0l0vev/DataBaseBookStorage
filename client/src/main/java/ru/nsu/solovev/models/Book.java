package ru.nsu.solovev.models;

import com.google.gson.annotations.SerializedName;

public class Book {
    @SerializedName("ISBN")
    private String ISBN;

    @SerializedName("book_name")
    private String book_name;

    @SerializedName("book_description")
    private String book_description;

    @SerializedName("cost")
    private double cost;

    @SerializedName("publisher_name")
    private String publisher_name;

    @SerializedName("publication_year")
    private int publication_year;

    @SerializedName("age_restriction")
    private int age_restriction;

    @SerializedName("page_count")
    private int page_count;

    @SerializedName("authors_list")
    private String authors_list;

    @SerializedName("genres_list")
    private String genres_list;

    @SerializedName("subgenres_list")
    private String subgenres_list;

    @SerializedName("pressrun")
    private int pressrun;

    @SerializedName("type_cover")
    private String type_cover;

    @SerializedName("book_weight")
    private int book_weight;

    @SerializedName("book_length")
    private double book_length;

    @SerializedName("book_width")
    private double book_width;

    @SerializedName("book_thickness")
    private double book_thickness;

    private int copies_count;
    public int getCopiesCount() { return copies_count; }
    public void setCopiesCount(int copies_count) { this.copies_count = copies_count; }

    public String getIsbn() { return ISBN; }
    public void setIsbn(String ISBN) { this.ISBN = ISBN; }

    public String getBookName() { return book_name; }
    public void setBookName(String book_name) { this.book_name = book_name; }

    public String getBookDescription() { return book_description; }
    public void setBookDescription(String book_description) { this.book_description = book_description; }

    public double getCost() { return cost; }
    public void setCost(double cost) { this.cost = cost; }

    public String getPublisherName() { return publisher_name; }
    public void setPublisherName(String publisher_name) { this.publisher_name = publisher_name; }

    public int getPublicationYear() { return publication_year; }
    public void setPublicationYear(int publication_year) { this.publication_year = publication_year; }

    public int getAgeRestriction() { return age_restriction; }
    public void setAgeRestriction(int age_restriction) { this.age_restriction = age_restriction; }

    public int getPageCount() { return page_count; }
    public void setPageCount(int page_count) { this.page_count = page_count; }

    public String getAuthorsList() { return authors_list != null ? authors_list : ""; }
    public void setAuthorsList(String authors_list) { this.authors_list = authors_list; }

    public String getGenresList() { return genres_list != null ? genres_list : ""; }
    public void setGenresList(String genres_list) { this.genres_list = genres_list; }

    public String getSubgenresList() { return subgenres_list != null ? subgenres_list : ""; }
    public void setSubgenresList(String subgenres_list) { this.subgenres_list = subgenres_list; }

    public int getPressrun() { return pressrun; }
    public void setPressrun(int pressrun) { this.pressrun = pressrun; }

    public String getTypeCover() { return type_cover; }
    public void setTypeCover(String type_cover) { this.type_cover = type_cover; }

    public int getBookWeight() { return book_weight; }
    public void setBookWeight(int book_weight) { this.book_weight = book_weight; }

    public double getBookLength() { return book_length; }
    public void setBookLength(double book_length) { this.book_length = book_length; }

    public double getBookWidth() { return book_width; }
    public void setBookWidth(double book_width) { this.book_width = book_width; }

    public double getBookThickness() { return book_thickness; }
    public void setBookThickness(double book_thickness) { this.book_thickness = book_thickness; }

    @Override
    public String toString() {
        return String.format("%s (%d) - %.2f руб. | %s | %s",
                book_name, publication_year, cost,
                authors_list != null ? authors_list : "Автор неизвестен",
                page_count > 0 ? page_count + " стр." : "");
    }
}