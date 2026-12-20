package com.bugtracker.bugflow.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bugtracker.bugflow.entity.Role;
import com.bugtracker.bugflow.enums.RoleName;
import com.bugtracker.bugflow.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:bugflow-security;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.flyway.enabled=false",
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@AutoConfigureMockMvc
@Import(SecurityTestController.class)
class SecurityAuthorizationTest {
	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private RoleRepository roleRepository;
	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void ensureDeveloperRoleExists() {
		if (roleRepository.findByName(RoleName.DEVELOPER).isEmpty()) {
			Role developer = new Role();
			developer.setName(RoleName.DEVELOPER);
			roleRepository.save(developer);
		}
	}

	@Test
	void registrationLoginAndMeEndpointsWorkAndIgnoreRequestedPrivilege() throws Exception {
		String registration = """
				{"fullName":"API Developer","email":"api.developer@example.com",
				 "password":"long-enough-password","role":"ADMIN"}
				""";
		MvcResult registrationResult = mockMvc.perform(post("/api/auth/register")
						.contentType("application/json")
						.content(registration))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.user.roles[0]").value("DEVELOPER"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist())
				.andReturn();
		String registrationToken = objectMapper.readTree(registrationResult.getResponse().getContentAsString())
				.get("accessToken").asString();

		mockMvc.perform(post("/api/auth/login")
						.contentType("application/json")
						.content("""
								{"email":"api.developer@example.com","password":"incorrect-password"}
								"""))
				.andExpect(status().isUnauthorized());

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.contentType("application/json")
						.content("""
								{"email":"API.DEVELOPER@example.com","password":"long-enough-password"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andReturn();
		String loginToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
				.get("accessToken").asString();

		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + loginToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("api.developer@example.com"))
				.andExpect(content().string(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("password"))));

		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + registrationToken))
				.andExpect(status().isOk());
	}

	@Test
	void meEndpointRejectsUnauthenticatedRequests() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "DEVELOPER")
	void developerCannotAccessAdminOnlyMethod() throws Exception {
		mockMvc.perform(get("/api/test/security/admin"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void adminCanAccessAdminOnlyMethod() throws Exception {
		mockMvc.perform(get("/api/test/security/admin"))
				.andExpect(status().isOk());
	}
}
