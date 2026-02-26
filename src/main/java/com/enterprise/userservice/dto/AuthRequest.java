package com.enterprise.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data                // Generates getters, setters, toString, equals, hashCode
@NoArgsConstructor   // Needed for Jackson deserialization
@AllArgsConstructor  // Optional: allows easy construction
public class AuthRequest {
    private String username;
    private String password;
}