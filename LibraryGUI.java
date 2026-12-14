package ui;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

import model.Book;
import model.Category;
import model.ReadStatus;
import service.BookService;

public class LibraryGUI extends JFrame {

    // ---------- Form ----------
    private JTextField txtId;
    private JTextField txtTitle;
    private JComboBox<Category> cmbCategory;
    private JComboBox<ReadStatus> cmbStatus;
    private JComboBox<String> cmbRating;
    private JCheckBox chkFavourite;
    private JTextArea txtNotes;

    // ---------- Buttons ----------
    private JButton btnAdd, btnUpdate, btnDelete, btnMarkRead, btnFavourite, btnGoal, btnClear;

    // ---------- Filters ----------
    private JTextField txtSearch;
    private JComboBox<Object> cmbFilterCategory;
    private JToggleButton tabAll, tabFav, tabRead, tabReading, tabWant;

    private JLabel lblStatus;
    private JLabel lblStats;
    private JProgressBar goalBar;

    private JTable bookTable;
    private DefaultTableModel tableModel;

    private BookService bookService;

    public LibraryGUI() {

        bookService = new BookService();

        setTitle("My Personal Library");
        setSize(1300, 760);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        mainPanel.add(buildTopPanel(), BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(15, 15));
        centerPanel.add(buildFormPanel(), BorderLayout.WEST);
        centerPanel.add(buildTablePanel(), BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        mainPanel.add(buildBottomPanel(), BorderLayout.SOUTH);

        add(mainPanel);

        // ---------- Events ----------
        btnAdd.addActionListener(e -> addBook());
        btnUpdate.addActionListener(e -> updateBook());
        btnDelete.addActionListener(e -> deleteBook());
        btnMarkRead.addActionListener(e -> markAsRead());
        btnFavourite.addActionListener(e -> toggleFavourite());
        btnGoal.addActionListener(e -> setGoal());
        btnClear.addActionListener(e -> clearFields());

        // Live search while typing
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshTable(); }
            public void removeUpdate(DocumentEvent e) { refreshTable(); }
            public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });
        cmbFilterCategory.addActionListener(e -> refreshTable());

        for (JToggleButton t : new JToggleButton[]{tabAll, tabFav, tabRead, tabReading, tabWant}) {
            t.addActionListener(e -> refreshTable());
        }

        bookTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedBook();
            }
        });

        refreshTable();
        clearFields();
        setVisible(true);
    }

    // ================= UI building =================

    private JPanel buildTopPanel() {
        JPanel top = new JPanel(new BorderLayout(5, 8));

        JLabel heading = new JLabel("MY PERSONAL LIBRARY", SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 25));
        top.add(heading, BorderLayout.NORTH);

        lblStats = new JLabel("", SwingConstants.CENTER);
        lblStats.setFont(new Font("Arial", Font.PLAIN, 14));

        goalBar = new JProgressBar(0, 100);
        goalBar.setStringPainted(true);

        JPanel statsPanel = new JPanel(new BorderLayout(5, 5));
        statsPanel.setBorder(BorderFactory.createTitledBorder("Reading Statistics"));
        statsPanel.add(lblStats, BorderLayout.CENTER);
        statsPanel.add(goalBar, BorderLayout.SOUTH);
        top.add(statsPanel, BorderLayout.CENTER);

        return top;
    }

    private JPanel buildFormPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Book Information"));
        form.setPreferredSize(new Dimension(390, 0));

        txtId = new JTextField();
        txtId.setEditable(false);          // IDs are generated automatically
        txtTitle = new JTextField();
        cmbCategory = new JComboBox<>(Category.values());
        cmbStatus = new JComboBox<>(ReadStatus.values());
        cmbRating = new JComboBox<>(new String[]{
                "Not rated", "1 star", "2 stars", "3 stars", "4 stars", "5 stars"});
        chkFavourite = new JCheckBox("Add to favourites");
        txtNotes = new JTextArea(5, 20);
        txtNotes.setLineWrap(true);
        txtNotes.setWrapStyleWord(true);

        int row = 0;
        addRow(form, row++, "Book ID:", txtId);
        addRow(form, row++, "Title:", txtTitle);
        addRow(form, row++, "Category:", cmbCategory);
        addRow(form, row++, "Status:", cmbStatus);
        addRow(form, row++, "My Rating:", cmbRating);
        addRow(form, row++, "", chkFavourite);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(6, 8, 6, 8);
        form.add(new JLabel("Notes / Review:"), c);

        c.gridx = 1;
        c.weightx = 1;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        form.add(new JScrollPane(txtNotes), c);

        return form;
    }

    private void addRow(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(6, 8, 6, 8);
        panel.add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
    }

    private JPanel buildTablePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        // ----- Section tabs (All / Favourites / Read ...) -----
        tabAll = new JToggleButton("All Books", true);
        tabFav = new JToggleButton("\u2665 Favourites");
        tabRead = new JToggleButton("Already Read");
        tabReading = new JToggleButton("Currently Reading");
        tabWant = new JToggleButton("Want to Read");

        ButtonGroup group = new ButtonGroup();
        JPanel tabsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        for (JToggleButton t : new JToggleButton[]{tabAll, tabFav, tabRead, tabReading, tabWant}) {
            group.add(t);
            tabsPanel.add(t);
        }

        // ----- Search + category filter -----
        txtSearch = new JTextField(15);
        cmbFilterCategory = new JComboBox<>();
        cmbFilterCategory.addItem("All Categories");
        for (Category c : Category.values()) {
            cmbFilterCategory.addItem(c);
        }

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(txtSearch);
        searchPanel.add(new JLabel("Category:"));
        searchPanel.add(cmbFilterCategory);

        JPanel header = new JPanel(new BorderLayout());
        header.add(tabsPanel, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        // ----- Table -----
        String[] columns = {
                "ID", "Title", "Category", "Status", "Rating", "Fav"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        bookTable = new JTable(tableModel);
        bookTable.setAutoCreateRowSorter(true);      // click a header to sort
        bookTable.setRowHeight(24);
        bookTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        bookTable.getColumnModel().getColumn(1).setPreferredWidth(260);
        bookTable.getColumnModel().getColumn(5).setPreferredWidth(40);

        JScrollPane scrollPane = new JScrollPane(bookTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Book Records"));
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel buildBottomPanel() {
        JPanel buttonPanel = new JPanel(new GridLayout(1, 7, 10, 10));

        btnAdd = new JButton("Add Book");
        btnUpdate = new JButton("Update");
        btnDelete = new JButton("Delete");
        btnMarkRead = new JButton("Mark as Read");
        btnFavourite = new JButton("Toggle \u2665");
        btnGoal = new JButton("Yearly Goal");
        btnClear = new JButton("Clear");

        buttonPanel.add(btnAdd);
        buttonPanel.add(btnUpdate);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnMarkRead);
        buttonPanel.add(btnFavourite);
        buttonPanel.add(btnGoal);
        buttonPanel.add(btnClear);

        lblStatus = new JLabel("Welcome! Add a book to start your library.", SwingConstants.CENTER);
        lblStatus.setFont(new Font("Arial", Font.ITALIC, 15));

        JPanel south = new JPanel(new BorderLayout(10, 10));
        south.add(lblStatus, BorderLayout.NORTH);
        south.add(buttonPanel, BorderLayout.CENTER);
        return south;
    }

    // ================= Actions =================

    private void addBook() {
        if (!validateFields()) {
            return;
        }

        Book book = buildBookFromForm(bookService.nextId(), null);

        if (bookService.addBook(book)) {
            refreshTable();
            lblStatus.setText("\"" + book.getTitle() + "\" was added to your library.");
            JOptionPane.showMessageDialog(this, "Book added successfully!");
            clearFields();
        } else {
            JOptionPane.showMessageDialog(this,
                    "This book is already in your library!");
        }
    }

    private void updateBook() {
        String id = txtId.getText().trim();
        Book old = bookService.searchBook(id);

        if (old == null) {
            JOptionPane.showMessageDialog(this, "Select a book from the table first.");
            return;
        }
        if (!validateFields()) {
            return;
        }

        Book updated = buildBookFromForm(id, old);
        bookService.updateBook(updated);
        refreshTable();
        selectRow(id);
        lblStatus.setText("Details of \"" + updated.getTitle() + "\" were updated.");
    }

    private void deleteBook() {
        String id = txtId.getText().trim();
        Book book = bookService.searchBook(id);

        if (book == null) {
            JOptionPane.showMessageDialog(this, "Select a book from the table first.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete \"" + book.getTitle() + "\"?",
                "Delete Confirmation",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {
            bookService.deleteBook(id);
            refreshTable();
            lblStatus.setText("\"" + book.getTitle() + "\" was removed from your library.");
            clearFields();
        }
    }

    private void markAsRead() {
        String id = txtId.getText().trim();
        Book book = bookService.searchBook(id);

        if (book == null) {
            JOptionPane.showMessageDialog(this, "Select a book from the table first.");
            return;
        }

        String[] options = {"Not rated", "1 star", "2 stars", "3 stars", "4 stars", "5 stars"};
        String choice = (String) JOptionPane.showInputDialog(
                this,
                "How would you rate \"" + book.getTitle() + "\"?",
                "Finished the book!",
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[4]);

        if (choice == null) {
            return;     // cancelled
        }

        int rating = 0;
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(choice)) rating = i;
        }

        bookService.markAsRead(id, rating);
        refreshTable();
        selectRow(id);
        lblStatus.setText("Congratulations! You finished \"" + book.getTitle() + "\".");
    }

    private void toggleFavourite() {
        String id = txtId.getText().trim();
        Book book = bookService.searchBook(id);

        if (book == null) {
            JOptionPane.showMessageDialog(this, "Select a book from the table first.");
            return;
        }

        bookService.toggleFavourite(id);
        refreshTable();
        selectRow(id);
        lblStatus.setText(book.isFavourite()
                ? "\"" + book.getTitle() + "\" is now one of your favourites."
                : "\"" + book.getTitle() + "\" was removed from favourites.");
    }

    private void setGoal() {
        String input = JOptionPane.showInputDialog(this,
                "How many books do you want to read this year?",
                bookService.getYearlyGoal());

        if (input == null) {
            return;
        }

        try {
            int goal = Integer.parseInt(input.trim());
            if (goal < 1 || goal > 1000) {
                JOptionPane.showMessageDialog(this, "Goal must be between 1 and 1000.");
                return;
            }
            bookService.setYearlyGoal(goal);
            updateStats();
            lblStatus.setText("Yearly reading goal set to " + goal + " books.");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid whole number.");
        }
    }

    private void clearFields() {
        txtId.setText(bookService.nextId() + " (new)");
        txtTitle.setText("");
        cmbCategory.setSelectedIndex(0);
        cmbStatus.setSelectedItem(ReadStatus.WANT_TO_READ);
        cmbRating.setSelectedIndex(0);
        chkFavourite.setSelected(false);
        txtNotes.setText("");
        bookTable.clearSelection();
    }

    // ================= Helpers =================

    // Builds a Book from the form. "old" is used to keep the finish date when updating.
    private Book buildBookFromForm(String id, Book old) {
        return new Book(
                id,
                txtTitle.getText().trim(),
                (Category) cmbCategory.getSelectedItem(),
                (ReadStatus) cmbStatus.getSelectedItem(),
                chkFavourite.isSelected(),
                cmbRating.getSelectedIndex(),
                txtNotes.getText().trim(),
                old == null ? null : old.getDateFinished()
        );
    }

    private boolean validateFields() {
        if (txtTitle.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter the book title.");
            return false;
        }
        return true;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);

        ReadStatus status = null;
        boolean favouritesOnly = false;
        if (tabFav.isSelected()) favouritesOnly = true;
        else if (tabRead.isSelected()) status = ReadStatus.READ;
        else if (tabReading.isSelected()) status = ReadStatus.READING;
        else if (tabWant.isSelected()) status = ReadStatus.WANT_TO_READ;

        Object chosen = cmbFilterCategory.getSelectedItem();
        Category category = chosen instanceof Category ? (Category) chosen : null;

        for (Book b : bookService.filter(status, favouritesOnly, category, txtSearch.getText())) {
            Object[] row = {
                    b.getBookId(),
                    b.getTitle(),
                    b.getCategory(),
                    b.getStatus(),
                    b.getStars(),
                    b.isFavourite() ? "\u2665" : ""
            };
            tableModel.addRow(row);
        }

        updateStats();
    }

    private void updateStats() {
        int total = bookService.getAllBooks().size();
        int read = bookService.countByStatus(ReadStatus.READ);
        int reading = bookService.countByStatus(ReadStatus.READING);
        int want = bookService.countByStatus(ReadStatus.WANT_TO_READ);

        lblStats.setText(String.format(
                "<html><div style='text-align:center'>Total: <b>%d</b> &nbsp;|&nbsp; Read: <b>%d</b> "
                        + "&nbsp;|&nbsp; Reading: <b>%d</b> &nbsp;|&nbsp; Want to read: <b>%d</b> "
                        + "&nbsp;|&nbsp; Favourites: <b>%d</b><br>"
                        + "Average rating: <b>%.1f</b> "
                        + "&nbsp;|&nbsp; Top category: <b>%s</b></div></html>",
                total, read, reading, want, bookService.countFavourites(),
                bookService.getAverageRating(), bookService.getTopCategory()));

        int finished = bookService.getBooksFinishedThisYear();
        int goal = bookService.getYearlyGoal();
        goalBar.setValue(Math.min(100, finished * 100 / goal));
        goalBar.setString("Yearly goal: " + finished + " / " + goal + " books finished");
    }

    // Highlights the row of the given book after the table is rebuilt
    private void selectRow(String id) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (tableModel.getValueAt(i, 0).toString().equalsIgnoreCase(id)) {
                int viewRow = bookTable.convertRowIndexToView(i);
                bookTable.setRowSelectionInterval(viewRow, viewRow);
                return;
            }
        }
    }

    private void loadSelectedBook() {
        int viewRow = bookTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }

        int modelRow = bookTable.convertRowIndexToModel(viewRow);
        Book b = bookService.searchBook(tableModel.getValueAt(modelRow, 0).toString());

        if (b != null) {
            txtId.setText(b.getBookId());
            txtTitle.setText(b.getTitle());
            cmbCategory.setSelectedItem(b.getCategory());
            cmbStatus.setSelectedItem(b.getStatus());
            cmbRating.setSelectedIndex(b.getRating());
            chkFavourite.setSelected(b.isFavourite());
            txtNotes.setText(b.getNotes());
        }
    }
}
