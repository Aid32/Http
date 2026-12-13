package app.dto;

import app.domain.EquipmentStatus;
import jakarta.validation.constraints.NotBlank;

public record CreateEquipmentRequest(
        @NotBlank(message = "name required")
        String name,
        @NotBlank(message = "type required")
        String type,
        EquipmentStatus status
) {
}