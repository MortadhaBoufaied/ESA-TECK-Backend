package com.esa.tech.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionResponse {
    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private String permission; // READ, WRITE, DELETE, etc.
    private LocalDateTime grantedAt;
    private LocalDateTime expiresAt;
    private boolean isActive;
}