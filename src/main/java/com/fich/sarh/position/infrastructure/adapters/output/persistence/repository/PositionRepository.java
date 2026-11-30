package com.fich.sarh.position.infrastructure.adapters.output.persistence.repository;

import com.fich.sarh.common.StatusOfPositions;
import com.fich.sarh.position.domain.model.PositionDto;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Transactional(readOnly = true)
public interface PositionRepository extends JpaRepository<PositionEntity, Long> {

    @Query("""
             SELECT p.id AS id, po.namePosition AS namePosition, 
             o.nameUnit AS nameUnit,
             p.pointsAvailable AS pointsAvailable,
             p.positionStatus AS positionStatus FROM RelationshipPositionEntity rp
             JOIN rp.parent p 
             LEFT JOIN p.organizationalUnit o
             LEFT JOIN p.point po
             WHERE rp.child.id = :childId                         
            """)
    List<PositionDto> findOriginPosition(@Param("childId") Long childId);

/*    @Query("""
             SELECT COUNT(p) > 0 FROM PositionEntity p  LEFT JOIN
             p.organizationalUnitID o LEFT JOIN p.pointID po WHERE p.id = ?1 AND 
             p.newPosition.id IS NOT NULL
            """)
    boolean existsByOriginPositionId(Long generatePosition);*/

    @Query("""
             SELECT p.id AS id, po.namePosition AS namePosition,
             o.nameUnit AS nameUnit,
             p.pointsAvailable AS pointsAvailable,
             po.amountPoint as amountPoint,
             p.positionStatus AS positionStatus FROM PositionEntity p
             LEFT JOIN p.organizationalUnit o LEFT JOIN p.point po
             WHERE p.active = true
             AND p.pointsAvailable > 0
              AND NOT EXISTS (
                  SELECT 1 FROM PlantOfPositionEntity activePlant
                  WHERE activePlant.position = p
                  AND (activePlant.currentStatusID IS NULL
                       OR activePlant.currentStatusID IN (com.fich.sarh.common.PlantStatus.ACTIVO,
                                                          com.fich.sarh.common.PlantStatus.OCUPADO_TRANSITORIAMENTE))
              )
              AND (
                  p.positionStatus IN (com.fich.sarh.common.StatusOfPositions.VACANTE_DEFINITIVA,
                                       com.fich.sarh.common.StatusOfPositions.VACANTE_TRANSITORIA)
                  OR EXISTS (
                      SELECT 1 FROM PlantOfPositionEntity finishedOrdinaryPlant
                      WHERE finishedOrdinaryPlant.position = p
                      AND finishedOrdinaryPlant.currentStatusID = com.fich.sarh.common.PlantStatus.FINALIZADO
                      AND finishedOrdinaryPlant.characterplantID = com.fich.sarh.common.CharacterPlant.ORDINARIO
                  )
               )
               AND NOT EXISTS (
                   SELECT 1 FROM PlantOfPositionEntity nonOrdinaryPlant
                   WHERE nonOrdinaryPlant.position = p
                   AND nonOrdinaryPlant.characterplantID IN (com.fich.sarh.common.CharacterPlant.INTERINO,
                                                             com.fich.sarh.common.CharacterPlant.CONTRATADO)
                   AND NOT EXISTS (
                       SELECT 1 FROM PlantOfPositionEntity ordinaryPlant
                       WHERE ordinaryPlant.position = p
                       AND ordinaryPlant.characterplantID = com.fich.sarh.common.CharacterPlant.ORDINARIO
                   )
               )
             """)
    List<PositionDto> findVacantPositions();

    @Query(""" 
             SELECT p.id AS id, po.namePosition AS namePosition, 
             o.nameUnit AS nameUnit,
             p.pointsAvailable AS pointsAvailable,
             p.positionStatus AS positionStatus, po.amountPoint AS amountPoint FROM PositionEntity p
             LEFT JOIN
             p.organizationalUnit o LEFT JOIN p.point po
            """)
    List<PositionDto> findAllPosition();

    @EntityGraph(attributePaths = {"point", "organizationalUnit",
            "organizationalUnit.director", "organizationalUnit.viceDirector",
            "creationResolution", "resolutionSuppression"})
    @Query("SELECT DISTINCT p FROM PositionEntity p")
    List<PositionEntity> findAllWithRelations(Pageable pageable);

    @Query("SELECT p FROM PositionEntity p WHERE p.positionStatus = ?1")
    List<PositionEntity> findAvailablePosition(StatusOfPositions status);


    @Query("""
               SELECT p.id AS id, po.namePosition AS namePosition, o.nameUnit AS nameUnit,
                p.pointsAvailable AS pointsAvailable, p.positionStatus AS positionStatus,
                po.amountPoint AS amountPoint
                FROM PositionEntity p
                LEFT JOIN p.point po
                LEFT JOIN p.organizationalUnit o
                WHERE p.active = true
                AND p.pointsAvailable > 0
                AND NOT EXISTS (
                    SELECT 1 FROM PlantOfPositionEntity activePlant
                    WHERE activePlant.position = p
                    AND (activePlant.currentStatusID IS NULL
                         OR activePlant.currentStatusID IN (com.fich.sarh.common.PlantStatus.ACTIVO,
                                                            com.fich.sarh.common.PlantStatus.OCUPADO_TRANSITORIAMENTE))
                )
                AND (
                    EXISTS (
                        SELECT 1 FROM PlantOfPositionEntity previousPlant
                        WHERE previousPlant.position = p
                        AND previousPlant.currentStatusID NOT IN (com.fich.sarh.common.PlantStatus.ACTIVO,
                                                                   com.fich.sarh.common.PlantStatus.OCUPADO_TRANSITORIAMENTE)
                    )
                    OR (p.pointsAvailable * po.amountPoint / 100) = po.amountPoint
                )
            """)
    List<PositionDto> findFreePosition();

    List<PositionEntity> findAllByIdIn(List<Long> ids);

    boolean existsByOrganizationalUnit_Id(Long organizationalUnitId);

    boolean existsByPoint_Id(Long pointId);

    boolean existsByCreationResolution_IdOrResolutionSuppression_Id(Long creationResId, Long suppressionResId);
}
