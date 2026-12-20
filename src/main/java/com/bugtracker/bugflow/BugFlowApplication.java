package com.bugtracker.bugflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import com.bugtracker.bugflow.entity.Role;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.RoleRepository;

@SpringBootApplication
public class BugFlowApplication {

	public static void main(String[] args) {
		SpringApplication.run(BugFlowApplication.class, args);
	}

	@Bean
	CommandLineRunner seedRoles(RoleRepository roles) {
		return args -> {
			for (RoleName name : RoleName.values()) {
				if (roles.findByName(name).isEmpty()) {
					Role role = new Role();
					role.setName(name);
					roles.save(role);
				}
			}
		};
	}
}
