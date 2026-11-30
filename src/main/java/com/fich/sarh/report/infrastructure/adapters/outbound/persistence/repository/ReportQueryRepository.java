package com.fich.sarh.report.infrastructure.adapters.outbound.persistence.repository;

import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface ReportQueryRepository extends Repository<PositionEntity, Long> {

    @Query("""
            select ou.nameUnit, osu.nameSubUnit, p.positionStatus,
                   count(distinct p.id), count(pl.id),
                   coalesce(sum((coalesce(p.pointsAvailable, 0) * coalesce(po.amountPoint, 0)) / 100), 0)
            from PositionEntity p
            left join p.point po
            left join p.organizationalUnit ou
            left join PlantOfPositionEntity pl on pl.position = p
            left join pl.organizationalSubUnit osu
            where (:unitId is null or ou.id = :unitId)
            group by ou.nameUnit, osu.nameSubUnit, p.positionStatus
            order by ou.nameUnit, osu.nameSubUnit
            """)
    List<Object[]> occupancy(Long unitId, Pageable pageable);

    @Query("""
            select distinct coalesce(ou.nameUnit, 'Sin unidad'), p.id,
                   coalesce(p.pointsAvailable, 0), coalesce(po.amountPoint, 0),
                   case when pl.id is not null then true else false end
            from PositionEntity p
            left join p.point po
            left join p.organizationalUnit ou
            left join PlantOfPositionEntity pl on pl.position = p
            where (:unitId is null or ou.id = :unitId)
            order by coalesce(ou.nameUnit, 'Sin unidad'), p.id
            """)
    List<Object[]> distributionRows(Long unitId, Pageable pageable);

    @Query("""
            select p.id, po.namePosition, ou.nameUnit, p.positionStatus,
                   p.pointsAvailable, t.date, t.resolutionNumber, coalesce(po.amountPoint, 0)
            from PositionEntity p
            left join p.point po
            left join p.organizationalUnit ou
            left join p.creationResolution t
            left join PlantOfPositionEntity pl on pl.position = p
            where pl.id is null
              and p.pointsAvailable > 0
              and (:unitId is null or ou.id = :unitId)
            order by (coalesce(p.pointsAvailable, 0) * coalesce(po.amountPoint, 0)) / 100 desc
            """)
    List<Object[]> criticalVacancies(Long unitId, Pageable pageable);

    @Query("""
            select m.movementDate, po.namePosition, p.id,
                   coalesce(ag.firstname, ''), coalesce(ag.lastname, ''),
                   m.reasonForMovement, ou.nameUnit
            from MovementEntity m
            join m.position p
            left join p.point po
            left join p.organizationalUnit ou
            left join m.plant pl
            left join pl.agent ag
            where m.movementDate between :from and :to
              and (:unitId is null or ou.id = :unitId)
            order by m.movementDate desc
            """)
    List<Object[]> movements(LocalDate from, LocalDate to, Long unitId, Pageable pageable);

    @Query("""
            select ou.nameUnit, count(distinct p.id), count(pl.id),
                   coalesce(sum((coalesce(p.pointsAvailable, 0) * coalesce(po.amountPoint, 0)) / 100), 0),
                   coalesce(sum(po.amountPoint), 0)
            from PositionEntity p
            left join p.organizationalUnit ou
            left join p.point po
            left join PlantOfPositionEntity pl on pl.position = p
            where (:unitId is null or ou.id = :unitId)
            group by ou.nameUnit
            order by ou.nameUnit
            """)
    List<Object[]> workloadByUnit(Long unitId, Pageable pageable);

    @Query("""
            select h.dateFrom, h.dateTo, h.plantStatus, po.namePosition,
                   coalesce(ag.firstname, ''), coalesce(ag.lastname, ''), pl.id
            from PlantHistoryEntity h
            join h.plantOfPosition pl
            left join pl.position p
            left join p.point po
            left join pl.agent ag
            where h.dateFrom between :from and :to
              and (:unitId is null or p.organizationalUnit.id = :unitId)
            order by h.dateFrom desc
            """)
    List<Object[]> plantHistory(LocalDate from, LocalDate to, Long unitId, Pageable pageable);

    @Query("""
            select t.date, t.resolutionNumber, t.reason,
                   (select count(p) from PositionEntity p where p.creationResolution = t),
                   (select count(p) from PositionEntity p where p.resolutionSuppression = t)
            from TransformationEntity t
            where t.date between :from and :to
            order by t.date desc
            """)
    List<Object[]> resolutions(LocalDate from, LocalDate to, Pageable pageable);

    @Query("""
            select ppPoint.namePosition, cpPoint.namePosition, opu.nameUnit, cpu.nameUnit
            from RelationshipPositionEntity r
            join r.parent pp
            join r.child cp
            left join pp.point ppPoint
            left join cp.point cpPoint
            left join pp.organizationalUnit opu
            left join cp.organizationalUnit cpu
            where (:unitId is null or cpu.id = :unitId)
            order by ppPoint.namePosition, cpPoint.namePosition
            """)
    List<Object[]> hierarchy(Long unitId, Pageable pageable);

    @Query("select count(p) from PositionEntity p where p.point is null")
    long countPositionsWithoutPoint();

    @Query("select count(o) from OrganizationalUnitEntity o where o.director is null")
    long countUnitsWithoutDirector();

    @Query("select count(pl) from PlantOfPositionEntity pl where pl.position is null or pl.agent is null")
    long countOrphanPlants();

    @Query("select count(p) from PositionEntity p where p.pointsAvailable is null or p.pointsAvailable <= 0")
    long countPositionsWithoutPoints();

    @Query("select a.document, count(a) from AgentEntity a group by a.document having count(a) > 1")
    List<Object[]> duplicateDocuments();

    @Query("select u.id, u.username, u.email, u.enabled, u.mustChangePassword from UserEntity u")
    List<Object[]> users();

    @Query("""
            select t.userId, count(t)
            from RefreshTokenEntity t
            where t.revokedAt is null and t.expiresAt > :now
            group by t.userId
            """)
    List<Object[]> activeTokens(Instant now);

    @Query("""
            select t.userId, count(t)
            from RefreshTokenEntity t
            where t.revokedAt is not null
            group by t.userId
            """)
    List<Object[]> revokedTokens();

    @Query("""
            select ou.nameUnit, count(distinct p.id),
                   coalesce(sum((coalesce(p.pointsAvailable, 0) * coalesce(po.amountPoint, 0)) / 100), 0)
            from PositionEntity p
            left join p.point po
            left join p.organizationalUnit ou
            where (:unitId is null or ou.id = :unitId)
            group by ou.nameUnit
            order by ou.nameUnit
            """)
    List<Object[]> costByUnit(Long unitId, Pageable pageable);
}
