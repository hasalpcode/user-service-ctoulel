package com.hasalp.ctoulel_user_service.dto;

import com.hasalp.ctoulel_user_service.model.MembershipStatus;
import jakarta.validation.constraints.NotNull;

public record MembershipStatusUpdateRequest(
        @NotNull
        MembershipStatus status
) {
}
