package org.example.stylehub.contact;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    @Query("SELECT m FROM ContactMessage m ORDER BY m.createdAt DESC")
    List<ContactMessage> findRecentMessages();
}


