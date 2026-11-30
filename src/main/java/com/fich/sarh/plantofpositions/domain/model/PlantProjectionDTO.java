package com.fich.sarh.plantofpositions.domain.model;

import com.fich.sarh.common.PlantStatus;

import java.time.LocalDate;

public class PlantProjectionDTO {

    private final String id;
    private final String currentStatusID;
    private final String statusName;
    private final String characterplantID;
    private final String nameSubUnit;
    private final String firstname;
    private final String lastname;
    private final String document;
    private final String namePosition;
    private final Long pointsAvailable;
    private final LocalDate lastMovementDate;
    private final String lastMovementReason;

    public PlantProjectionDTO(
            String id,
            String currentStatusID,
            String characterplantID,
            String nameSubUnit,
            String firstname,
            String lastname,
            String document,
            String namePosition,
            Long pointsAvailable,
            LocalDate plantMovementDate,
            String plantMovementReason,
            LocalDate positionMovementDate,
            String positionMovementReason
    ) {
        this.id = id;
        this.currentStatusID = currentStatusID;
        this.statusName = canonicalStatus(currentStatusID);
        this.characterplantID = characterplantID;
        this.nameSubUnit = nameSubUnit;
        this.firstname = firstname;
        this.lastname = lastname;
        this.document = document;
        this.namePosition = namePosition;
        this.pointsAvailable = pointsAvailable;
        this.lastMovementDate = plantMovementDate != null ? plantMovementDate : positionMovementDate;
        this.lastMovementReason = plantMovementReason != null ? plantMovementReason : positionMovementReason;
    }

    private static String canonicalStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        try {
            int ordinal = Integer.parseInt(raw);
            PlantStatus[] values = PlantStatus.values();
            if (ordinal >= 0 && ordinal < values.length) {
                return values[ordinal].name();
            }
        } catch (NumberFormatException ignored) {
            // El valor ya podría ser el nombre del enum.
        }
        try {
            return PlantStatus.valueOf(raw.trim().toUpperCase()).name();
        } catch (IllegalArgumentException ignored) {
            return raw;
        }
    }

    public String getId() { return id; }
    public String getCurrentStatusID() { return currentStatusID; }
    public String getStatusName() { return statusName; }
    public String getCharacterplantID() { return characterplantID; }
    public String getNameSubUnit() { return nameSubUnit; }
    public String getFirstname() { return firstname; }
    public String getLastname() { return lastname; }
    public String getDocument() { return document; }
    public String getNamePosition() { return namePosition; }
    public Long getPointsAvailable() { return pointsAvailable; }
    public LocalDate getLastMovementDate() { return lastMovementDate; }
    public String getLastMovementReason() { return lastMovementReason; }
}
