package model;

// Fixed list of book categories shown in the drop-down menus.
public enum Category {
    FICTION("Fiction"),
    NON_FICTION("Non-Fiction"),
    FANTASY("Fantasy"),
    SCIENCE("Science"),
    TECHNOLOGY("Technology"),
    HISTORY("History"),
    BIOGRAPHY("Biography"),
    SELF_HELP("Self-Help"),
    ROMANCE("Romance"),
    MYSTERY("Mystery"),
    RELIGION("Religion"),
    OTHER("Other");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    // Used by Swing combo boxes to display the friendly name
    @Override
    public String toString() {
        return label;
    }
}
