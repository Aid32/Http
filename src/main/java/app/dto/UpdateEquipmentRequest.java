package app.dto;

import app.domain.EquipmentStatus;

public record UpdateEquipmentRequest(
        String name,
        String type,
        EquipmentStatus status)
{
    public boolean isEmpty() {
        return name == null && type == null && status == null;
    }
}
