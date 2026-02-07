package org.example.stylehub.contact;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ContactMessageService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ContactMessageService.class);
    private static final DateTimeFormatter TICKET_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ContactMessageRepository contactMessageRepository;

    public ContactMessageService(ContactMessageRepository contactMessageRepository) {
        this.contactMessageRepository = contactMessageRepository;
    }

    public ContactMessageResponse storeMessage(ContactMessageRequest request) {
        LocalDateTime now = LocalDateTime.now();
        String ticketNumber = generateTicketNumber();
        ContactMessage entity = new ContactMessage(
                request.getFullName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getMessage(),
                ticketNumber,
                now
        );
        contactMessageRepository.save(entity);
        LOGGER.info("New contact message {} from {} ({})", ticketNumber, request.getFullName(), request.getEmail());
        return new ContactMessageResponse(
                ticketNumber,
                "Thanks for reaching out. Our stylists will respond within 24 hours.",
                now
        );
    }

    public java.util.List<ContactMessageSummary> fetchRecentMessages() {
        return contactMessageRepository.findRecentMessages().stream()
                .map(ContactMessageSummary::new)
                .toList();
    }

    public void deleteMessage(Long id) {
        if (!contactMessageRepository.existsById(id)) {
            throw new IllegalArgumentException("Message not found.");
        }
        contactMessageRepository.deleteById(id);
    }

    private String generateTicketNumber() {
        return "MSG-" + LocalDateTime.now().format(TICKET_FORMAT) + "-" + ((int) (Math.random() * 900) + 100);
    }

    public record ContactMessageSummary(
            Long id,
            String ticketNumber,
            String fullName,
            String email,
            String phoneNumber,
            String message,
            LocalDateTime createdAt
    ) {
        public ContactMessageSummary(ContactMessage entity) {
            this(
                    entity.getId(),
                    entity.getTicketNumber(),
                    entity.getFullName(),
                    entity.getEmail(),
                    entity.getPhoneNumber(),
                    entity.getMessage(),
                    entity.getCreatedAt()
            );
        }
    }
}


