package app.dto;

import app.domain.MembershipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateMemberRequest(
        @NotBlank(message = "name required")
        String name,
        @NotNull(message = "membershipType required")
        MembershipType membershipType
) {
}