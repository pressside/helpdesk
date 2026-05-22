package com.helpdesk.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRequest(
        @NotBlank @Email
        @Schema(example = "user@example.com")
        String email,

        @NotBlank @Size(min = 6)
        @Schema(example = "secret123")
        String password
) {}
