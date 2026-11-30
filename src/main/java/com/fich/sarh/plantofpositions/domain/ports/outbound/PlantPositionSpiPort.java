package com.fich.sarh.plantofpositions.domain.ports.outbound;

import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.plantofpositions.domain.model.PlantFilter;
import com.fich.sarh.plantofpositions.domain.model.PlantOfPosition;
import com.fich.sarh.plantofpositions.domain.model.PlantOfPositionDto;
import com.fich.sarh.plantofpositions.domain.model.PlantProjectionDTO;

import java.util.List;
import java.util.Optional;

public interface PlantPositionSpiPort {
    List<PlantOfPositionDto> findAllPlantPositions();
    Optional<PlantOfPosition> findPlantPositionById(Long id);
    PlantOfPosition savePlantOfPosition(PlantOfPosition request);
    List<PlantProjectionDTO> search(PlantFilter filter);
    PlantOfPosition updatePlantOfPosition(PlantOfPosition request);
    boolean existsActiveDesignation(Long agentId, Long positionId, Long excludedPlantId);
    boolean existsBlockingDesignation(Long positionId, Long excludedPlantId);
    boolean existsPlantByPositionAndStatus(Long positionId, PlantStatus status, Long excludedPlantId);
    List<PlantOfPosition> findPlantsByPositionAndStatus(Long positionId, PlantStatus status);
    boolean existsByAgentId(Long agentId);
    boolean existsByPositionId(Long positionId);
    boolean existsBySubUnitId(Long subUnitId);
    void deletePlantPosition(Long id);

}
