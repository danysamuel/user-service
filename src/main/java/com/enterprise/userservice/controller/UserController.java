package com.enterprise.userservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.enterprise.userservice.client.AuthServiceClient;
import com.enterprise.userservice.dto.AuthRequest;
import com.enterprise.userservice.dto.AuthResponse;
import com.enterprise.userservice.util.JwtUtil;
import com.enterprise.userservice.util.JwtUtil.TokenValidationResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/user")
public class UserController {

	// Inject server port for logging
	@Value("${server.port}")
	private String serverPort;

	private final AuthServiceClient authServiceClient;
	private final JwtUtil jwtUtil;

	private static final Logger logger = LoggerFactory.getLogger(UserController.class);

	public UserController(AuthServiceClient authServiceClient, JwtUtil jwtUtil) {
		this.authServiceClient = authServiceClient;
		this.jwtUtil = jwtUtil;
	}

	@GetMapping("/call-auth")
	public String callAuth() {
		logger.info("[callAuth] Request received on port: {}", serverPort);
		String response = authServiceClient.helloAuth();
		logger.info("[callAuth] Response from auth-service: {}", response);
		return response;
	}

	@PostMapping("/login")
	public AuthResponse login(@RequestBody AuthRequest request) {
		logger.info("[login] Request received on port: {} with username: {}", serverPort, request.getUsername());
		AuthResponse response = authServiceClient.login(request);
		logger.info("[login] Auth response: {}", response);
		return response;
	}

	@GetMapping("/hello")
	public ResponseEntity<?> helloWorld(@RequestHeader(value = "Authorization", required = false) String authHeader) {
		logger.info("[helloWorld] Request received on port: {}", serverPort);

		// Delegate JWT validation to JwtUtil
		TokenValidationResult result = jwtUtil.validateAndExtractFromHeader(authHeader);
		logger.info("[helloWorld] Token validation result: {}", result);
		if (!result.isValid()) {
			String errorMessage = result.getError();
			logger.warn("[helloWorld] {}", errorMessage);
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Error: " + errorMessage);

		}

		String username = result.getUsername();
		logger.info("[helloWorld] Token validated for user: {}", username);
		return ResponseEntity
				.ok("Hello World! Welcome, " + username + "! (from user-service on port " + serverPort + ")");
	}
}