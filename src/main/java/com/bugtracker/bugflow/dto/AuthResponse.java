package com.bugtracker.bugflow.dto;

import com.bugtracker.bugflow.enums.RoleName;
import java.util.Set;
import java.util.UUID;

public record AuthResponse(
		String accessToken,
		String tokenType,
		long expiresIn,
		UserInfo user) {

	public record UserInfo(UUID id, String fullName, String email, Set<RoleName> roles) {
	}
}
