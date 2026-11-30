package com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.adapters;

import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.entity.AgentEntity;
import com.fich.sarh.common.PersistenceAdapter;
import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.organizationalsubunit.infrastructure.adapter.outbound.persistence.entity.OrganizationalSubUnitEntity;
import com.fich.sarh.plantofpositions.domain.model.PlantFilter;
import com.fich.sarh.plantofpositions.domain.model.PlantOfPosition;
import com.fich.sarh.plantofpositions.domain.model.PlantOfPositionDto;
import com.fich.sarh.plantofpositions.domain.model.PlantProjectionDTO;
import com.fich.sarh.plantofpositions.domain.ports.outbound.PlantPositionSpiPort;
import com.fich.sarh.plantofpositions.domain.service.ReglaPlantaCargoPolicy;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.mapper.PlantOfPositionMapper;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.repository.PlantOfPositionCustomRepository;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.repository.PlantOfPositionRepository;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.entity.PlantOfPositionEntity;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.service.IExcelPlantReport;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;

@PersistenceAdapter
@RequiredArgsConstructor
public class PlantPositionPersistenceAdapter implements PlantPositionSpiPort {

    private final PlantOfPositionRepository plantRepository;
    private final PlantOfPositionCustomRepository customRepository;

    private final PlantOfPositionMapper mapper;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<PlantOfPositionDto> findAllPlantPositions() {
        return plantRepository.findAllPlantOfPosition();
    }

    @Override
    public Optional<PlantOfPosition> findPlantPositionById(Long id) {
        return plantRepository.findById(id).map(mapper::toPlantOfPosition) ;
    }

    @Override
    public PlantOfPosition savePlantOfPosition(PlantOfPosition request) {
        if (request.getId() == null) {
            var entity = mapper.toPlantOfPositionEntity(request);
            attachManagedReferences(entity);
            return mapper.toPlantOfPosition(plantRepository.save(entity));
        }

        var managed = plantRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Planta de cargo no encontrada con ID: " + request.getId()));
        var incoming = mapper.toPlantOfPositionEntity(request);
        attachManagedReferences(incoming);
        managed.setPosition(incoming.getPosition());
        managed.setAgent(incoming.getAgent());
        managed.setOrganizationalSubUnit(incoming.getOrganizationalSubUnit());
        managed.setCharacterplantID(incoming.getCharacterplantID());
        managed.setCurrentStatusID(incoming.getCurrentStatusID());
        managed.setDateFrom(incoming.getDateFrom());
        managed.setDateTo(incoming.getDateTo());
        managed.setLicenseDate(incoming.getLicenseDate());
        managed.setSuspensionDate(incoming.getSuspensionDate());
        return mapper.toPlantOfPosition(plantRepository.save(managed));
    }

    @Override
    public List<PlantProjectionDTO> search(PlantFilter filter) {
        return customRepository.findAllProjection(filter);
    }

    @Override
    public PlantOfPosition updatePlantOfPosition(PlantOfPosition request) {
        return savePlantOfPosition(request);
    }

    @Override
    public boolean existsActiveDesignation(Long agentId, Long positionId, Long excludedPlantId) {
        return plantRepository.existsActiveDesignation(
                agentId, positionId, PlantStatus.ACTIVO, excludedPlantId);
    }

    @Override
    public boolean existsBlockingDesignation(Long positionId, Long excludedPlantId) {
        return plantRepository.existsBlockingDesignation(
                positionId, ReglaPlantaCargoPolicy.ESTADOS_OCUPANTES, excludedPlantId);
    }

    @Override
    public boolean existsPlantByPositionAndStatus(Long positionId, PlantStatus status, Long excludedPlantId) {
        return plantRepository.existsPlantByPositionAndStatus(positionId, status, excludedPlantId);
    }

    @Override
    public List<PlantOfPosition> findPlantsByPositionAndStatus(Long positionId, PlantStatus status) {
        return mapper.toPlantOfPositionList(
                plantRepository.findPlantsByPositionAndStatus(positionId, status));
    }

    @Override
    public boolean existsByAgentId(Long agentId) {
        return plantRepository.existsByAgent_Id(agentId);
    }

    @Override
    public boolean existsByPositionId(Long positionId) {
        return plantRepository.existsByPosition_Id(positionId);
    }

    @Override
    public boolean existsBySubUnitId(Long subUnitId) {
        return plantRepository.existsByOrganizationalSubUnit_Id(subUnitId);
    }

    @Override
    public void deletePlantPosition(Long id) {
        plantRepository.deleteById(id);
    }

    private void attachManagedReferences(PlantOfPositionEntity entity) {
        if (entity.getPosition() != null && entity.getPosition().getId() != null) {
            entity.setPosition(entityManager.getReference(PositionEntity.class, entity.getPosition().getId()));
        }
        if (entity.getAgent() != null && entity.getAgent().getId() != null) {
            entity.setAgent(entityManager.getReference(AgentEntity.class, entity.getAgent().getId()));
        }
        if (entity.getOrganizationalSubUnit() != null && entity.getOrganizationalSubUnit().getId() != null) {
            entity.setOrganizationalSubUnit(
                    entityManager.getReference(OrganizationalSubUnitEntity.class, entity.getOrganizationalSubUnit().getId()));
        }
    }
}
