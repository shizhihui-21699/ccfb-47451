package com.aqcs.dto;

import jakarta.validation.constraints.NotBlank;

public class AuthDtos {

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {
    }

    public record LoginResponse(
            String token,
            Long userId,
            String username,
            String realName,
            String role) {
    }
}
