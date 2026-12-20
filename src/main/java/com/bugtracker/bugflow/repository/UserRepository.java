package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepository extends JpaRepository<User, UUID> {
	boolean existsByEmail(String email);

	Optional<User> findByEmail(String email);

	Page<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
			String fullName, String email, Pageable pageable);
}
