package com.bugtracker.bugflow.controller;

import com.bugtracker.bugflow.dto.ApiDtos.ProjectMemberRequest;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectMemberView;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectRequest;
import com.bugtracker.bugflow.dto.ApiDtos.ProjectView;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.service.ProjectService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
	private final ProjectService projects;

	public ProjectController(ProjectService projects) {
		this.projects = projects;
	}

	@GetMapping
	public Page<ProjectView> list(@RequestParam(required = false) String search,
			@PageableDefault(size = 20, sort = "updatedAt") Pageable pageable, Authentication auth) {
		return projects.list(auth.getName(), hasRole(auth, RoleName.ADMIN), search, pageable);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ProjectView create(@Valid @RequestBody ProjectRequest request, Authentication auth) {
		return projects.create(request, auth.getName(), hasRole(auth, RoleName.ADMIN));
	}

	@GetMapping("/{id}")
	public ProjectView get(@PathVariable UUID id, Authentication auth) {
		return projects.get(id, auth.getName(), hasRole(auth, RoleName.ADMIN));
	}

	@PutMapping("/{id}")
	public ProjectView update(@PathVariable UUID id, @Valid @RequestBody ProjectRequest request, Authentication auth) {
		return projects.update(id, request, auth.getName(), hasRole(auth, RoleName.ADMIN));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable UUID id, Authentication auth) {
		projects.delete(id, hasRole(auth, RoleName.ADMIN));
	}

	@GetMapping("/{id}/team")
	public java.util.List<ProjectMemberView> team(@PathVariable UUID id, Authentication auth) {
		return projects.team(id, auth.getName(), hasRole(auth, RoleName.ADMIN));
	}

	@PostMapping("/{id}/team")
	@ResponseStatus(HttpStatus.CREATED)
	public ProjectMemberView addMember(@PathVariable UUID id, @Valid @RequestBody ProjectMemberRequest request,
			Authentication auth) {
		return projects.addMember(id, request, auth.getName(), hasRole(auth, RoleName.ADMIN));
	}

	@DeleteMapping("/{id}/team/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeMember(@PathVariable UUID id, @PathVariable UUID userId, Authentication auth) {
		projects.removeMember(id, userId, auth.getName(), hasRole(auth, RoleName.ADMIN));
	}

	private boolean hasRole(Authentication auth, RoleName role) {
		return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.anyMatch(value -> value.equals("ROLE_" + role.name()));
	}
}
