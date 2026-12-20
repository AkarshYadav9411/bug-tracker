package com.bugtracker.bugflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "activity_logs", indexes = @Index(name = "idx_activity_logs_ticket_created", columnList = "ticket_id, created_at"))
@Getter
@Setter
@NoArgsConstructor
public class ActivityLog {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ticket_id", nullable = false)
	private Ticket ticket;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "actor_id", nullable = false)
	private User actor;

	@Column(nullable = false, length = 48)
	private String action;

	@Column(name = "previous_value", columnDefinition = "text")
	private String previousValue;

	@Column(name = "new_value", columnDefinition = "text")
	private String newValue;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
}
