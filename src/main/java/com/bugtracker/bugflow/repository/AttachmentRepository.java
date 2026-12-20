package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.Attachment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {
	List<Attachment> findByTicketIdOrderByCreatedAtAsc(UUID ticketId);

	Optional<Attachment> findByIdAndTicketId(UUID id, UUID ticketId);

	void deleteByTicketId(UUID ticketId);
}
