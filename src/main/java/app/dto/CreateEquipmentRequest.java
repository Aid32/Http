package app.dto;

import app.domain.EquipmentStatus;

public record CreateEquipmentRequest (
        String name,
        String type,
        EquipmentStatus status)
{}
