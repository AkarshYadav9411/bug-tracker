package com.bugtracker.bugflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bugtracker.bugflow.dto.LoginRequest;
import com.bugtracker.bugflow.dto.RegisterRequest;
import com.bugtracker.bugflow.entity.Role;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.RoleRepository;
import com.bugtracker.bugflow.repository.UserRepository;
import com.bugtracker.bugflow.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
	@Mock
	private UserRepository userRepository;
	@Mock
	private RoleRepository roleRepository;
	@Mock
	private PasswordEncoder passwordEncoder;
	@Mock
	private AuthenticationManager authenticationManager;
	@Mock
	private JwtService jwtService;

	private AuthService authService;
	private Role developerRole;

	@BeforeEach
	void setUp() {
		authService = new AuthService(userRepository, roleRepository, passwordEncoder,
				authenticationManager, jwtService);
		developerRole = new Role();
		developerRole.setName(RoleName.DEVELOPER);
	}

	@Test
	void registrationAlwaysAssignsDeveloperAndStoresEncodedPassword() {
		when(userRepository.existsByEmail("dev@example.com")).thenReturn(false);
		when(roleRepository.findByName(RoleName.DEVELOPER)).thenReturn(Optional.of(developerRole));
		when(passwordEncoder.encode("long-enough-password")).thenReturn("$2a$encoded");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User user = invocation.getArgument(0);
			user.setId(java.util.UUID.randomUUID());
			return user;
		});
		when(jwtService.generateToken(any())).thenReturn("signed.jwt.token");
		when(jwtService.getExpirationSeconds()).thenReturn(900L);

		var response = authService.register(new RegisterRequest(
				"  Developer Name  ", "DEV@Example.com", "long-enough-password"));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User persistedUser = userCaptor.getValue();
		assertEquals("dev@example.com", persistedUser.getEmail());
		assertEquals("Developer Name", persistedUser.getFullName());
		assertEquals("$2a$encoded", persistedUser.getPasswordHash());
		assertEquals(java.util.Set.of(developerRole), persistedUser.getRoles());
		assertEquals(java.util.Set.of(RoleName.DEVELOPER), response.user().roles());
		verify(passwordEncoder).encode("long-enough-password");
	}

	@Test
	void loginPropagatesInvalidCredentials() {
		when(authenticationManager.authenticate(any()))
				.thenThrow(new BadCredentialsException("bad credentials"));

		assertThrows(BadCredentialsException.class,
				() -> authService.login(new LoginRequest("DEV@Example.com", "incorrect")));
	}
}
