package com.bugtracker.bugflow.controller;

import com.bugtracker.bugflow.dto.ApiDtos.UserUpdateRequest;
import com.bugtracker.bugflow.dto.ApiDtos.UserView;
import com.bugtracker.bugflow.service.UserService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
	private final UserService users;

	public UserController(UserService users) {
		this.users = users;
	}

	@GetMapping("/me")
	public UserView current(Authentication authentication) {
		return users.getCurrent(authentication.getName());
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
	public Page<UserView> list(@RequestParam(required = false) String search,
			@PageableDefault(size = 50, sort = "fullName") Pageable pageable) {
		return users.list(search, pageable);
	}

	@PatchMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public UserView update(@PathVariable UUID id, @Valid @RequestBody UserUpdateRequest request) {
		return users.update(id, request);
	}
}
