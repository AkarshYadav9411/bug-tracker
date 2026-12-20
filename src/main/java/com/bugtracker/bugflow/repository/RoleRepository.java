package com.bugtracker.bugflow.repository;

import com.bugtracker.bugflow.entity.Role;
import com.bugtracker.bugflow.enums.RoleName;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, UUID> {
	Optional<Role> findByName(RoleName name);
}
