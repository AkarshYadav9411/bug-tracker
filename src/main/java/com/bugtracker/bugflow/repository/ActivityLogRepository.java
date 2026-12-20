package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.ActivityLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, UUID> {
	List<ActivityLog> findByTicketIdOrderByCreatedAtAsc(UUID ticketId);

	void deleteByTicketId(UUID ticketId);
}
