package com.enterprise.userservice.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

import com.enterprise.userservice.client.AuthServiceClient;
import com.enterprise.userservice.dto.AuthRequest;
import com.enterprise.userservice.dto.AuthResponse;
import com.enterprise.userservice.util.JwtUtil;
import com.enterprise.userservice.util.JwtUtil.TokenValidationResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Test class for UserController
 * Tests all endpoints: /call-auth, /login, and /hello (with JWT validation)
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("UserController Tests")
class UserControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Mock
    private AuthServiceClient authServiceClient;

    @Mock
    private JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String VALID_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsImlhdCI6MTcwOTk0OTcwOCwiZXhwIjoxNzEwMDM2MTA4fQ.test";
    private static final String INVALID_TOKEN = "invalid.token.here";
    private static final String AUTH_HEADER_VALID = "Bearer " + VALID_TOKEN;
    private static final String AUTH_HEADER_INVALID = "Bearer " + INVALID_TOKEN;

    @BeforeEach
    void setUp() {
        // Initialize mocks using MockitoAnnotations
        MockitoAnnotations.openMocks(this);
        // Reset mocks before each test
        reset(authServiceClient, jwtUtil);
    }

    // ==================== /call-auth Tests ====================

    @Test
    @DisplayName("GET /user/call-auth - Success")
    void testCallAuthSuccess() throws Exception {
        // Arrange
        String expectedResponse = "Hello from Auth Service on port 8081";
        when(authServiceClient.helloAuth()).thenReturn(expectedResponse);

        // Act & Assert
        mockMvc.perform(get("/user/call-auth"))
                .andExpect(status().isOk())
                .andExpect(content().string(expectedResponse));

        verify(authServiceClient, times(1)).helloAuth();
    }

    @Test
    @DisplayName("GET /user/call-auth - Multiple Calls")
    void testCallAuthMultipleCalls() throws Exception {
        // Arrange
        String expectedResponse = "Hello from Auth Service on port 8081";
        when(authServiceClient.helloAuth()).thenReturn(expectedResponse);

        // Act & Assert - Call multiple times
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/user/call-auth"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(expectedResponse));
        }

        verify(authServiceClient, times(3)).helloAuth();
    }

    // ==================== /login Tests ====================

    @Test
    @DisplayName("POST /user/login - Success with Valid Credentials")
    void testLoginSuccess() throws Exception {
        // Arrange
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("password");

        AuthResponse response = new AuthResponse();
        response.setAuthenticated(true);
        response.setMessage("Login successful!");

        when(authServiceClient.login(request)).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.message").value("Login successful!"));

        verify(authServiceClient, times(1)).login(request);
    }

    @Test
    @DisplayName("POST /user/login - Failure with Invalid Credentials")
    void testLoginFailure() throws Exception {
        // Arrange
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("wrongpassword");

        AuthResponse response = new AuthResponse();
        response.setAuthenticated(false);
        response.setMessage("Invalid credentials");

        when(authServiceClient.login(request)).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.message").value("Invalid credentials"));

        verify(authServiceClient, times(1)).login(request);
    }

    @Test
    @DisplayName("POST /user/login - Missing Username")
    void testLoginMissingUsername() throws Exception {
        // Arrange
        AuthRequest request = new AuthRequest();
        request.setPassword("password");

        // Act & Assert
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /user/login - Missing Password")
    void testLoginMissingPassword() throws Exception {
        // Arrange
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");

        // Act & Assert
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    // ==================== /hello Tests ====================

    @Test
    @DisplayName("GET /user/hello - Success with Valid JWT Token")
    void testHelloSuccess() throws Exception {
        // Arrange
        TokenValidationResult validResult = TokenValidationResult.valid("admin", null);
        when(jwtUtil.validateAndExtractFromHeader(AUTH_HEADER_VALID))
                .thenReturn(validResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", AUTH_HEADER_VALID))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hello World!")))
                .andExpect(content().string(containsString("admin")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader(AUTH_HEADER_VALID);
    }

    @Test
    @DisplayName("GET /user/hello - Missing Authorization Header")
    void testHelloMissingAuthHeader() throws Exception {
        // Arrange
        TokenValidationResult missingResult = TokenValidationResult.missing("Authorization header is required");
        when(jwtUtil.validateAndExtractFromHeader(null))
                .thenReturn(missingResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Authorization header is required")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader(null);
    }

    @Test
    @DisplayName("GET /user/hello - Empty Authorization Header")
    void testHelloEmptyAuthHeader() throws Exception {
        // Arrange
        TokenValidationResult missingResult = TokenValidationResult.missing("Authorization header is required");
        when(jwtUtil.validateAndExtractFromHeader(""))
                .thenReturn(missingResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", ""))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Authorization header is required")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader("");
    }

    @Test
    @DisplayName("GET /user/hello - Invalid Token Format")
    void testHelloInvalidTokenFormat() throws Exception {
        // Arrange
        String invalidFormat = "InvalidFormat";
        TokenValidationResult invalidResult = TokenValidationResult.invalid("Invalid Authorization header format. Expected 'Bearer <token>'");
        when(jwtUtil.validateAndExtractFromHeader(invalidFormat))
                .thenReturn(invalidResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", invalidFormat))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Invalid Authorization header format")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader(invalidFormat);
    }

    @Test
    @DisplayName("GET /user/hello - Expired Token")
    void testHelloExpiredToken() throws Exception {
        // Arrange
        String expiredAuthHeader = "Bearer expired.token.here";
        TokenValidationResult expiredResult = TokenValidationResult.expired("JWT token has expired");
        when(jwtUtil.validateAndExtractFromHeader(expiredAuthHeader))
                .thenReturn(expiredResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", expiredAuthHeader))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("JWT token has expired")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader(expiredAuthHeader);
    }

    @Test
    @DisplayName("GET /user/hello - Invalid Token (Tampered)")
    void testHelloInvalidTokenTampered() throws Exception {
        // Arrange
        TokenValidationResult invalidResult = TokenValidationResult.invalid("Invalid token signature");
        when(jwtUtil.validateAndExtractFromHeader(AUTH_HEADER_INVALID))
                .thenReturn(invalidResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", AUTH_HEADER_INVALID))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Invalid token signature")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader(AUTH_HEADER_INVALID);
    }

    @Test
    @DisplayName("GET /user/hello - Revoked Token")
    void testHelloRevokedToken() throws Exception {
        // Arrange
        String revokedAuthHeader = "Bearer revoked.token.here";
        TokenValidationResult revokedResult = TokenValidationResult.revoked("Token has been revoked");
        when(jwtUtil.validateAndExtractFromHeader(revokedAuthHeader))
                .thenReturn(revokedResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", revokedAuthHeader))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("Token has been revoked")));

        verify(jwtUtil, times(1)).validateAndExtractFromHeader(revokedAuthHeader);
    }

    @Test
    @DisplayName("GET /user/hello - Different Users")
    void testHelloDifferentUsers() throws Exception {
        // Test with multiple different users
        String[] users = {"admin", "user1", "user2", "john"};
        
        for (String user : users) {
            // Arrange
            TokenValidationResult validResult = TokenValidationResult.valid(user, null);
            when(jwtUtil.validateAndExtractFromHeader(AUTH_HEADER_VALID))
                    .thenReturn(validResult);

            // Act & Assert
            mockMvc.perform(get("/user/hello")
                    .header("Authorization", AUTH_HEADER_VALID))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Hello World!")))
                    .andExpect(content().string(containsString(user)));

            reset(jwtUtil);
        }
    }

    // ==================== HTTP Method Tests ====================

    @Test
    @DisplayName("GET /user/hello - Other HTTP Methods Not Allowed")
    void testHelloPostNotAllowed() throws Exception {
        mockMvc.perform(post("/user/hello"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @DisplayName("GET /user/call-auth - Other HTTP Methods Not Allowed")
    void testCallAuthPostNotAllowed() throws Exception {
        mockMvc.perform(post("/user/call-auth"))
                .andExpect(status().isMethodNotAllowed());
    }

    // ==================== Content Type Tests ====================

    @Test
    @DisplayName("POST /user/login - Invalid Content Type")
    void testLoginInvalidContentType() throws Exception {
        // Arrange
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("password");

        // Act & Assert - Should still work even with different content type
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.TEXT_PLAIN)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    // ==================== Response Type Tests ====================

    @Test
    @DisplayName("GET /user/hello - Response Content Type")
    void testHelloResponseContentType() throws Exception {
        // Arrange
        TokenValidationResult validResult = TokenValidationResult.valid("admin", null);
        when(jwtUtil.validateAndExtractFromHeader(AUTH_HEADER_VALID))
                .thenReturn(validResult);

        // Act & Assert
        mockMvc.perform(get("/user/hello")
                .header("Authorization", AUTH_HEADER_VALID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8"));
    }

    @Test
    @DisplayName("POST /user/login - Response Content Type")
    void testLoginResponseContentType() throws Exception {
        // Arrange
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("password");

        AuthResponse response = new AuthResponse();
        response.setAuthenticated(true);
        response.setMessage("Login successful!");

        when(authServiceClient.login(request)).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/user/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }
}
