package app.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RentRequest(
        @NotNull(message = "equipmentId required")
        @Positive(message = "equipmentId must be positive")
        Long equipmentId
) {
}