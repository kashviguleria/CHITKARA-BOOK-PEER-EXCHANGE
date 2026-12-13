
package service;

import dao.BookExchangeStore;
import dao.Database;
import model.Book;

import model.Student;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.sql.*;

public class ExchangeService {

    // STUDENT LOGIN
    public Student login(String studentId, String password) {

        String sql = "SELECT * FROM students WHERE student_id = ? AND password = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, studentId);
            ps.setString(2, password);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new Student(
                    rs.getString("student_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("password"),
                    rs.getString("stream")
                );
            }

        } catch (SQLException e) {
            System.out.println("Login failed: " + e.getMessage());
        }

        return null;
    }


    // STUDENT REGISTRATION
    public boolean register(String studentId, String name,
            String email, String password, String stream) {

        String sql = "INSERT INTO students " +
            "(student_id, name, email, password, stream) VALUES (?, ?, ?, ?, ?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, studentId);
            ps.setString(2, name);
            ps.setString(3, email);
            ps.setString(4, password);
            ps.setString(5, stream);

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Registration failed: " + e.getMessage());
            return false;
        }
    }


    // ADD BOOK TO MYSQL
    public void addBook(String title, String author, String subject,
            String stream, String ownerId, String ebookText) {

        String id = "BK" + UUID.randomUUID()
            .toString().replace("-", "").substring(0, 10).toUpperCase();

        String sql = "INSERT INTO books " +
            "(book_id, title, author, subject, stream, owner_id, is_available, ebook_content) " +
            "VALUES (?, ?, ?, ?, ?, ?, TRUE, ?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, id);
            ps.setString(2, title);
            ps.setString(3, author);
            ps.setString(4, subject);
            ps.setString(5, stream);
            ps.setString(6, ownerId);
            ps.setString(7, ebookText);

            ps.executeUpdate();

            Book book = new Book(
                id, title, author, subject, stream, ownerId, ebookText
            );

            BookExchangeStore.books.put(id, book);

            System.out.println("Book saved to MySQL: " + id);

        } catch (SQLException e) {
            System.out.println("Book insertion failed: " + e.getMessage());
        }
    }


    // LOAD ALL BOOKS FROM MYSQL
    private void loadBooksFromDatabase() {

        String sql = "SELECT * FROM books";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            BookExchangeStore.books.clear();

            while (rs.next()) {

                Book book = new Book(
                    rs.getString("book_id"),
                    rs.getString("title"),
                    rs.getString("author"),
                    rs.getString("subject"),
                    rs.getString("stream"),
                    rs.getString("owner_id"),
                    rs.getString("ebook_content")
                );

                book.setAvailable(rs.getBoolean("is_available"));
                book.setCurrentHolderId(rs.getString("current_holder_id"));

                Date due = rs.getDate("due_date");

                if (due != null) {
                    book.setDueDate(due.toLocalDate());
                }

                BookExchangeStore.books.put(book.getBookId(), book);
            }

        } catch (SQLException e) {
            System.out.println("Book loading failed: " + e.getMessage());
        }
    }


    // SEARCH BOOKS FROM MYSQL
    public List<Book> searchBooks(String query, String streamFilter) {

        loadBooksFromDatabase();

        return BookExchangeStore.books.values().stream()

            .filter(b ->
                streamFilter == null ||
                streamFilter.equals("ALL") ||
                b.getStream().equalsIgnoreCase(streamFilter)
            )

            .filter(b ->
                query == null ||
                query.isBlank() ||
                b.getTitle().toLowerCase().contains(query.toLowerCase()) ||
                b.getAuthor().toLowerCase().contains(query.toLowerCase()) ||
                b.getSubject().toLowerCase().contains(query.toLowerCase())
            )

            .collect(Collectors.toList());
    }


    // REQUEST OR WAITLIST BOOK
    public String requestOrWaitlistBook(String bookId, String studentId) {

        loadBooksFromDatabase();

        Book book = BookExchangeStore.books.get(bookId);
        System.out.println("Waitlist test - Book ID: " + bookId);
System.out.println("Waitlist test - Student ID: " + studentId);
System.out.println("Book found: " + (book != null));

if (book != null) {
    System.out.println("Book available: " + book.isAvailable());
}

        if (book == null) {
            return "Book not found. Please refresh the page.";
        }

        String requestId = "REQ-" +
            UUID.randomUUID().toString().substring(0, 5).toUpperCase();

        String insertRequest = "INSERT INTO exchange_requests " +
            "(request_id, book_id, requester_id, owner_id, request_date) " +
            "VALUES (?, ?, ?, ?, ?)";

        String updateBook = "UPDATE books SET is_available = FALSE, " +
            "current_holder_id = ?, due_date = ? WHERE book_id = ?";

        try (Connection con = Database.getConnection()) {

            if (book.isAvailable()) {

                con.setAutoCommit(false);

                try (PreparedStatement ps = con.prepareStatement(insertRequest);
                     PreparedStatement update = con.prepareStatement(updateBook)) {

                    ps.setString(1, requestId);
                    ps.setString(2, bookId);
                    ps.setString(3, studentId);
                    ps.setString(4, book.getOwnerId());
                    ps.setDate(5, Date.valueOf(LocalDate.now()));

                    ps.executeUpdate();

                    LocalDate dueDate = LocalDate.now().plusDays(7);

                    update.setString(1, studentId);
                    update.setDate(2, Date.valueOf(dueDate));
                    update.setString(3, bookId);

                    update.executeUpdate();

                    con.commit();

                    book.setAvailable(false);
                    book.setCurrentHolderId(studentId);
                    book.setDueDate(dueDate);

                    return "Pre-booked successfully! Pick up from owner (" +
                        book.getOwnerId() + "). Return due: " + dueDate;

                } catch (SQLException e) {
                    con.rollback();
                    throw e;
                }

            } else {

                String insertWaitlist = "INSERT IGNORE INTO book_waitlist " +
                    "(book_id, student_id) VALUES (?, ?)";

                try (PreparedStatement ps = con.prepareStatement(insertWaitlist)) {

                    ps.setString(1, bookId);
                    ps.setString(2, studentId);

                    int inserted = ps.executeUpdate();

                    String countSql = "SELECT COUNT(*) FROM book_waitlist WHERE book_id = ?";

                    try (PreparedStatement count = con.prepareStatement(countSql)) {

                        count.setString(1, bookId);

                        ResultSet rs = count.executeQuery();

                        if (rs.next()) {

                            int position = rs.getInt(1);

                            if (inserted == 0) {
                                return "You are already on the waitlist. Your position is #" +
                                    position;
                            }

                            return "Book unavailable until " + book.getDueDate() +
                                ". Added to Waitlist (Position #" + position +
                                "). E-Book is open!";
                        }
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Request/Waitlist failed: " + e.getMessage());
            return "Something went wrong. Please try again.";
        }

        return "Unable to process request.";
    }


    // RETURN BOOK AND ASSIGN TO NEXT WAITLISTED STUDENT
    public String returnBook(String bookId) {

        String findNext = "SELECT queue_id, student_id FROM book_waitlist " +
            "WHERE book_id = ? ORDER BY queued_at ASC, queue_id ASC LIMIT 1 FOR UPDATE";

        String deleteNext = "DELETE FROM book_waitlist WHERE queue_id = ?";

        String updateBook = "UPDATE books SET is_available = ?, " +
            "current_holder_id = ?, due_date = ? WHERE book_id = ?";

        try (Connection con = Database.getConnection()) {

            con.setAutoCommit(false);

            try {

                String nextStudent = null;
                long queueId = -1;

                try (PreparedStatement ps = con.prepareStatement(findNext)) {

                    ps.setString(1, bookId);

                    ResultSet rs = ps.executeQuery();

                    if (rs.next()) {
                        queueId = rs.getLong("queue_id");
                        nextStudent = rs.getString("student_id");
                    }
                }

                if (nextStudent != null) {

                    try (PreparedStatement ps = con.prepareStatement(deleteNext)) {
                        ps.setLong(1, queueId);
                        ps.executeUpdate();
                    }

                    LocalDate dueDate = LocalDate.now().plusDays(7);

                    try (PreparedStatement ps = con.prepareStatement(updateBook)) {

                        ps.setBoolean(1, false);
                        ps.setString(2, nextStudent);
                        ps.setDate(3, Date.valueOf(dueDate));
                        ps.setString(4, bookId);

                        ps.executeUpdate();
                    }

                    con.commit();

                    loadBooksFromDatabase();

                    return "Book returned and automatically assigned to next waitlisted student: "
                        + nextStudent;

                } else {

                    try (PreparedStatement ps = con.prepareStatement(updateBook)) {

                        ps.setBoolean(1, true);
                        ps.setNull(2, Types.VARCHAR);
                        ps.setNull(3, Types.DATE);
                        ps.setString(4, bookId);

                        ps.executeUpdate();
                    }

                    con.commit();

                    loadBooksFromDatabase();

                    return "Book returned and is now AVAILABLE OFFLINE.";
                }

            } catch (SQLException e) {
                con.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Book return failed: " + e.getMessage());
            return "Unable to return book. Please try again.";
        }
    }
}
