package com.fich.sarh.position.infrastructure.adapters.output.persistence.adapter;

import com.fich.sarh.common.PersistenceAdapter;
import com.fich.sarh.common.StatusOfPositions;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.point.infrastructure.adapter.output.persistence.mapper.PointMapper;
import com.fich.sarh.position.domain.model.Position;
import com.fich.sarh.position.domain.model.PositionDto;
import com.fich.sarh.position.domain.ports.outbound.PositionSpiPort;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.mapper.PositionMapper;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.repository.PositionRepository;
import com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.mapper.TransformationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@PersistenceAdapter
@RequiredArgsConstructor
public class PositionPersistenceAdapter implements PositionSpiPort {

    private final PositionRepository positionRepository;

    private final PositionMapper positionMapper;

    private final PointMapper pointMapper;

    private final TransformationMapper transformationMapper;


    @Override
    public List<PositionDto> findOriginPositions(Long id_generatePosition) {

        return positionRepository.findOriginPosition(id_generatePosition);
    }

    @Override
    public List<PositionDto> findAllPositions() {

        return  positionRepository.findAllPosition(); //List.of();
    }

    @Override
    public List<Position> findAllPosition() {
        return findAllPosition(0, 500);
    }

    @Override
    public List<Position> findAllPosition(int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 500));
        int safePage = Math.max(0, page);
        return positionMapper.toDtoList(
                positionRepository.findAllWithRelations(PageRequest.of(safePage, safeSize)));
    }

    @Override
    public List<PositionDto> findVacantPositions() {

        return  positionRepository.findVacantPositions(); //List.of();
    }

    @Override
    public List<PositionDto> findFreePositions() {

        return  positionRepository.findFreePosition(); //List.of();
    }

    @Override
    public List<Position> findAllByIdIn(List<Long> ids) {
        return  positionMapper.toDtoList(positionRepository.findAllByIdIn(ids)) ; //List.of();
    }

    @Override
    public List<Position> findAvailablePosition(StatusOfPositions status) {
        return  positionMapper.toDtoList(positionRepository.findAvailablePosition(status));  //List.of();
    }

    @Override
    public Optional<Position> findPositionById(Long id) {
        Optional<Position> position = positionRepository.findById(id).map(positionMapper::toDto);

        return position;
    }


    @Override
    public Position savePosition(Position position) {

        var entity = positionMapper.toEntity(position);
        replaceParentsWithManagedEntities(entity, position.getParents());

        var saved = positionRepository.save(entity);
        return  positionMapper.toDto(saved);

    }

    @Override
    public Position updatePosition(Position position) {
        PositionEntity entity = positionRepository.findById(position.getId())
                .orElseThrow(()-> new ResourceNotFoundException("Cargo no encontrado"));

        entity.setActive(position.isActive());
        entity.setPoint( pointMapper.toEntity(position.getPoint()));
        entity.setCreationResolution(
                transformationMapper.toEntity(position.getCreationResolution()));
        entity.setResolutionSuppression(
                transformationMapper.toEntity(position.getResolutionSuppression())
        );

        // =============================================================
        //   RELACIONES
        // =============================================================

        if(position.getParents() != null){
            replaceParentsWithManagedEntities(entity, position.getParents());
        }

        var saved = positionRepository.save(entity);
        return positionMapper.toDto(saved);
    }


    @Override
    public void deletePosition(Long id) {
        var entity = positionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cargo no encontrado"));
        entity.setActive(false);
        positionRepository.save(entity);
    }

    @Override
    public boolean existsByOrganizationalUnitId(Long organizationalUnitId) {
        return positionRepository.existsByOrganizationalUnit_Id(organizationalUnitId);
    }

    @Override
    public boolean existsByPointId(Long pointId) {
        return positionRepository.existsByPoint_Id(pointId);
    }

    @Override
    public boolean existsByTransformationId(Long transformationId) {
        return positionRepository.existsByCreationResolution_IdOrResolutionSuppression_Id(transformationId, transformationId);
    }

    private void replaceParentsWithManagedEntities(PositionEntity entity, List<Position> parents) {
        entity.clearParents();

        if (parents == null || parents.isEmpty()) {
            return;
        }

        List<Long> parentIds = parents.stream()
                .map(parent -> {
                    if (parent == null || parent.getId() == null) {
                        throw new ResourceNotFoundException("Cargo padre no encontrado");
                    }
                    return parent.getId();
                })
                .distinct()
                .toList();

        Map<Long, PositionEntity> managedParents = new HashMap<>();
        for (PositionEntity parent : positionRepository.findAllById(parentIds)) {
            managedParents.put(parent.getId(), parent);
        }

        for (Long parentId : parentIds) {
            PositionEntity parent = managedParents.get(parentId);
            if (parent == null) {
                throw new ResourceNotFoundException("Cargo padre no encontrado: " + parentId);
            }
            entity.addParent(parent);
        }
    }
}
