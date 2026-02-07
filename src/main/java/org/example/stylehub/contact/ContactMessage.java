package org.example.stylehub.contact;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "contact_messages")
public class ContactMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 160)
    private String email;

    @Column(length = 40)
    private String phoneNumber;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(nullable = false, unique = true, length = 64)
    private String ticketNumber;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected ContactMessage() {
        // JPA
    }

    public ContactMessage(String fullName, String email, String phoneNumber, String message, String ticketNumber, LocalDateTime createdAt) {
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.message = message;
        this.ticketNumber = ticketNumber;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getMessage() {
        return message;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}


