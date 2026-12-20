package com.bugtracker.bugflow.controller;

import com.bugtracker.bugflow.dto.ApiDtos.NotificationView;
import com.bugtracker.bugflow.service.NotificationService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
	private final NotificationService notifications;

	public NotificationController(NotificationService notifications) {
		this.notifications = notifications;
	}

	@GetMapping
	public Page<NotificationView> list(Authentication authentication,
			@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
		return notifications.list(authentication.getName(), pageable);
	}

	@GetMapping("/unread-count")
	public java.util.Map<String, Long> unreadCount(Authentication authentication) {
		return java.util.Map.of("count", notifications.unreadCount(authentication.getName()));
	}

	@PatchMapping("/{id}/read")
	public NotificationView markRead(@PathVariable UUID id, Authentication authentication) {
		return notifications.markRead(id, authentication.getName());
	}

	@PatchMapping("/read-all")
	public java.util.Map<String, Long> markAllRead(Authentication authentication) {
		return java.util.Map.of("count", notifications.markAllRead(authentication.getName()));
	}
}
