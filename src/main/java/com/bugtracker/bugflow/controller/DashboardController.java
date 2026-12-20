package com.bugtracker.bugflow.controller;

import com.bugtracker.bugflow.dto.ApiDtos.DashboardView;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.service.DashboardService;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
	private final DashboardService dashboard;

	public DashboardController(DashboardService dashboard) {
		this.dashboard = dashboard;
	}

	@GetMapping
	public DashboardView get(Authentication authentication) {
		Set<RoleName> roles = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority).filter(value -> value.startsWith("ROLE_"))
				.map(value -> RoleName.valueOf(value.substring(5))).collect(Collectors.toSet());
		return dashboard.get(authentication.getName(), roles);
	}
}
