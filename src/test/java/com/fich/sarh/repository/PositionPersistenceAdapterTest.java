package com.fich.sarh.repository;

import com.fich.sarh.common.StatusOfPositions;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.point.infrastructure.adapter.output.persistence.mapper.PointMapper;
import com.fich.sarh.position.domain.model.Position;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.adapter.PositionPersistenceAdapter;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.mapper.PositionMapper;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.repository.PositionRepository;
import com.fich.sarh.relationshipofposition.infrastructure.adapters.output.persistence.repository.RelationshipPositionRepository;
import com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.mapper.TransformationMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class PositionPersistenceAdapterTest {

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private RelationshipPositionRepository relationshipRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void savePositionConPadresCreaRelacionUsandoEntidadGestionada() {
        PositionEntity parent = entityManager.persist(PositionEntity.builder()
                .active(true)
                .positionStatus(StatusOfPositions.ACTIVO)
                .pointsAvailable(100L)
                .build());
        entityManager.flush();
        Long parentId = parent.getId();
        entityManager.clear();

        Position saved = adapter().savePosition(Position.builder()
                .active(true)
                .positionStatus(StatusOfPositions.VACANTE_DEFINITIVA)
                .pointsAvailable(100L)
                .parents(List.of(Position.builder().id(parentId).build()))
                .build());
        entityManager.flush();
        entityManager.clear();

        assertThat(saved.getId()).isNotNull();
        var relations = relationshipRepository.findByParentId(parentId);
        assertThat(relations).hasSize(1);
        assertThat(relations.get(0).getChild().getId()).isEqualTo(saved.getId());
    }

    @Test
    void savePositionConPadreInexistenteLanzaResourceNotFoundException() {
        assertThatThrownBy(() -> adapter().savePosition(Position.builder()
                .active(true)
                .positionStatus(StatusOfPositions.VACANTE_DEFINITIVA)
                .pointsAvailable(100L)
                .parents(List.of(Position.builder().id(999999L).build()))
                .build()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Cargo padre no encontrado");

        assertThat(relationshipRepository.count()).isZero();
    }

    private PositionPersistenceAdapter adapter() {
        return new PositionPersistenceAdapter(
                positionRepository,
                PositionMapper.INSTANCE,
                PointMapper.INSTANCE,
                TransformationMapper.INSTANCE
        );
    }
}
