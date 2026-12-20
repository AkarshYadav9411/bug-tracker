package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.Comment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, UUID> {
	List<Comment> findByTicketIdOrderByCreatedAtAsc(UUID ticketId);

	void deleteByTicketId(UUID ticketId);
}
