package com.enterprise.userservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.enterprise.userservice.dto.AuthRequest;
import com.enterprise.userservice.dto.AuthResponse;

@FeignClient(name = "auth-service")  // Eureka service name
public interface AuthServiceClient {

    @GetMapping("/auth/hello")
    String helloAuth();
    
    @PostMapping("/auth/login")
    AuthResponse login(@RequestBody AuthRequest request);
}