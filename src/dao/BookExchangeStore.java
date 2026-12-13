package dao;

import model.Book;
import model.ExchangeRequest;
import model.Student;
import java.time.LocalDate;
import java.util.*;

public class BookExchangeStore {
    public static final Map<String, Student> students = new HashMap<>();
    public static final Map<String, Book> books = new LinkedHashMap<>();
    public static final List<ExchangeRequest> requests = new ArrayList<>();

    static {
        students.put("2410990101", new Student("2410990101", "Aarav Sharma", "aarav@chitkara.edu.in", "pass123", "CSE"));
        students.put("2410990102", new Student("2410990102", "Rohan Verma", "rohan@chitkara.edu.in", "pass123", "CSE"));
        students.put("2410990205", new Student("2410990205", "Sneha Gupta", "sneha@chitkara.edu.in", "pass123", "ECE"));

        Book b1 = new Book("BK101", "Data Structures & Algorithms", "Narasimha Karumanchi", "DSA", "CSE", "2410990102",
                "Chapter 1: Recursion & Backtracking | Chapter 2: Linked Lists, Stacks & Queues | Chapter 3: Trees & Graphs.");
        books.put(b1.getBookId(), b1);

        Book b2 = new Book("BK102", "Operating System Concepts", "Abraham Silberschatz", "OS", "CSE", "2410990101",
                "Unit 1: Process Management & CPU Scheduling | Unit 2: Deadlocks & Synchronization | Unit 3: Virtual Memory.");
        b2.setAvailable(false);
        b2.setCurrentHolderId("2410990102");
        b2.setDueDate(LocalDate.now().plusDays(5));
        books.put(b2.getBookId(), b2);

        Book b3 = new Book("BK103", "Digital Electronics", "Morris Mano", "Digital Circuits", "ECE", "2410990205",
                "Module 1: Boolean Algebra & Logic Gates | Module 2: Combinational Circuits | Module 3: Flip-Flops & Counters.");
        books.put(b3.getBookId(), b3);

        Book b4 = new Book("BK104", "Database System Concepts", "Henry Korth", "DBMS", "CSE", "2410990205",
                "Section 1: ER Model & Relational Algebra | Section 2: SQL & Normalization | Section 3: Transactions & Concurrency.");
        books.put(b4.getBookId(), b4);
    }
}
