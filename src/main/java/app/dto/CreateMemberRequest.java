package app.dto;

import app.domain.MembershipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateMemberRequest(
        @NotBlank String name,
        @NotNull MembershipType membershipType
) {
}