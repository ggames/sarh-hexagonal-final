package com.fich.sarh;

import com.fich.sarh.plantofpositions.domain.model.PlantOfPosition;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.entity.PlantOfPositionEntity;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.mapper.PlantOfPositionMapper;
import com.fich.sarh.position.domain.model.Position;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.mapper.PositionMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VersionMappingTest {

    @Test
    void positionVersionSurvivesEntityRoundTrip() {
        PositionEntity entity = PositionEntity.builder().id(2L).version(7L).build();

        Position domain = PositionMapper.INSTANCE.toDto(entity);

        assertThat(domain.getVersion()).isEqualTo(7L);
        assertThat(PositionMapper.INSTANCE.toEntity(domain).getVersion()).isEqualTo(7L);
    }

    @Test
    void plantVersionSurvivesEntityRoundTrip() {
        PlantOfPositionEntity entity = PlantOfPositionEntity.builder().id(3L).version(4L).build();

        PlantOfPosition domain = PlantOfPositionMapper.INSTANCE.toPlantOfPosition(entity);

        assertThat(domain.getVersion()).isEqualTo(4L);
        assertThat(PlantOfPositionMapper.INSTANCE.toPlantOfPositionEntity(domain).getVersion()).isEqualTo(4L);
    }
}
