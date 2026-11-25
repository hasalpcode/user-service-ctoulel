package com.hasalp.ctoulel_user_service.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateTenantAdminRequest(
        @NotBlank
        String username,

        @NotBlank
        String email,

        @NotBlank
        String password
) {
}
