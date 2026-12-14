package model;

import java.time.LocalDate;

public class Book {

    // Encapsulation: all fields are private
    private String bookId;
    private String title;
    private Category category;
    private ReadStatus status;
    private boolean favourite;
    private int rating;            // 0 = not rated, 1-5 stars (only for read books)
    private String notes;
    private LocalDate dateFinished;

    public Book(String bookId, String title, Category category, ReadStatus status,
                boolean favourite, int rating, String notes, LocalDate dateFinished) {
        this.bookId = bookId;
        this.title = title;
        this.category = category;
        this.status = status;
        this.favourite = favourite;
        this.rating = rating;
        this.notes = notes == null ? "" : notes;
        this.dateFinished = dateFinished;
        normalise();
    }

    // Keeps the data consistent whatever the status is
    private void normalise() {
        if (status == ReadStatus.READ) {
            if (dateFinished == null) {
                dateFinished = LocalDate.now();
            }
            rating = Math.max(0, Math.min(5, rating));
        } else {
            dateFinished = null;
            rating = 0;                 // only finished books can be rated
        }
    }

    // Marks the book as finished with a rating
    public void markAsRead(int rating) {
        this.status = ReadStatus.READ;
        this.rating = rating;
        this.dateFinished = LocalDate.now();
        normalise();
    }

    public void toggleFavourite() {
        favourite = !favourite;
    }

    // ---------- Getters ----------
    public String getBookId() { return bookId; }
    public String getTitle() { return title; }
    public Category getCategory() { return category; }
    public ReadStatus getStatus() { return status; }
    public boolean isFavourite() { return favourite; }
    public int getRating() { return rating; }
    public String getNotes() { return notes; }
    public LocalDate getDateFinished() { return dateFinished; }

    // Shows the rating as stars, e.g. 4 -> "★★★★☆"
    public String getStars() {
        if (rating == 0) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(i <= rating ? "\u2605" : "\u2606");
        }
        return sb.toString();
    }

    // Prints details to the console
    public void displayDetails() {
        System.out.println("Book ID: " + bookId);
        System.out.println("Title: " + title);
        System.out.println("Category: " + category);
        System.out.println("Status: " + status);
        System.out.println("Favourite: " + favourite);
        System.out.println("Rating: " + getStars());
    }
}
