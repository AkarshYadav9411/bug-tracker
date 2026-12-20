package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.Ticket;
import com.bugtracker.bugflow.enums.TicketPriority;
import com.bugtracker.bugflow.enums.TicketStatus;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
	@Query("""
			select t from Ticket t
			where (:projectId is null or t.project.id = :projectId)
			and (:status is null or t.status = :status)
			and (:priority is null or t.priority = :priority)
			and (:assigneeId is null or t.assignee.id = :assigneeId)
			and (:restrictAssignee = false or t.assignee.email = :currentEmail)
			and (:admin = true or t.project.id in :projectIds)
			and (:search is null or lower(t.title) like lower(concat('%', :search, '%'))
				or lower(t.key) like lower(concat('%', :search, '%')))
			""")
	Page<Ticket> search(@Param("projectId") UUID projectId,
			@Param("status") TicketStatus status,
			@Param("priority") TicketPriority priority,
			@Param("assigneeId") UUID assigneeId,
			@Param("search") String search,
			@Param("projectIds") java.util.Collection<UUID> projectIds,
			@Param("admin") boolean admin,
			@Param("restrictAssignee") boolean restrictAssignee,
			@Param("currentEmail") String currentEmail,
			Pageable pageable);

	Page<Ticket> findByProjectId(UUID projectId, Pageable pageable);

	Page<Ticket> findByAssigneeEmail(String email, Pageable pageable);

	List<Ticket> findByProjectId(UUID projectId);

	long countByStatus(TicketStatus status);

	long countByStatusNot(TicketStatus status);

	long countByPriorityIn(List<TicketPriority> priorities);

	long countByDueDateBeforeAndStatusNot(LocalDate date, TicketStatus status);

	long countByAssigneeEmailAndStatusNot(String email, TicketStatus status);

	long countByProjectId(UUID projectId);

	long countByProjectIdAndStatus(UUID projectId, TicketStatus status);

	long countByProjectIdIn(java.util.Collection<UUID> projectIds);

	long countByProjectIdInAndStatus(java.util.Collection<UUID> projectIds, TicketStatus status);

	long countByProjectIdInAndStatusNot(java.util.Collection<UUID> projectIds, TicketStatus status);

	long countByProjectIdInAndPriorityIn(java.util.Collection<UUID> projectIds, List<TicketPriority> priorities);

	long countByProjectIdInAndDueDateBeforeAndStatusNot(java.util.Collection<UUID> projectIds, LocalDate date, TicketStatus status);

	long countByProjectIdInAndAssigneeEmailAndStatusNot(java.util.Collection<UUID> projectIds, String email, TicketStatus status);

	long countByProjectIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
			java.util.Collection<UUID> projectIds, Instant from, Instant to);

	long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}
