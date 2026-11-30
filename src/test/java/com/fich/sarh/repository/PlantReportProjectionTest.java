package com.fich.sarh.repository;

import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.entity.AgentEntity;
import com.fich.sarh.common.CharacterPlant;
import com.fich.sarh.common.DocumentType;
import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.common.StatusOfPositions;
import com.fich.sarh.movement.infrastructure.adapters.outbound.persistence.entity.MovementEntity;
import com.fich.sarh.organizationalsubunit.infrastructure.adapter.outbound.persistence.entity.OrganizationalSubUnitEntity;
import com.fich.sarh.plantofpositions.domain.model.PlantFilter;
import com.fich.sarh.plantofpositions.domain.model.PlantProjectionDTO;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.entity.PlantOfPositionEntity;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.repository.PlantOfPositionCustomRepository;
import com.fich.sarh.point.infrastructure.adapter.output.persistence.entity.PointEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import(PlantOfPositionCustomRepository.class)
class PlantReportProjectionTest {

    @Autowired
    private PlantOfPositionCustomRepository customRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void reportFiltersByStatusAndReturnsLastMovement() {
        AgentEntity agent = persistAgent("77777777A");
        OrganizationalSubUnitEntity subUnit = entityManager.persist(OrganizationalSubUnitEntity.builder()
                .nameSubUnit("Matemática")
                .build());
        PointEntity point = entityManager.persist(PointEntity.builder()
                .positionCode(1L)
                .namePosition("Analista")
                .amountPoint(100L)
                .date(new Date())
                .build());
        PositionEntity position = entityManager.persist(PositionEntity.builder()
                .active(true)
                .point(point)
                .positionStatus(StatusOfPositions.ACTIVO)
                .pointsAvailable(100L)
                .build());
        PlantOfPositionEntity plant = entityManager.persist(plant(position, agent, subUnit, PlantStatus.SUSPENDIDO));

        persistMovement(plant, position, LocalDate.of(2025, 1, 1), "Alta inicial");
        persistMovement(plant, position, LocalDate.of(2025, 2, 1), "Suspensión anterior");
        persistMovement(plant, position, LocalDate.of(2025, 2, 1), "Suspensión definitiva");
        entityManager.flush();
        entityManager.clear();

        PlantProjectionDTO found = customRepository.findAllProjection(
                PlantFilter.builder().status("SUSPENDIDO").build()
        ).stream()
                .filter(item -> item.getId().equals(String.valueOf(plant.getId())))
                .findFirst()
                .orElseThrow();

        assertThat(found.getStatusName()).isEqualTo("SUSPENDIDO");
        assertThat(found.getLastMovementDate()).isEqualTo(LocalDate.of(2025, 2, 1));
        assertThat(found.getLastMovementReason()).isEqualTo("Suspensión definitiva");
    }

    @Test
    void reportTreatsRenunciaAliasAsFinalizado() {
        AgentEntity agent = persistAgent("88888888B");
        OrganizationalSubUnitEntity subUnit = entityManager.persist(OrganizationalSubUnitEntity.builder()
                .nameSubUnit("Historia")
                .build());
        PositionEntity position = entityManager.persist(PositionEntity.builder()
                .active(true)
                .positionStatus(StatusOfPositions.ACTIVO)
                .pointsAvailable(100L)
                .build());
        PlantOfPositionEntity plant = entityManager.persist(plant(position, agent, subUnit, PlantStatus.FINALIZADO));
        entityManager.flush();
        entityManager.clear();

        assertThat(customRepository.findAllProjection(PlantFilter.builder().status("RENUNCIA").build()))
                .extracting(PlantProjectionDTO::getId)
                .contains(String.valueOf(plant.getId()));
    }

    private PlantOfPositionEntity plant(PositionEntity position, AgentEntity agent,
                                        OrganizationalSubUnitEntity subUnit, PlantStatus status) {
        return PlantOfPositionEntity.builder()
                .position(position)
                .agent(agent)
                .organizationalSubUnit(subUnit)
                .characterplantID(CharacterPlant.ORDINARIO)
                .currentStatusID(status)
                .build();
    }

    private AgentEntity persistAgent(String document) {
        return entityManager.persist(AgentEntity.builder()
                .firstname("Ana")
                .lastname("Pérez")
                .documenttype(DocumentType.DNI)
                .document(document)
                .build());
    }

    private void persistMovement(PlantOfPositionEntity plant, PositionEntity position,
                                 LocalDate date, String reason) {
        entityManager.persist(MovementEntity.builder()
                .plant(plant)
                .position(position)
                .movementDate(date)
                .reasonForMovement(reason)
                .build());
    }
}
