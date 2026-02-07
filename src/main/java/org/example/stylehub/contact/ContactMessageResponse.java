package org.example.stylehub.contact;

import java.time.LocalDateTime;

public class ContactMessageResponse {

    private final String ticketNumber;
    private final String message;
    private final LocalDateTime submittedAt;

    public ContactMessageResponse(String ticketNumber, String message, LocalDateTime submittedAt) {
        this.ticketNumber = ticketNumber;
        this.message = message;
        this.submittedAt = submittedAt;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
}


