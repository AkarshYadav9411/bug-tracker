package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.Project;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
	boolean existsByKey(String key);

	Page<Project> findByNameContainingIgnoreCaseOrKeyContainingIgnoreCase(String name, String key, Pageable pageable);

	Page<Project> findByManagerEmail(String email, Pageable pageable);

	Page<Project> findByIdIn(java.util.Collection<UUID> ids, Pageable pageable);

	@Query("""
			select p from Project p
			where p.id in :ids
			and (:search is null or lower(p.name) like lower(concat('%', :search, '%'))
				or lower(p.key) like lower(concat('%', :search, '%')))
			""")
	Page<Project> findVisible(@Param("ids") java.util.Collection<UUID> ids,
			@Param("search") String search, Pageable pageable);
}
