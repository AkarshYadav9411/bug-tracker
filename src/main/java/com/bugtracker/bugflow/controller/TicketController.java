package com.bugtracker.bugflow.controller;

import com.bugtracker.bugflow.dto.ApiDtos.ActivityView;
import com.bugtracker.bugflow.dto.ApiDtos.CommentRequest;
import com.bugtracker.bugflow.dto.ApiDtos.CommentView;
import com.bugtracker.bugflow.dto.ApiDtos.TicketRequest;
import com.bugtracker.bugflow.dto.ApiDtos.TicketStatusRequest;
import com.bugtracker.bugflow.dto.ApiDtos.TicketView;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.enums.TicketPriority;
import com.bugtracker.bugflow.enums.TicketStatus;
import com.bugtracker.bugflow.service.TicketService;
import jakarta.validation.Valid;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
	private final TicketService tickets;

	public TicketController(TicketService tickets) {
		this.tickets = tickets;
	}

	@GetMapping
	public Page<TicketView> list(
			@RequestParam(required = false) UUID projectId,
			@RequestParam(required = false) UUID assigneeId,
			@RequestParam(required = false) TicketStatus status,
			@RequestParam(required = false) TicketPriority priority,
			@RequestParam(required = false) String search,
			@PageableDefault(size = 25, sort = "updatedAt") Pageable pageable,
			Authentication auth) {
		return tickets.list(auth.getName(), roles(auth), projectId, assigneeId, status, priority, search, pageable);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TicketView create(@Valid @RequestBody TicketRequest request, Authentication auth) {
		return tickets.create(request, auth.getName(), roles(auth));
	}

	@GetMapping("/{id}")
	public TicketView get(@PathVariable UUID id, Authentication auth) {
		return tickets.get(id, auth.getName(), roles(auth));
	}

	@PutMapping("/{id}")
	public TicketView update(@PathVariable UUID id, @Valid @RequestBody TicketRequest request, Authentication auth) {
		return tickets.update(id, request, auth.getName(), roles(auth));
	}

	@PatchMapping("/{id}/status")
	public TicketView changeStatus(@PathVariable UUID id, @Valid @RequestBody TicketStatusRequest request,
			Authentication auth) {
		return tickets.changeStatus(id, request.status(), auth.getName(), roles(auth));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable UUID id, Authentication auth) {
		tickets.delete(id, auth.getName(), roles(auth));
	}

	@GetMapping("/{id}/comments")
	public java.util.List<CommentView> comments(@PathVariable UUID id, Authentication auth) {
		return tickets.comments(id, auth.getName(), roles(auth));
	}

	@PostMapping("/{id}/comments")
	@ResponseStatus(HttpStatus.CREATED)
	public CommentView addComment(@PathVariable UUID id, @Valid @RequestBody CommentRequest request,
			Authentication auth) {
		return tickets.addComment(id, request, auth.getName(), roles(auth));
	}

	@PutMapping("/{id}/comments/{commentId}")
	public CommentView updateComment(@PathVariable UUID id, @PathVariable UUID commentId,
			@Valid @RequestBody CommentRequest request, Authentication auth) {
		return tickets.updateComment(id, commentId, request, auth.getName());
	}

	@DeleteMapping("/{id}/comments/{commentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteComment(@PathVariable UUID id, @PathVariable UUID commentId, Authentication auth) {
		tickets.deleteComment(id, commentId, auth.getName());
	}

	@GetMapping("/{id}/activity")
	public java.util.List<ActivityView> activity(@PathVariable UUID id, Authentication auth) {
		return tickets.activity(id, auth.getName(), roles(auth));
	}

	private Set<RoleName> roles(Authentication auth) {
		return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.filter(value -> value.startsWith("ROLE_")).map(value -> RoleName.valueOf(value.substring(5)))
				.collect(Collectors.toUnmodifiableSet());
	}
}
