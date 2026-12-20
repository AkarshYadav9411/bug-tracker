package com.bugtracker.bugflow.controller;

import com.bugtracker.bugflow.dto.ApiDtos.AttachmentView;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.service.AttachmentService;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/tickets/{ticketId}/attachments")
public class AttachmentController {
	private final AttachmentService attachments;

	public AttachmentController(AttachmentService attachments) {
		this.attachments = attachments;
	}

	@GetMapping
	public java.util.List<AttachmentView> list(@PathVariable UUID ticketId, Authentication auth) {
		return attachments.list(ticketId, auth.getName(), roles(auth));
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public AttachmentView upload(@PathVariable UUID ticketId, @RequestParam("file") @NotNull MultipartFile file,
			Authentication auth) {
		return attachments.upload(ticketId, file, auth.getName(), roles(auth));
	}

	@GetMapping("/{id}")
	public ResponseEntity<Resource> download(@PathVariable UUID ticketId, @PathVariable UUID id, Authentication auth) {
		Resource resource = attachments.download(ticketId, id, auth.getName(), roles(auth));
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_OCTET_STREAM)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(resource.getFilename()).build().toString())
				.body(resource);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID ticketId, @PathVariable UUID id, Authentication auth) {
		attachments.delete(ticketId, id, auth.getName(), roles(auth));
		return ResponseEntity.noContent().build();
	}

	private Set<RoleName> roles(Authentication auth) {
		return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.filter(value -> value.startsWith("ROLE_")).map(value -> RoleName.valueOf(value.substring(5)))
				.collect(Collectors.toSet());
	}
}
