package model;

// Where a book is in the reader's journey.
public enum ReadStatus {
    WANT_TO_READ("Want to Read"),
    READING("Currently Reading"),
    READ("Already Read");

    private final String label;

    ReadStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
