package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
	Page<Notification> findByRecipientEmailOrderByCreatedAtDesc(String email, Pageable pageable);

	List<Notification> findTop20ByRecipientEmailOrderByCreatedAtDesc(String email);

	long countByRecipientEmailAndReadAtIsNull(String email);

	java.util.Optional<Notification> findByIdAndRecipientEmail(UUID id, String email);

	List<Notification> findByRecipientEmailAndReadAtIsNull(String email);

	void deleteByTicketId(UUID ticketId);

	void deleteByProjectId(UUID projectId);
}
