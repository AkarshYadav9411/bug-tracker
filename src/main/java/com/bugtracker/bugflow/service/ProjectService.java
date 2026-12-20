package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.ApiDtos.ProjectMemberRequest;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectMemberView;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectRequest;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectView;
import com.bugtracker.bugflow.entity.Project;
import com.bugtracker.bugflow.entity.ProjectMember;
import com.bugtracker.bugflow.entity.Role;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.ProjectStatus;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.ProjectMemberRepository;
import com.bugtracker.bugflow.repository.ProjectRepository;
import com.bugtracker.bugflow.repository.NotificationRepository;
import com.bugtracker.bugflow.repository.TicketRepository;
import com.bugtracker.bugflow.repository.UserRepository;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectService {
	private final ProjectRepository projects;
	private final ProjectMemberRepository members;
	private final UserRepository users;
	private final TicketRepository tickets;
	private final NotificationRepository notificationRepository;
	private final NotificationService notifications;

	public ProjectService(ProjectRepository projects, ProjectMemberRepository members, UserRepository users,
			TicketRepository tickets, NotificationRepository notificationRepository,
			NotificationService notifications) {
		this.projects = projects;
		this.members = members;
		this.users = users;
		this.tickets = tickets;
		this.notificationRepository = notificationRepository;
		this.notifications = notifications;
	}

	@Transactional(readOnly = true)
	public Page<ProjectView> list(String email, boolean admin, String search, Pageable pageable) {
		Page<Project> page;
		if (admin) {
			page = search == null || search.isBlank()
					? projects.findAll(pageable)
					: projects.findByNameContainingIgnoreCaseOrKeyContainingIgnoreCase(search, search, pageable);
		} else {
			Set<UUID> visible = members.findByUserId(userId(email)).stream()
					.map(member -> member.getProject().getId()).collect(java.util.stream.Collectors.toSet());
			projects.findByManagerEmail(email, Pageable.unpaged()).forEach(project -> visible.add(project.getId()));
			page = visible.isEmpty() ? Page.empty(pageable)
					: projects.findVisible(visible, search == null || search.isBlank() ? null : search.trim(), pageable);
		}
		return page.map(this::view);
	}

	@Transactional
	public ProjectView create(ProjectRequest request, String actorEmail, boolean admin) {
		if (projects.existsByKey(request.key().trim().toUpperCase(Locale.ROOT))) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Project key is already in use");
		}
		User manager = admin && request.managerId() != null
				? user(request.managerId()) : user(actorEmail);
		if (!admin && !hasRole(manager, RoleName.PROJECT_MANAGER)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only project managers can create projects");
		}
		if (!hasRole(manager, RoleName.PROJECT_MANAGER)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The assigned project lead must have the PROJECT_MANAGER role");
		}
		Project project = new Project();
		project.setKey(request.key().trim().toUpperCase(Locale.ROOT));
		project.setName(request.name().trim());
		project.setDescription(request.description());
		project.setStatus(request.status() == null ? ProjectStatus.PLANNING : request.status());
		project.setManager(manager);
		return view(projects.save(project));
	}

	@Transactional
	public ProjectView update(UUID id, ProjectRequest request, String actorEmail, boolean admin) {
		Project project = accessibleProject(id, actorEmail, admin);
		project.setName(request.name().trim());
		project.setDescription(request.description());
		if (request.status() != null) {
			project.setStatus(request.status());
		}
		if (admin && request.managerId() != null) {
			User manager = user(request.managerId());
			if (!hasRole(manager, RoleName.PROJECT_MANAGER)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The assigned project lead must have the PROJECT_MANAGER role");
			}
			project.setManager(manager);
		}
		return view(project);
	}

	@Transactional
	public void delete(UUID id, boolean admin) {
		if (!admin) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins can delete projects");
		}
		Project project = projects.findById(id).orElseThrow(() -> notFound("Project"));
		try {
			members.deleteByProjectId(id);
			notificationRepository.deleteByProjectId(id);
			projects.delete(project);
		} catch (org.springframework.dao.DataIntegrityViolationException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Project still has tickets or activity and cannot be deleted");
		}
	}

	@Transactional(readOnly = true)
	public ProjectView get(UUID id, String email, boolean admin) {
		return view(accessibleProject(id, email, admin));
	}

	@Transactional
	public ProjectMemberView addMember(UUID projectId, ProjectMemberRequest request, String email, boolean admin) {
		Project project = accessibleProject(projectId, email, admin);
		if (!admin && !project.getManager().getEmail().equals(email)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the project manager can change team members");
		}
		User member = user(request.userId());
		if (members.existsByProjectIdAndUserId(projectId, member.getId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already a project member");
		}
		ProjectMember saved = new ProjectMember();
		saved.setProject(project);
		saved.setUser(member);
		saved = members.save(saved);
		notifications.create(member, com.bugtracker.bugflow.enums.NotificationType.PROJECT_INVITATION,
				"You were added to project " + project.getKey(), null, project);
		return memberView(saved);
	}

	@Transactional
	public void removeMember(UUID projectId, UUID userId, String email, boolean admin) {
		Project project = accessibleProject(projectId, email, admin);
		if (!admin && !project.getManager().getEmail().equals(email)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the project manager can change team members");
		}
		members.deleteByProjectIdAndUserId(projectId, userId);
	}

	@Transactional(readOnly = true)
	public java.util.List<ProjectMemberView> team(UUID projectId, String email, boolean admin) {
		accessibleProject(projectId, email, admin);
		return members.findByProjectId(projectId).stream().map(this::memberView).toList();
	}

	@Transactional(readOnly = true)
	public Project accessibleProject(UUID id, String email, boolean admin) {
		Project project = projects.findById(id).orElseThrow(() -> notFound("Project"));
		if (!admin && !project.getManager().getEmail().equalsIgnoreCase(email)
				&& !members.existsByProjectIdAndUserEmail(id, email)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project");
		}
		return project;
	}

	private ProjectView view(Project project) {
		return new ProjectView(project.getId(), project.getKey(), project.getName(), project.getDescription(),
				project.getStatus(), project.getManager().getId(), project.getManager().getFullName(),
				members.countByProjectId(project.getId()) + 1, tickets.countByProjectId(project.getId()),
				project.getCreatedAt(), project.getUpdatedAt());
	}

	private ProjectMemberView memberView(ProjectMember member) {
		User user = member.getUser();
		return new ProjectMemberView(user.getId(), user.getFullName(), user.getEmail(),
				user.getRoles().stream().map(Role::getName).collect(java.util.stream.Collectors.toUnmodifiableSet()),
				member.getJoinedAt());
	}

	private User user(UUID id) {
		return users.findById(id).orElseThrow(() -> notFound("User"));
	}

	private User user(String email) {
		return users.findByEmail(email).orElseThrow(() -> notFound("User"));
	}

	private UUID userId(String email) {
		return user(email).getId();
	}

	private boolean hasRole(User user, RoleName role) {
		return user.getRoles().stream().anyMatch(value -> value.getName() == role);
	}

	private ResponseStatusException notFound(String entity) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, entity + " not found");
	}
}
