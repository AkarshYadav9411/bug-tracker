package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.ProjectMember;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {
	boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);

	boolean existsByProjectIdAndUserEmail(UUID projectId, String email);

	List<ProjectMember> findByProjectId(UUID projectId);

	List<ProjectMember> findByUserId(UUID userId);

	Optional<ProjectMember> findByProjectIdAndUserId(UUID projectId, UUID userId);

	void deleteByProjectIdAndUserId(UUID projectId, UUID userId);

	void deleteByProjectId(UUID projectId);

	long countByProjectId(UUID projectId);
}
