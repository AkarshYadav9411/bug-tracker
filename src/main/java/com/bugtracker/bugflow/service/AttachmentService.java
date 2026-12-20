package com.bugtracker.bugflow.service;

import com.bugtracker.bugflow.dto.ApiDtos.AttachmentView;
import com.bugtracker.bugflow.entity.Attachment;
import com.bugtracker.bugflow.entity.Ticket;
import com.bugtracker.bugflow.entity.User;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.AttachmentRepository;
import com.bugtracker.bugflow.repository.TicketRepository;
import com.bugtracker.bugflow.repository.UserRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AttachmentService {
	private static final Set<String> ALLOWED_TYPES = Set.of(
			"application/pdf", "image/png", "image/jpeg", "image/gif", "text/plain");
	private final AttachmentRepository attachments;
	private final TicketRepository tickets;
	private final UserRepository users;
	private final ProjectService projects;
	private final Path storageDirectory;

	public AttachmentService(AttachmentRepository attachments, TicketRepository tickets, UserRepository users,
			ProjectService projects, @Value("${app.attachments.directory:./uploads}") String directory) {
		this.attachments = attachments;
		this.tickets = tickets;
		this.users = users;
		this.projects = projects;
		this.storageDirectory = Path.of(directory).toAbsolutePath().normalize();
	}

	@Transactional
	public AttachmentView upload(UUID ticketId, MultipartFile file, String email, Set<RoleName> roles) {
		if (file == null || file.isEmpty() || file.getSize() > 10L * 1024 * 1024) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attachment must be between 1 byte and 10 MB");
		}
		String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(java.util.Locale.ROOT);
		if (!ALLOWED_TYPES.contains(type)) {
			throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File type is not allowed");
		}
		Ticket ticket = accessibleTicket(ticketId, email, roles);
		User user = users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
		String originalName = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
		String fileName = originalName.replace('\\', '/');
		fileName = fileName.substring(fileName.lastIndexOf('/') + 1).replaceAll("[\\r\\n\\p{Cntrl}]", "_");
		if (fileName.isBlank() || fileName.length() > 255) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file name");
		}
		String storageKey = UUID.randomUUID().toString();
		Path destination = storageDirectory.resolve(storageKey).normalize();
		if (!destination.startsWith(storageDirectory)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
		}
		try {
			Files.createDirectories(storageDirectory);
			file.transferTo(destination);
			Attachment attachment = new Attachment();
			attachment.setTicket(ticket);
			attachment.setUploadedBy(user);
			attachment.setFileName(fileName);
			attachment.setStorageKey(storageKey);
			attachment.setContentType(type);
			attachment.setFileSize(file.getSize());
			return view(attachments.save(attachment));
		} catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Attachment could not be stored", exception);
		}
	}

	@Transactional(readOnly = true)
	public java.util.List<AttachmentView> list(UUID ticketId, String email, Set<RoleName> roles) {
		accessibleTicket(ticketId, email, roles);
		return attachments.findByTicketIdOrderByCreatedAtAsc(ticketId).stream().map(this::view).toList();
	}

	@Transactional(readOnly = true)
	public Resource download(UUID ticketId, UUID id, String email, Set<RoleName> roles) {
		accessibleTicket(ticketId, email, roles);
		Attachment attachment = attachments.findByIdAndTicketId(id, ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));
		Path path = storageDirectory.resolve(attachment.getStorageKey()).normalize();
		if (!path.startsWith(storageDirectory)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found");
		}
		try {
			Resource resource = new UrlResource(path.toUri());
			if (!resource.exists() || !resource.isReadable()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment file is missing");
			}
			return resource;
		} catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Attachment could not be read", exception);
		}
	}

	@Transactional
	public void delete(UUID ticketId, UUID id, String email, Set<RoleName> roles) {
		accessibleTicket(ticketId, email, roles);
		Attachment attachment = attachments.findByIdAndTicketId(id, ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));
		if (!roles.contains(RoleName.ADMIN) && !attachment.getUploadedBy().getEmail().equalsIgnoreCase(email)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the uploader or an admin can delete this file");
		}
		Path path = storageDirectory.resolve(attachment.getStorageKey()).normalize();
		try {
			Files.deleteIfExists(path);
			attachments.delete(attachment);
		} catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Attachment could not be deleted", exception);
		}
	}

	private Ticket accessibleTicket(UUID ticketId, String email, Set<RoleName> roles) {
		Ticket ticket = tickets.findById(ticketId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
		projects.accessibleProject(ticket.getProject().getId(), email, roles.contains(RoleName.ADMIN));
		if (roles.contains(RoleName.DEVELOPER) && !roles.contains(RoleName.ADMIN)
				&& (ticket.getAssignee() == null || !ticket.getAssignee().getEmail().equalsIgnoreCase(email))) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this ticket");
		}
		return ticket;
	}

	private AttachmentView view(Attachment attachment) {
		return new AttachmentView(attachment.getId(), attachment.getFileName(), attachment.getContentType(),
				attachment.getFileSize(), attachment.getUploadedBy().getId(), attachment.getUploadedBy().getFullName(),
				attachment.getCreatedAt());
	}
}
