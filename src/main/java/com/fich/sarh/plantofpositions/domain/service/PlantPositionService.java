package com.fich.sarh.plantofpositions.domain.service;

import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.plantofpositions.domain.model.PlantOfPositionCommand;
import com.fich.sarh.plantofpositions.domain.ports.outbound.PlantPositionSpiPort;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PlantPositionService {

    private final PlantPositionSpiPort plantSpiPort;

    public void validateActivePlant(PlantOfPositionCommand command) {

        boolean exists = plantSpiPort.existsActiveDesignation(
                command.getAgentId(),
                command.getPositionId(),
                null
        );

        if (exists) {
            throw new BusinessRuleViolationException(
                    "Ya hay un agente activo en el cargo"
            );
        }

        boolean cargoOcupado = plantSpiPort.existsBlockingDesignation(command.getPositionId(), null);
        if (cargoOcupado) {
            throw new BusinessRuleViolationException("El cargo ya tiene una designación vigente");
        }
    }
}
