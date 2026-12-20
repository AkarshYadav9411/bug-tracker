package com.bugtracker.bugflow.security;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test/security")
public class SecurityTestController {

	@GetMapping("/admin")
	@PreAuthorize("hasRole('ADMIN')")
	public String adminOnly() {
		return "admin";
	}
}
