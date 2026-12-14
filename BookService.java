package service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;

import model.Book;
import model.Category;
import model.ReadStatus;

public class BookService {

    private static final String FILE_NAME = "library_data.txt";

    private ArrayList<Book> books = new ArrayList<>();
    private int yearlyGoal = 12;

    public BookService() {
        load();
    }

    // ---------- Basic operations ----------

    // Next free ID such as B001, B002 ...
    public String nextId() {
        int max = 0;
        for (Book b : books) {
            try {
                max = Math.max(max, Integer.parseInt(b.getBookId().substring(1)));
            } catch (Exception ignored) {
            }
        }
        return String.format("B%03d", max + 1);
    }

    public boolean addBook(Book book) {
        if (searchBook(book.getBookId()) != null || isDuplicate(book)) {
            return false;
        }
        books.add(book);
        save();
        return true;
    }

    // Same title (ignoring upper/lower case) counts as a duplicate
    private boolean isDuplicate(Book book) {
        for (Book b : books) {
            if (b.getTitle().equalsIgnoreCase(book.getTitle())) {
                return true;
            }
        }
        return false;
    }

    public ArrayList<Book> getAllBooks() {
        return books;
    }

    public Book searchBook(String id) {
        for (Book b : books) {
            if (b.getBookId().equalsIgnoreCase(id)) {
                return b;
            }
        }
        return null;
    }

    // Replaces the old record that has the same ID
    public boolean updateBook(Book updated) {
        for (int i = 0; i < books.size(); i++) {
            if (books.get(i).getBookId().equalsIgnoreCase(updated.getBookId())) {
                books.set(i, updated);
                save();
                return true;
            }
        }
        return false;
    }

    public boolean deleteBook(String id) {
        Book b = searchBook(id);
        if (b != null) {
            books.remove(b);
            save();
            return true;
        }
        return false;
    }

    public boolean toggleFavourite(String id) {
        Book b = searchBook(id);
        if (b != null) {
            b.toggleFavourite();
            save();
            return true;
        }
        return false;
    }

    public boolean markAsRead(String id, int rating) {
        Book b = searchBook(id);
        if (b != null) {
            b.markAsRead(rating);
            save();
            return true;
        }
        return false;
    }

    // ---------- Filtering ----------
    // status = null means any status, category = null means any category
    public ArrayList<Book> filter(ReadStatus status, boolean favouritesOnly,
                                  Category category, String text) {
        ArrayList<Book> result = new ArrayList<>();
        String t = text == null ? "" : text.trim().toLowerCase();

        for (Book b : books) {
            if (status != null && b.getStatus() != status) continue;
            if (favouritesOnly && !b.isFavourite()) continue;
            if (category != null && b.getCategory() != category) continue;
            if (!t.isEmpty()
                    && !b.getTitle().toLowerCase().contains(t)
                    && !b.getBookId().toLowerCase().contains(t)) continue;
            result.add(b);
        }
        return result;
    }

    // ---------- Statistics ----------
    public int countByStatus(ReadStatus status) {
        int count = 0;
        for (Book b : books) {
            if (b.getStatus() == status) count++;
        }
        return count;
    }

    public int countFavourites() {
        int count = 0;
        for (Book b : books) {
            if (b.isFavourite()) count++;
        }
        return count;
    }

    public double getAverageRating() {
        int sum = 0, count = 0;
        for (Book b : books) {
            if (b.getRating() > 0) {
                sum += b.getRating();
                count++;
            }
        }
        return count == 0 ? 0 : (double) sum / count;
    }

    public int getBooksFinishedThisYear() {
        int year = LocalDate.now().getYear();
        int count = 0;
        for (Book b : books) {
            if (b.getDateFinished() != null && b.getDateFinished().getYear() == year) {
                count++;
            }
        }
        return count;
    }

    public String getTopCategory() {
        Category best = null;
        int bestCount = 0;
        for (Category c : Category.values()) {
            int count = 0;
            for (Book b : books) {
                if (b.getCategory() == c) count++;
            }
            if (count > bestCount) {
                bestCount = count;
                best = c;
            }
        }
        return best == null ? "-" : best + " (" + bestCount + ")";
    }

    public int getYearlyGoal() {
        return yearlyGoal;
    }

    public void setYearlyGoal(int goal) {
        this.yearlyGoal = goal;
        save();
    }

    // ---------- File storage (tab separated) ----------
    private void save() {
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(FILE_NAME), StandardCharsets.UTF_8))) {
            out.println("#GOAL\t" + yearlyGoal);
            for (Book b : books) {
                out.println(String.join("\t",
                        esc(b.getBookId()),
                        esc(b.getTitle()),
                        b.getCategory().name(),
                        b.getStatus().name(),
                        String.valueOf(b.isFavourite()),
                        String.valueOf(b.getRating()),
                        esc(b.getNotes()),
                        b.getDateFinished() == null ? "" : b.getDateFinished().toString()));
            }
        } catch (IOException e) {
            System.out.println("Could not save library: " + e.getMessage());
        }
    }

    private void load() {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            return;
        }
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("#GOAL")) {
                    yearlyGoal = Integer.parseInt(line.split("\t")[1]);
                    continue;
                }
                String[] p = line.split("\t", -1);
                if (p.length != 8) continue;      // skips lines from an older format
                try {
                    books.add(new Book(
                            unesc(p[0]), unesc(p[1]),
                            Category.valueOf(p[2]),
                            ReadStatus.valueOf(p[3]),
                            Boolean.parseBoolean(p[4]), Integer.parseInt(p[5]),
                            unesc(p[6]),
                            p[7].isEmpty() ? null : LocalDate.parse(p[7])));
                } catch (Exception ignored) {
                    // skip a damaged line and keep loading the rest
                }
            }
        } catch (Exception e) {
            System.out.println("Could not load library: " + e.getMessage());
        }
    }

    // Protects tabs and new lines inside text fields
    private String esc(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }

    private String unesc(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
