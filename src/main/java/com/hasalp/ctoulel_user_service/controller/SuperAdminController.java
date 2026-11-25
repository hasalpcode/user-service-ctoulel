package com.hasalp.ctoulel_user_service.controller;

import com.hasalp.ctoulel_user_service.dto.CreateTenantAdminRequest;
import com.hasalp.ctoulel_user_service.dto.MembershipResponse;
import com.hasalp.ctoulel_user_service.dto.MembershipStatusUpdateRequest;
import com.hasalp.ctoulel_user_service.dto.UserResponseDTO;
import com.hasalp.ctoulel_user_service.service.SuperAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Console plateforme : toutes ces routes sont reservees a ROLE_SUPER_ADMIN
 * (voir SecurityConfiguration, requestMatchers("/super-admin/**")).
 */
@RestController
@RequestMapping("/super-admin/tenants/{tenantId}/admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final SuperAdminService superAdminService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO createAdmin(@PathVariable UUID tenantId,
                                        @Valid @RequestBody CreateTenantAdminRequest request) {
        return superAdminService.createTenantAdmin(tenantId, request);
    }

    @PutMapping("/{userId}")
    public UserResponseDTO assignAdmin(@PathVariable UUID tenantId, @PathVariable Long userId) {
        return superAdminService.assignExistingUserAsAdmin(tenantId, userId);
    }

    @PatchMapping("/{userId}/status")
    public MembershipResponse updateAdminStatus(@PathVariable UUID tenantId, @PathVariable Long userId,
                                                 @Valid @RequestBody MembershipStatusUpdateRequest request) {
        return superAdminService.updateAdminMembershipStatus(tenantId, userId, request.status());
    }
}
