package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.ApiDtos.UserUpdateRequest;
import com.bugtracker.bugflow.dto.ApiDtos.UserView;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.RoleRepository;
import com.bugtracker.bugflow.repository.UserRepository;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {
	private final UserRepository users;
	private final RoleRepository roles;

	public UserService(UserRepository users, RoleRepository roles) {
		this.users = users;
		this.roles = roles;
	}

	@Transactional(readOnly = true)
	public Page<UserView> list(String search, Pageable pageable) {
		Page<User> page = search == null || search.isBlank() ? users.findAll(pageable)
				: users.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(search, search, pageable);
		return page.map(this::view);
	}

	@Transactional(readOnly = true)
	public UserView getCurrent(String email) {
		return users.findByEmail(email).map(this::view)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
	}

	@Transactional
	public UserView update(UUID id, UserUpdateRequest request) {
		User user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		if (request.roles() != null) {
			var resolvedRoles = request.roles().stream().map(role -> roles.findByName(role)
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
							"Required role is missing from the database: " + role)))
					.collect(Collectors.toSet());
			user.setRoles(resolvedRoles);
		}
		if (request.enabled() != null) {
			user.setEnabled(request.enabled());
		}
		return view(users.save(user));
	}

	private UserView view(User user) {
		Set<RoleName> userRoles = user.getRoles().stream().map(role -> role.getName())
				.collect(Collectors.toUnmodifiableSet());
		return new UserView(user.getId(), user.getFullName(), user.getEmail(), user.isEnabled(),
				userRoles, user.getCreatedAt());
	}
}
