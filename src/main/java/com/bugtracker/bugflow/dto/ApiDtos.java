package com.bugtracker.bugflow.dto;

import com.bugtracker.bugflow.enums.ProjectStatus;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.enums.TicketPriority;
import com.bugtracker.bugflow.enums.TicketStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public final class ApiDtos {
	private ApiDtos() {
	}

	public record ProjectRequest(
			@NotBlank @Size(max = 20) String key,
			@NotBlank @Size(max = 160) String name,
			@Size(max = 10000) String description,
			ProjectStatus status,
			UUID managerId) {
	}

	public record ProjectMemberRequest(@NotNull UUID userId) {
	}

	public record ProjectMemberView(UUID id, String fullName, String email, Set<RoleName> roles, Instant joinedAt) {
	}

	public record ProjectView(UUID id, String key, String name, String description, ProjectStatus status,
			UUID managerId, String managerName, long memberCount, long ticketCount, Instant createdAt, Instant updatedAt) {
	}

	public record TicketRequest(
			@NotBlank @Size(max = 200) String title,
			@Size(max = 10000) String description,
			@NotNull UUID projectId,
			UUID assigneeId,
			TicketPriority priority,
			TicketStatus status,
			LocalDate dueDate) {
	}

	public record TicketStatusRequest(@NotNull TicketStatus status) {
	}

	public record TicketView(UUID id, String key, String title, String description, UUID projectId,
			String projectKey, String projectName, UUID assigneeId, String assigneeName,
			UUID createdById, String createdByName, TicketPriority priority, TicketStatus status,
			LocalDate dueDate, Instant createdAt, Instant updatedAt) {
	}

	public record CommentRequest(@NotBlank @Size(max = 10000) String body) {
	}

	public record CommentView(UUID id, UUID ticketId, UUID authorId, String authorName, String body,
			Instant createdAt, Instant updatedAt) {
	}

	public record ActivityView(UUID id, UUID actorId, String actorName, String action,
			String previousValue, String newValue, Instant createdAt) {
	}

	public record NotificationView(UUID id, String type, String message, UUID ticketId,
			UUID projectId, Instant readAt, Instant createdAt) {
	}

	public record DashboardView(long totalProjects, long totalTickets, long openTickets,
			long completedTickets, long highPriorityTickets, long overdueTickets, long assignedToMe,
			java.util.Map<String, Long> ticketsByStatus, java.util.Map<String, Long> ticketsByPriority,
			java.util.List<ProjectProgress> projectProgress, java.util.List<MonthlyTrend> monthlyTrends) {
	}

	public record ProjectProgress(UUID projectId, String projectName, long total, long completed) {
	}

	public record MonthlyTrend(String month, long tickets) {
	}

	public record UserView(UUID id, String fullName, String email, boolean enabled,
			Set<RoleName> roles, Instant createdAt) {
	}

	public record UserUpdateRequest(@NotNull Set<RoleName> roles, Boolean enabled) {
	}

	public record AttachmentView(UUID id, String fileName, String contentType, long fileSize,
			UUID uploadedById, String uploadedBy, Instant createdAt) {
	}
}
