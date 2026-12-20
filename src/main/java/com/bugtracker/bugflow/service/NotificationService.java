package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.ApiDtos.NotificationView;
import com.bugtracker.bugflow.entity.Notification;
import com.bugtracker.bugflow.entity.Project;
import com.bugtracker.bugflow.entity.Ticket;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.NotificationType;
import com.bugtracker.bugflow.repository.NotificationRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {
	private final NotificationRepository notifications;
	private final SimpMessagingTemplate messaging;

	public NotificationService(NotificationRepository notifications, SimpMessagingTemplate messaging) {
		this.notifications = notifications;
		this.messaging = messaging;
	}

	@Transactional
	public Notification create(User recipient, NotificationType type, String message, Ticket ticket, Project project) {
		Notification notification = new Notification();
		notification.setRecipient(recipient);
		notification.setType(type);
		notification.setMessage(message);
		notification.setTicket(ticket);
		notification.setProject(project);
		Notification saved = notifications.save(notification);
		messaging.convertAndSendToUser(recipient.getEmail(), "/queue/notifications", view(saved));
		return saved;
	}

	@Transactional(readOnly = true)
	public Page<NotificationView> list(String email, Pageable pageable) {
		return notifications.findByRecipientEmailOrderByCreatedAtDesc(email, pageable).map(this::view);
	}

	@Transactional(readOnly = true)
	public long unreadCount(String email) {
		return notifications.countByRecipientEmailAndReadAtIsNull(email);
	}

	@Transactional
	public NotificationView markRead(UUID id, String email) {
		Notification notification = notifications.findByIdAndRecipientEmail(id, email)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
		if (notification.getReadAt() == null) {
			notification.setReadAt(Instant.now());
		}
		return view(notification);
	}

	@Transactional
	public long markAllRead(String email) {
		java.util.List<Notification> unread = notifications.findByRecipientEmailAndReadAtIsNull(email);
		Instant now = Instant.now();
		unread.forEach(notification -> notification.setReadAt(now));
		notifications.saveAll(unread);
		return unread.size();
	}

	private NotificationView view(Notification notification) {
		return new NotificationView(notification.getId(), notification.getType().name(), notification.getMessage(),
				notification.getTicket() == null ? null : notification.getTicket().getId(),
				notification.getProject() == null ? null : notification.getProject().getId(),
				notification.getReadAt(), notification.getCreatedAt());
	}
}
