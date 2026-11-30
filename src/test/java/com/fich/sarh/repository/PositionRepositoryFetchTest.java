package com.fich.sarh.repository;

import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.entity.AgentEntity;
import com.fich.sarh.common.CharacterPlant;
import com.fich.sarh.common.DocumentType;
import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.common.StatusOfPositions;
import com.fich.sarh.organizationalsubunit.infrastructure.adapter.outbound.persistence.entity.OrganizationalSubUnitEntity;
import com.fich.sarh.organizationalunit.infrastructure.adapters.outbound.persistence.entity.OrganizationalUnitEntity;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.entity.PlantOfPositionEntity;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.repository.PlantOfPositionRepository;
import com.fich.sarh.point.infrastructure.adapter.output.persistence.entity.PointEntity;
import com.fich.sarh.position.domain.model.PositionDto;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.repository.PositionRepository;
import com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.entity.TransformationEntity;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class PositionRepositoryFetchTest {

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private PlantOfPositionRepository plantRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findAllWithRelationsInitializesFetchPlan() {
        AgentEntity director = persistAgent("11111111A");
        OrganizationalUnitEntity unit = entityManager.persist(OrganizationalUnitEntity.builder()
                .nameUnit("Dirección")
                .director(director)
                .build());
        PointEntity point = entityManager.persist(PointEntity.builder()
                .positionCode(1L)
                .namePosition("Analista")
                .amountPoint(10L)
                .date(new Date())
                .build());
        TransformationEntity resolution = entityManager.persist(TransformationEntity.builder()
                .resolutionNumber("R-1")
                .build());
        entityManager.persist(PositionEntity.builder()
                .active(true)
                .point(point)
                .organizationalUnit(unit)
                .positionStatus(StatusOfPositions.ACTIVO)
                .pointsAvailable(5L)
                .creationResolution(resolution)
                .build());
        entityManager.flush();
        entityManager.clear();

        var positions = positionRepository.findAllWithRelations(PageRequest.of(0, 10));

        assertThat(positions).hasSize(1);
        PositionEntity found = positions.get(0);
        assertThat(Hibernate.isInitialized(found.getPoint())).isTrue();
        assertThat(Hibernate.isInitialized(found.getOrganizationalUnit())).isTrue();
        assertThat(Hibernate.isInitialized(found.getOrganizationalUnit().getDirector())).isTrue();
        assertThat(Hibernate.isInitialized(found.getCreationResolution())).isTrue();
    }

    @Test
    void findByIdInitializesPlantRelations() {
        AgentEntity agent = persistAgent("22222222B");
        PositionEntity position = entityManager.persist(PositionEntity.builder()
                .active(true)
                .positionStatus(StatusOfPositions.ACTIVO)
                .pointsAvailable(1L)
                .build());
        OrganizationalSubUnitEntity subUnit = entityManager.persist(OrganizationalSubUnitEntity.builder()
                .nameSubUnit("Subunidad")
                .build());
        PlantOfPositionEntity plant = entityManager.persist(PlantOfPositionEntity.builder()
                .position(position)
                .agent(agent)
                .organizationalSubUnit(subUnit)
                .characterplantID(com.fich.sarh.common.CharacterPlant.ORDINARIO)
                .currentStatusID(com.fich.sarh.common.PlantStatus.ACTIVO)
                .build());
        entityManager.flush();
        entityManager.clear();

        PlantOfPositionEntity found = plantRepository.findById(plant.getId()).orElseThrow();

        assertThat(Hibernate.isInitialized(found.getPosition())).isTrue();
        assertThat(Hibernate.isInitialized(found.getAgent())).isTrue();
        assertThat(Hibernate.isInitialized(found.getOrganizationalSubUnit())).isTrue();
    }

    @Test
    void findAllPlantOfPositionExposesPositionId() {
        AgentEntity agent = persistAgent("55555555E");
        PositionEntity position = entityManager.persist(PositionEntity.builder()
                .active(true)
                .positionStatus(StatusOfPositions.ACTIVO)
                .pointsAvailable(1L)
                .build());
        OrganizationalSubUnitEntity subUnit = entityManager.persist(OrganizationalSubUnitEntity.builder()
                .nameSubUnit("Subunidad")
                .build());
        PlantOfPositionEntity plant = entityManager.persist(plant(position, agent, subUnit, PlantStatus.ACTIVO));
        entityManager.flush();
        entityManager.clear();

        var dto = plantRepository.findAllPlantOfPosition().stream()
                .filter(item -> item.getId().equals(plant.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(dto.getPositionId()).isEqualTo(position.getId());
    }

    @Test
    void findFreePositionExcludesAssignmentsStillActive() {
        AgentEntity agent = persistAgent("33333333C");
        OrganizationalSubUnitEntity subUnit = entityManager.persist(OrganizationalSubUnitEntity.builder()
                .nameSubUnit("Subunidad")
                .build());
        PointEntity point = entityManager.persist(PointEntity.builder()
                .positionCode(1L)
                .namePosition("Analista")
                .amountPoint(100L)
                .date(new Date())
                .build());

        PositionEntity rectoradoFinanced = persistPosition(point, -50L);
        PositionEntity occupied = persistPosition(point, 100L);
        PositionEntity finished = persistPosition(point, 100L);
        PositionEntity finishedInterino = persistPosition(point, 100L);
        PositionEntity neverAssigned = persistPosition(point, 100L);
        PositionEntity partial = persistPosition(point, 50L);
        PositionEntity onLeave = persistPosition(point, 100L);
        PositionEntity suspended = persistPosition(point, 100L);
        PositionEntity temporaryOccupied = persistPosition(point, 100L);

        entityManager.persist(plant(occupied, agent, subUnit, PlantStatus.ACTIVO));
        entityManager.persist(plant(finished, agent, subUnit, PlantStatus.FINALIZADO));
        entityManager.persist(plant(finishedInterino, agent, subUnit, PlantStatus.FINALIZADO, CharacterPlant.INTERINO));
        entityManager.persist(plant(onLeave, agent, subUnit, PlantStatus.LICENCIA_TRANSITORIA));
        entityManager.persist(plant(suspended, agent, subUnit, com.fich.sarh.common.PlantStatus.SUSPENDIDO));
        entityManager.persist(plant(temporaryOccupied, agent, subUnit,
                com.fich.sarh.common.PlantStatus.OCUPADO_TRANSITORIAMENTE));
        entityManager.flush();
        entityManager.clear();

        assertThat(positionRepository.findFreePosition())
                .extracting(PositionDto::getId)
                .containsExactlyInAnyOrder(finished.getId(), finishedInterino.getId(),
                        neverAssigned.getId(), onLeave.getId(), suspended.getId())
                .doesNotContain(rectoradoFinanced.getId(), occupied.getId(), partial.getId(),
                        temporaryOccupied.getId());
    }

    @Test
    void findVacantPositionsOnlyIncludesFinishedOrdinaryAssignments() {
        AgentEntity agent = persistAgent("44444444D");
        OrganizationalSubUnitEntity subUnit = entityManager.persist(OrganizationalSubUnitEntity.builder()
                .nameSubUnit("Subunidad")
                .build());
        PointEntity point = entityManager.persist(PointEntity.builder()
                .positionCode(1L)
                .namePosition("Analista")
                .amountPoint(100L)
                .date(new Date())
                .build());

        PointEntity pointWithRemainder = entityManager.persist(PointEntity.builder()
                .positionCode(2L)
                .namePosition("Analista con remanente")
                .amountPoint(170L)
                .date(new Date())
                .build());

        PositionEntity finished = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity mixed = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity occupied = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity vacant = persistPosition(point, 100L, StatusOfPositions.VACANTE_DEFINITIVA);
        PositionEntity suppressed = persistPosition(point, 100L, StatusOfPositions.SUPRIMIDO);
        PositionEntity suppressedWithRemainder = persistPosition(pointWithRemainder, 11L,
                StatusOfPositions.SUPRIMIDO);
        PositionEntity finishedInterino = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity finishedContratado = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity vacancyWithOnlyInterino = persistPosition(point, 100L, StatusOfPositions.VACANTE_DEFINITIVA);
        PositionEntity onLeave = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity suspended = persistPosition(point, 100L, StatusOfPositions.ACTIVO);
        PositionEntity temporaryOccupied = persistPosition(point, 100L, StatusOfPositions.ACTIVO);

        entityManager.persist(plant(finished, agent, subUnit, PlantStatus.FINALIZADO));
        entityManager.persist(plant(suppressedWithRemainder, agent, subUnit, PlantStatus.FINALIZADO));
        entityManager.persist(plant(mixed, agent, subUnit, PlantStatus.FINALIZADO, CharacterPlant.INTERINO));
        entityManager.persist(plant(mixed, agent, subUnit, PlantStatus.FINALIZADO, CharacterPlant.ORDINARIO));
        entityManager.persist(plant(occupied, agent, subUnit, PlantStatus.ACTIVO));
        entityManager.persist(plant(finishedInterino, agent, subUnit, PlantStatus.FINALIZADO, CharacterPlant.INTERINO));
        entityManager.persist(plant(finishedContratado, agent, subUnit, PlantStatus.FINALIZADO, CharacterPlant.CONTRATADO));
        entityManager.persist(plant(vacancyWithOnlyInterino, agent, subUnit, PlantStatus.FINALIZADO, CharacterPlant.INTERINO));
        entityManager.persist(plant(onLeave, agent, subUnit, PlantStatus.LICENCIA_TRANSITORIA));
        entityManager.persist(plant(suspended, agent, subUnit, PlantStatus.SUSPENDIDO));
        entityManager.persist(plant(temporaryOccupied, agent, subUnit, PlantStatus.OCUPADO_TRANSITORIAMENTE));
        entityManager.flush();
        entityManager.clear();

        assertThat(positionRepository.findVacantPositions())
                .extracting(PositionDto::getId)
                .containsExactlyInAnyOrder(finished.getId(), mixed.getId(), vacant.getId(),
                        suppressedWithRemainder.getId())
                .doesNotContain(occupied.getId(), suppressed.getId(), temporaryOccupied.getId(),
                        finishedInterino.getId(), finishedContratado.getId(), vacancyWithOnlyInterino.getId(),
                        onLeave.getId(), suspended.getId());
    }

    private PlantOfPositionEntity plant(PositionEntity position, AgentEntity agent,
                                        OrganizationalSubUnitEntity subUnit,
                                        PlantStatus status) {
        return plant(position, agent, subUnit, status, CharacterPlant.ORDINARIO);
    }

    private PlantOfPositionEntity plant(PositionEntity position, AgentEntity agent,
                                        OrganizationalSubUnitEntity subUnit,
                                        PlantStatus status, CharacterPlant character) {
        return PlantOfPositionEntity.builder()
                .position(position)
                .agent(agent)
                .organizationalSubUnit(subUnit)
                .characterplantID(character)
                .currentStatusID(status)
                .build();
    }

    private PositionEntity persistPosition(PointEntity point, Long pointsAvailable) {
        return persistPosition(point, pointsAvailable, StatusOfPositions.ACTIVO);
    }

    private PositionEntity persistPosition(PointEntity point, Long pointsAvailable, StatusOfPositions status) {
        return entityManager.persist(PositionEntity.builder()
                .active(true)
                .point(point)
                .positionStatus(status)
                .pointsAvailable(pointsAvailable)
                .build());
    }

    private AgentEntity persistAgent(String document) {
        return entityManager.persist(AgentEntity.builder()
                .firstname("Ana")
                .lastname("Pérez")
                .documenttype(DocumentType.DNI)
                .document(document)
                .build());
    }
}
