package app.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RentRequest(
        @NotNull
        @Positive
        Long equipmentId
) {
}