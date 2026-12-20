package com.bugtracker.bugflow.entity;

import com.bugtracker.bugflow.enums.TicketPriority;
import com.bugtracker.bugflow.enums.TicketStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "tickets", indexes = {
		@Index(name = "idx_tickets_project_status", columnList = "project_id, status"),
		@Index(name = "idx_tickets_assignee_status", columnList = "assignee_id, status"),
		@Index(name = "idx_tickets_priority", columnList = "priority"),
		@Index(name = "idx_tickets_due_date", columnList = "due_date")
}, uniqueConstraints = @UniqueConstraint(name = "uk_tickets_key", columnNames = "ticket_key"))
@Getter
@Setter
@NoArgsConstructor
public class Ticket {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "ticket_key", nullable = false, length = 32)
	private String key;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(columnDefinition = "text")
	private String description;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private Project project;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assignee_id")
	private User assignee;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_id", nullable = false)
	private User createdBy;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private TicketPriority priority = TicketPriority.MEDIUM;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private TicketStatus status = TicketStatus.TODO;

	@Column(name = "due_date")
	private LocalDate dueDate;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;
}
