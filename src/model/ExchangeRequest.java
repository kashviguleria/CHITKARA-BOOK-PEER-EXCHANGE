package model;

import java.time.LocalDate;

public class ExchangeRequest {
    private String requestId;
    private String bookId;
    private String requesterId;
    private String ownerId;
    private String status;
    private LocalDate requestDate;

    public ExchangeRequest(String requestId, String bookId, String requesterId, String ownerId) {
        this.requestId = requestId;
        this.bookId = bookId;
        this.requesterId = requesterId;
        this.ownerId = ownerId;
        this.status = "PENDING";
        this.requestDate = LocalDate.now();
    }

    public String getRequestId() { return requestId; }
    public String getBookId() { return bookId; }
    public String getRequesterId() { return requesterId; }
    public String getOwnerId() { return ownerId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getRequestDate() { return requestDate; }
}
