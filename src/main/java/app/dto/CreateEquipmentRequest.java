package app.dto;

import app.domain.EquipmentStatus;
import jakarta.validation.constraints.NotBlank;

public record CreateEquipmentRequest(
        @NotBlank String name,
        @NotBlank String type,
        EquipmentStatus status
) {
}