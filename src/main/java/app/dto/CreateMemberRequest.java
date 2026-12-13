package app.dto;

import app.domain.MembershipType;

public record CreateMemberRequest(
        String name,
        MembershipType membershipType
) {
}
