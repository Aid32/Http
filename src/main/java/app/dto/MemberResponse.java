package app.dto;

import app.domain.MembershipType;

import java.util.List;

public record MemberResponse(
        Long id,
        String name,
        MembershipType membershipType,
        List<RentalView> rentals
) {
    public record RentalView(Long id, Long equipmentId, String equipmentName, boolean active) {}
}