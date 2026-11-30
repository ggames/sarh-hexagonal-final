package com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.repository;

import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.entity.AgentEntity;
import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.movement.infrastructure.adapters.outbound.persistence.entity.MovementEntity;
import com.fich.sarh.organizationalsubunit.infrastructure.adapter.outbound.persistence.entity.OrganizationalSubUnitEntity;
import com.fich.sarh.organizationalunit.infrastructure.adapters.outbound.persistence.entity.OrganizationalUnitEntity;
import com.fich.sarh.plantofpositions.domain.model.PlantFilter;
import com.fich.sarh.plantofpositions.domain.model.PlantProjectionDTO;
import com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.entity.PlantOfPositionEntity;
import com.fich.sarh.point.infrastructure.adapter.output.persistence.entity.PointEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PlantOfPositionCustomRepository {

    @PersistenceContext
    private EntityManager em;

    Logger logger = LoggerFactory.getLogger(this.getClass());

    public List<PlantProjectionDTO> findAllProjection(PlantFilter criteria) {

        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<PlantProjectionDTO> cq = cb.createQuery(PlantProjectionDTO.class);
        Root<PlantOfPositionEntity> root = cq.from(PlantOfPositionEntity.class);

        Join<PlantOfPositionEntity, OrganizationalSubUnitEntity> subUnitJoin = root.join("organizationalSubUnit", JoinType.LEFT);
        Join<PlantOfPositionEntity, AgentEntity> agentJoin = root.join("agent", JoinType.LEFT);
        Join<PlantOfPositionEntity, PositionEntity> positionJoin = root.join("position", JoinType.LEFT);
        Join<PositionEntity, PointEntity> pointJoin = positionJoin.join("point", JoinType.LEFT);
        Join<PositionEntity, OrganizationalUnitEntity> unitJoin = positionJoin.join("organizationalUnit", JoinType.LEFT);

        List<Predicate> predicates = new ArrayList<>();

        if (criteria != null) {
            if (!StringUtils.isBlank(criteria.getSubject())) {
                predicates.add(cb.like(
                        cb.upper(subUnitJoin.get("nameSubUnit")),
                        "%" + criteria.getSubject().toUpperCase() + "%"
                ));
            }
            if (!StringUtils.isBlank(criteria.getTeacher())) {
                predicates.add(cb.like(
                        cb.upper(agentJoin.get("lastname")),
                        "%" + criteria.getTeacher().toUpperCase() + "%"
                ));
            }
            if (!StringUtils.isBlank(criteria.getDepartment())) {
                predicates.add(cb.like(
                        cb.upper(unitJoin.get("nameUnit")),
                        "%" + criteria.getDepartment().toUpperCase() + "%"
                ));
            }
            if (!StringUtils.isBlank(criteria.getNamePosition())) {
                predicates.add(cb.like(
                        cb.upper(pointJoin.get("namePosition")),
                        "%" + criteria.getNamePosition().toUpperCase() + "%"
                ));
            }
            if (!StringUtils.isBlank(criteria.getStatus())
                    && !"TODOS".equalsIgnoreCase(criteria.getStatus().trim())
                    && !"ALL".equalsIgnoreCase(criteria.getStatus().trim())) {
                PlantStatus status = parseStatus(criteria.getStatus());
                if (status == null) {
                    predicates.add(cb.disjunction());
                } else {
                    predicates.add(cb.equal(root.get("currentStatusID"), status));
                }
            }
        }

        if (!predicates.isEmpty()) {
            cq.where(cb.and(predicates.toArray(new Predicate[0])));
        }

        LastMovementExpressions lastPlantMovement =
                lastMovementExpressions(cq, cb, "plant", root.get("id").as(Long.class));
        LastMovementExpressions lastPositionMovement =
                lastMovementExpressions(cq, cb, "position", positionJoin.get("id").as(Long.class));

        cq.select(cb.construct(
                PlantProjectionDTO.class,
                root.get("id").as(String.class),
                root.get("currentStatusID").as(String.class),
                root.get("characterplantID").as(String.class),
                subUnitJoin.get("nameSubUnit"),
                agentJoin.get("firstname"),
                agentJoin.get("lastname"),
                agentJoin.get("document"),
                pointJoin.get("namePosition"),
                positionJoin.get("pointsAvailable"),
                lastPlantMovement.date,
                lastPlantMovement.reason,
                lastPositionMovement.date,
                lastPositionMovement.reason
        ));

        return em.createQuery(cq).setMaxResults(1000).getResultList();
    }

    private PlantStatus parseStatus(String value) {
        String normalized = value.trim().toUpperCase();
        // La UI usa RENUNCIA como alias de FINALIZADO.
        if ("RENUNCIA".equals(normalized)) {
            return PlantStatus.FINALIZADO;
        }
        try {
            return PlantStatus.valueOf(normalized);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private LastMovementExpressions lastMovementExpressions(
            CriteriaQuery<PlantProjectionDTO> cq,
            CriteriaBuilder cb,
            String ownerRelation,
            Expression<Long> ownerId
    ) {
        Subquery<LocalDate> maxDateSubquery = cq.subquery(LocalDate.class);
        Root<MovementEntity> maxDateRoot = maxDateSubquery.from(MovementEntity.class);
        maxDateSubquery.select(cb.greatest(maxDateRoot.get("movementDate").as(LocalDate.class)));
        maxDateSubquery.where(cb.equal(maxDateRoot.get(ownerRelation).get("id"), ownerId));

        Subquery<Long> lastIdSubquery = cq.subquery(Long.class);
        Root<MovementEntity> lastIdRoot = lastIdSubquery.from(MovementEntity.class);
        lastIdSubquery.select(cb.max(lastIdRoot.get("id").as(Long.class)));
        lastIdSubquery.where(
                cb.equal(lastIdRoot.get(ownerRelation).get("id"), ownerId),
                cb.equal(lastIdRoot.get("movementDate").as(LocalDate.class), maxDateSubquery)
        );

        Subquery<LocalDate> dateSubquery = cq.subquery(LocalDate.class);
        Root<MovementEntity> dateRoot = dateSubquery.from(MovementEntity.class);
        dateSubquery.select(dateRoot.get("movementDate").as(LocalDate.class));
        dateSubquery.where(cb.equal(dateRoot.get("id"), lastIdSubquery));

        Subquery<String> reasonSubquery = cq.subquery(String.class);
        Root<MovementEntity> reasonRoot = reasonSubquery.from(MovementEntity.class);
        reasonSubquery.select(reasonRoot.get("reasonForMovement").as(String.class));
        reasonSubquery.where(cb.equal(reasonRoot.get("id"), lastIdSubquery));

        return new LastMovementExpressions(dateSubquery, reasonSubquery);
    }

    private record LastMovementExpressions(Expression<LocalDate> date, Expression<String> reason) {
    }
}
