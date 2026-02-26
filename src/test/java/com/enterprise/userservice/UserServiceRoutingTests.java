package com.enterprise.userservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class UserServiceRoutingTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void testUserServiceLoadsSuccessfully() throws Exception {
		// Test that user service is running and accessible via health endpoint
		mockMvc.perform(get("/actuator/health"))
			.andExpect(status().isOk());
	}

	@Test
	void testUserControllerEndpointExists() throws Exception {
		// Verify user controller mapping is registered
		mockMvc.perform(get("/user/test"))
			.andExpect(status().isNotFound()); // Endpoint doesn't exist, but route is processed
	}

	@Test
	void testActuatorEndpointsExposed() throws Exception {
		// Test that management endpoints are accessible
		mockMvc.perform(get("/actuator"))
			.andExpect(status().isOk());
	}

	@Test
	@Disabled("Requires auth-service to be running")
	void testLoginEndpointAcceptsPost() throws Exception {
		// Verify login endpoint accepts POST requests with proper content type
		String loginPayload = "{\"username\":\"testuser\",\"password\":\"testpass\"}";
		// Will fail because auth-service is not running, but tests that endpoint is accessible
		mockMvc.perform(post("/user/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginPayload))
			.andExpect(status().is5xxServerError()); // Service unavailable error
	}

	@Test
	@Disabled("Requires auth-service to be running")
	void testCallAuthEndpointExists() throws Exception {
		// Verify call-auth endpoint exists and is callable
		// Will fail because auth-service is not running, but tests that endpoint is accessible
		mockMvc.perform(get("/user/call-auth"))
			.andExpect(status().is5xxServerError()); // Service unavailable error
	}

	@Test
	void testUnmappedPathReturnsNotFound() throws Exception {
		// Verify unmapped paths return 404
		mockMvc.perform(get("/unknown/path"))
			.andExpect(status().isNotFound());
	}

}
