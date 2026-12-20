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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "attachments", indexes = @Index(name = "idx_attachments_ticket", columnList = "ticket_id"),
		uniqueConstraints = @UniqueConstraint(name = "uk_attachments_storage_key", columnNames = "storage_key"))
@Getter
@Setter
@NoArgsConstructor
public class Attachment {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ticket_id", nullable = false)
	private Ticket ticket;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "uploaded_by_id", nullable = false)
	private User uploadedBy;

	@Column(name = "file_name", nullable = false, length = 255)
	private String fileName;

	@Column(name = "storage_key", nullable = false, length = 512)
	private String storageKey;

	@Column(name = "content_type", nullable = false, length = 160)
	private String contentType;

	@Column(name = "file_size", nullable = false)
	private long fileSize;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
}
