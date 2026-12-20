package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.AuthResponse;
import com.bugtracker.bugflow.dto.LoginRequest;
import com.bugtracker.bugflow.dto.RegisterRequest;
import com.bugtracker.bugflow.entity.Role;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.RoleRepository;
import com.bugtracker.bugflow.repository.UserRepository;
import com.bugtracker.bugflow.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;

	public AuthService(
			UserRepository userRepository,
			RoleRepository roleRepository,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			JwtService jwtService) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
	}

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		String email = normalizeEmail(request.email());
		validateBcryptPasswordLength(request.password());
		if (userRepository.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
		}

		Role developerRole = roleRepository.findByName(RoleName.DEVELOPER)
				.orElseThrow(() -> new IllegalStateException("Required DEVELOPER role is missing; apply database migrations"));
		User user = new User();
		user.setFullName(request.fullName().trim());
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setEnabled(true);
		user.getRoles().add(developerRole);
		User savedUser = userRepository.save(user);
		return createAuthResponse(savedUser);
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		validateBcryptPasswordLength(request.password());
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
		User user = userRepository.findByEmail(authentication.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
		return createAuthResponse(user);
	}

	@Transactional(readOnly = true)
	public AuthResponse.UserInfo currentUser(String email) {
		User user = userRepository.findByEmail(normalizeEmail(email))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authentication"));
		return toUserInfo(user);
	}

	private AuthResponse createAuthResponse(User user) {
		UserDetails principal = org.springframework.security.core.userdetails.User
				.withUsername(user.getEmail())
				.password(user.getPasswordHash())
				.authorities(user.getRoles().stream()
						.map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName().name()))
						.toList())
				.disabled(!user.isEnabled())
				.build();
		return new AuthResponse(jwtService.generateToken(principal), "Bearer",
				jwtService.getExpirationSeconds(), toUserInfo(user));
	}

	private AuthResponse.UserInfo toUserInfo(User user) {
		Set<RoleName> roles = user.getRoles().stream().map(Role::getName).collect(java.util.stream.Collectors.toUnmodifiableSet());
		return new AuthResponse.UserInfo(user.getId(), user.getFullName(), user.getEmail(), roles);
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private void validateBcryptPasswordLength(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
		}
	}
}
