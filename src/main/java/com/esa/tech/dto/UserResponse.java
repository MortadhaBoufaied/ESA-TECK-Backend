package com.esa.tech.dto;

import com.esa.tech.model.Role; // Changed from com.esa.tech.entity.Role
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String name; // Changed from firstName/lastName
    private String email;
    private Role role;
    private boolean enabled;
}