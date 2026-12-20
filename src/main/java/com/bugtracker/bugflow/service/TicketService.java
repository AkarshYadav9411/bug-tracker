package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.ApiDtos.ActivityView;
import com.bugtracker.bugflow.dto.ApiDtos.CommentRequest;
import com.bugtracker.bugflow.dto.ApiDtos.CommentView;
import com.bugtracker.bugflow.dto.ApiDtos.TicketRequest;
import com.bugtracker.bugflow.dto.ApiDtos.TicketView;
import com.bugtracker.bugflow.entity.ActivityLog;
import com.bugtracker.bugflow.entity.Comment;
import com.bugtracker.bugflow.entity.Project;
import com.bugtracker.bugflow.entity.ProjectMember;
import com.bugtracker.bugflow.entity.Ticket;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.NotificationType;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.enums.TicketPriority;
import com.bugtracker.bugflow.enums.TicketStatus;
import com.bugtracker.bugflow.repository.ActivityLogRepository;
import com.bugtracker.bugflow.repository.AttachmentRepository;
import com.bugtracker.bugflow.repository.CommentRepository;
import com.bugtracker.bugflow.repository.NotificationRepository;
import com.bugtracker.bugflow.repository.ProjectMemberRepository;
import com.bugtracker.bugflow.repository.ProjectRepository;
import com.bugtracker.bugflow.repository.TicketRepository;
import com.bugtracker.bugflow.repository.UserRepository;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {
	private final TicketRepository tickets;
	private final ProjectRepository projects;
	private final ProjectMemberRepository members;
	private final UserRepository users;
	private final CommentRepository comments;
	private final ActivityLogRepository activity;
	private final AttachmentRepository attachments;
	private final NotificationRepository notificationsRepository;
	private final ProjectService projectService;
	private final NotificationService notifications;

	public TicketService(TicketRepository tickets, ProjectRepository projects, ProjectMemberRepository members,
			UserRepository users, CommentRepository comments, ActivityLogRepository activity,
			AttachmentRepository attachments, NotificationRepository notificationsRepository,
			ProjectService projectService, NotificationService notifications) {
		this.tickets = tickets;
		this.projects = projects;
		this.members = members;
		this.users = users;
		this.comments = comments;
		this.activity = activity;
		this.attachments = attachments;
		this.notificationsRepository = notificationsRepository;
		this.projectService = projectService;
		this.notifications = notifications;
	}

	@Transactional(readOnly = true)
	public Page<TicketView> list(String email, Set<RoleName> roles, UUID projectId, UUID assigneeId,
			TicketStatus status, TicketPriority priority, String search, Pageable pageable) {
		boolean admin = roles.contains(RoleName.ADMIN);
		User current = user(email);
		Set<UUID> accessibleProjectIds = admin ? projects.findAll().stream().map(Project::getId)
				.collect(java.util.stream.Collectors.toSet())
				: members.findByUserId(current.getId()).stream().map(member -> member.getProject().getId())
						.collect(java.util.stream.Collectors.toSet());
		projects.findByManagerEmail(email, Pageable.unpaged()).forEach(project -> accessibleProjectIds.add(project.getId()));
		Collection<UUID> visibleProjectIds = accessibleProjectIds;
		if (projectId != null) {
			projectService.accessibleProject(projectId, email, admin);
			visibleProjectIds = Set.of(projectId);
		}
		if (visibleProjectIds.isEmpty()) {
			return Page.empty(safePageable(pageable));
		}
		boolean developerOnly = roles.contains(RoleName.DEVELOPER) && !admin
				&& !roles.contains(RoleName.PROJECT_MANAGER);
		Page<Ticket> result = tickets.search(projectId, status, priority, assigneeId,
				search == null || search.isBlank() ? null : search.trim(),
				visibleProjectIds, true, developerOnly, email, safePageable(pageable));
		return result.map(this::view);
	}

	@Transactional(readOnly = true)
	public TicketView get(UUID id, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(id);
		projectService.accessibleProject(ticket.getProject().getId(), email, roles.contains(RoleName.ADMIN));
		if (roles.contains(RoleName.DEVELOPER) && !roles.contains(RoleName.ADMIN)
				&& (ticket.getAssignee() == null || !ticket.getAssignee().getEmail().equalsIgnoreCase(email))) {
			throw forbidden();
		}
		return view(ticket);
	}

	@Transactional
	public TicketView create(TicketRequest request, String email, Set<RoleName> roles) {
		boolean admin = roles.contains(RoleName.ADMIN);
		if (!admin && !roles.contains(RoleName.PROJECT_MANAGER)) {
			throw forbidden();
		}
		Project project = projectService.accessibleProject(request.projectId(), email, admin);
		if (!admin && !project.getManager().getEmail().equalsIgnoreCase(email)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the project manager can create tickets");
		}
		Ticket ticket = new Ticket();
		ticket.setProject(project);
		ticket.setKey(project.getKey() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
		ticket.setTitle(request.title().trim());
		ticket.setDescription(request.description());
		ticket.setCreatedBy(user(email));
		ticket.setPriority(request.priority() == null ? TicketPriority.MEDIUM : request.priority());
		ticket.setStatus(request.status() == null ? TicketStatus.TODO : request.status());
		ticket.setDueDate(request.dueDate());
		Ticket saved = tickets.save(ticket);
		if (request.assigneeId() != null) {
			assign(saved, user(request.assigneeId()), user(email));
			saved = tickets.save(saved);
		}
		log(saved, user(email), "TICKET_CREATED", null, saved.getTitle());
		return view(saved);
	}

	@Transactional
	public TicketView update(UUID id, TicketRequest request, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(id);
		boolean admin = roles.contains(RoleName.ADMIN);
		Project targetProject = projectService.accessibleProject(request.projectId(), email, admin);
		if (!admin && (!roles.contains(RoleName.PROJECT_MANAGER)
				|| !ticket.getProject().getManager().getEmail().equalsIgnoreCase(email))) {
			throw forbidden();
		}
		if (!targetProject.getId().equals(ticket.getProject().getId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Moving tickets between projects is not supported");
		}
		TicketPriority oldPriority = ticket.getPriority();
		TicketStatus oldStatus = ticket.getStatus();
		ticket.setTitle(request.title().trim());
		ticket.setDescription(request.description());
		ticket.setPriority(request.priority() == null ? ticket.getPriority() : request.priority());
		ticket.setStatus(request.status() == null ? ticket.getStatus() : request.status());
		ticket.setDueDate(request.dueDate());
		if (request.assigneeId() != null) {
			assign(ticket, user(request.assigneeId()), user(email));
		} else if (ticket.getAssignee() != null && request.assigneeId() == null) {
			// Null means unassigned on the full ticket update contract.
			ticket.setAssignee(null);
		}
		Ticket saved = tickets.save(ticket);
		if (oldPriority != saved.getPriority()) {
			log(saved, user(email), "PRIORITY_CHANGED", oldPriority.name(), saved.getPriority().name());
		}
		if (oldStatus != saved.getStatus()) {
			statusChanged(saved, user(email), oldStatus);
		}
		return view(saved);
	}

	@Transactional
	public TicketView changeStatus(UUID id, TicketStatus status, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(id);
		boolean admin = roles.contains(RoleName.ADMIN);
		projectService.accessibleProject(ticket.getProject().getId(), email, admin);
		if (!admin && !roles.contains(RoleName.PROJECT_MANAGER)
				&& (ticket.getAssignee() == null || !ticket.getAssignee().getEmail().equalsIgnoreCase(email))) {
			throw forbidden();
		}
		TicketStatus previous = ticket.getStatus();
		if (previous != status) {
			ticket.setStatus(status);
			tickets.save(ticket);
			statusChanged(ticket, user(email), previous);
		}
		return view(ticket);
	}

	@Transactional
	public void delete(UUID id, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(id);
		boolean admin = roles.contains(RoleName.ADMIN);
		projectService.accessibleProject(ticket.getProject().getId(), email, admin);
		if (!admin && (!roles.contains(RoleName.PROJECT_MANAGER)
				|| !ticket.getProject().getManager().getEmail().equalsIgnoreCase(email))) {
			throw forbidden();
		}
		comments.deleteByTicketId(id);
		activity.deleteByTicketId(id);
		attachments.deleteByTicketId(id);
		notificationsRepository.deleteByTicketId(id);
		tickets.delete(ticket);
	}

	@Transactional(readOnly = true)
	public List<CommentView> comments(UUID ticketId, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(ticketId);
		projectService.accessibleProject(ticket.getProject().getId(), email, roles.contains(RoleName.ADMIN));
		return comments.findByTicketIdOrderByCreatedAtAsc(ticketId).stream().map(this::commentView).toList();
	}

	@Transactional
	public CommentView addComment(UUID ticketId, CommentRequest request, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(ticketId);
		projectService.accessibleProject(ticket.getProject().getId(), email, roles.contains(RoleName.ADMIN));
		User author = user(email);
		Comment comment = new Comment();
		comment.setTicket(ticket);
		comment.setAuthor(author);
		comment.setBody(request.body().trim());
		comment = comments.save(comment);
		log(ticket, author, "COMMENT_ADDED", null, "Comment added");
		if (ticket.getAssignee() != null && !ticket.getAssignee().getId().equals(author.getId())) {
			notifications.create(ticket.getAssignee(), NotificationType.NEW_COMMENT,
					author.getFullName() + " commented on " + ticket.getKey(), ticket, ticket.getProject());
		}
		return commentView(comment);
	}

	@Transactional
	public CommentView updateComment(UUID ticketId, UUID commentId, CommentRequest request, String email) {
		Ticket ticket = ticket(ticketId);
		projectService.accessibleProject(ticket.getProject().getId(), email, false);
		Comment comment = comments.findById(commentId)
				.filter(value -> value.getTicket().getId().equals(ticketId))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
		if (!comment.getAuthor().getEmail().equalsIgnoreCase(email)) {
			throw forbidden();
		}
		String previous = comment.getBody();
		comment.setBody(request.body().trim());
		comment = comments.save(comment);
		log(ticket, user(email), "COMMENT_EDITED", previous, comment.getBody());
		return commentView(comment);
	}

	@Transactional
	public void deleteComment(UUID ticketId, UUID commentId, String email) {
		Ticket ticket = ticket(ticketId);
		projectService.accessibleProject(ticket.getProject().getId(), email, false);
		Comment comment = comments.findById(commentId)
				.filter(value -> value.getTicket().getId().equals(ticketId))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
		if (!comment.getAuthor().getEmail().equalsIgnoreCase(email)) {
			throw forbidden();
		}
		comments.delete(comment);
		log(ticket, user(email), "COMMENT_DELETED", comment.getBody(), null);
	}

	@Transactional(readOnly = true)
	public List<ActivityView> activity(UUID ticketId, String email, Set<RoleName> roles) {
		Ticket ticket = ticket(ticketId);
		projectService.accessibleProject(ticket.getProject().getId(), email, roles.contains(RoleName.ADMIN));
		return activity.findByTicketIdOrderByCreatedAtAsc(ticketId).stream().map(this::activityView).toList();
	}

	private void assign(Ticket ticket, User assignee, User actor) {
		UUID projectId = ticket.getProject().getId();
		if (!ticket.getProject().getManager().getId().equals(assignee.getId())
				&& !members.existsByProjectIdAndUserId(projectId, assignee.getId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assignee must belong to this project");
		}
		User previous = ticket.getAssignee();
		ticket.setAssignee(assignee);
		if (previous == null || !previous.getId().equals(assignee.getId())) {
			log(ticket, actor, "ASSIGNEE_CHANGED",
					previous == null ? null : previous.getEmail(), assignee.getEmail());
			notifications.create(assignee, NotificationType.TICKET_ASSIGNED,
					"You were assigned " + ticket.getKey(), ticket, ticket.getProject());
		}
	}

	private void statusChanged(Ticket ticket, User actor, TicketStatus previous) {
		log(ticket, actor, "STATUS_CHANGED", previous.name(), ticket.getStatus().name());
		if (ticket.getAssignee() != null && !ticket.getAssignee().getId().equals(actor.getId())) {
			notifications.create(ticket.getAssignee(), NotificationType.TICKET_STATUS_CHANGED,
					ticket.getKey() + " moved to " + ticket.getStatus().name(), ticket, ticket.getProject());
		}
	}

	private void log(Ticket ticket, User actor, String action, String oldValue, String newValue) {
		ActivityLog log = new ActivityLog();
		log.setTicket(ticket);
		log.setActor(actor);
		log.setAction(action);
		log.setPreviousValue(oldValue);
		log.setNewValue(newValue);
		activity.save(log);
	}

	private TicketView view(Ticket ticket) {
		return new TicketView(ticket.getId(), ticket.getKey(), ticket.getTitle(), ticket.getDescription(),
				ticket.getProject().getId(), ticket.getProject().getKey(), ticket.getProject().getName(),
				ticket.getAssignee() == null ? null : ticket.getAssignee().getId(),
				ticket.getAssignee() == null ? null : ticket.getAssignee().getFullName(),
				ticket.getCreatedBy().getId(), ticket.getCreatedBy().getFullName(), ticket.getPriority(),
				ticket.getStatus(), ticket.getDueDate(), ticket.getCreatedAt(), ticket.getUpdatedAt());
	}

	private CommentView commentView(Comment comment) {
		return new CommentView(comment.getId(), comment.getTicket().getId(), comment.getAuthor().getId(),
				comment.getAuthor().getFullName(), comment.getBody(), comment.getCreatedAt(), comment.getUpdatedAt());
	}

	private ActivityView activityView(ActivityLog entry) {
		return new ActivityView(entry.getId(), entry.getActor().getId(), entry.getActor().getFullName(),
				entry.getAction(), entry.getPreviousValue(), entry.getNewValue(), entry.getCreatedAt());
	}

	private PageRequest safePageable(Pageable pageable) {
		int page = Math.max(0, pageable.getPageNumber());
		int size = Math.min(Math.max(1, pageable.getPageSize()), 100);
		String sort = pageable.getSort().stream().findFirst().map(Sort.Order::getProperty).orElse("updatedAt");
		Set<String> allowed = Set.of("createdAt", "updatedAt", "title", "priority", "status", "dueDate");
		Sort.Direction direction = pageable.getSort().stream().findFirst().map(Sort.Order::getDirection)
				.orElse(Sort.Direction.DESC);
		return PageRequest.of(page, size, Sort.by(direction, allowed.contains(sort) ? sort : "updatedAt"));
	}

	private Ticket ticket(UUID id) {
		return tickets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
	}

	private User user(String email) {
		return users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
	}

	private User user(UUID id) {
		return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
	}

	private ResponseStatusException forbidden() {
		return new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to change this ticket");
	}
}
