package model;

import java.time.LocalDate;
import java.util.LinkedList;
import java.util.Queue;

public class Book {
    private String bookId;
    private String title;
    private String author;
    private String subject;
    private String stream;
    private String ownerId;
    private boolean available;
    private String currentHolderId;
    private LocalDate dueDate;
    private String ebookContent;
    private Queue<String> waitlist = new LinkedList<>();

    public Book(String bookId, String title, String author, String subject, String stream, String ownerId, String ebookContent) {
        this.bookId = bookId;
        this.title = title;
        this.author = author;
        this.subject = subject;
        this.stream = stream;
        this.ownerId = ownerId;
        this.available = true;
        this.ebookContent = ebookContent;
    }

    public String getBookId() { return bookId; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getSubject() { return subject; }
    public String getStream() { return stream; }
    public String getOwnerId() { return ownerId; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public String getCurrentHolderId() { return currentHolderId; }
    public void setCurrentHolderId(String currentHolderId) { this.currentHolderId = currentHolderId; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getEbookContent() { return ebookContent; }
    public Queue<String> getWaitlist() { return waitlist; }
}
