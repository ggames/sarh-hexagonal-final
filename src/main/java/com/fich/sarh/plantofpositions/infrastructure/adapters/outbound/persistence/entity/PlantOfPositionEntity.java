package com.fich.sarh.plantofpositions.infrastructure.adapters.outbound.persistence.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fich.sarh.agent.infrastructure.adapters.outbound.persistence.entity.AgentEntity;
import com.fich.sarh.common.CharacterPlant;
import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.movement.infrastructure.adapters.outbound.persistence.entity.MovementEntity;
import com.fich.sarh.organizationalsubunit.infrastructure.adapter.outbound.persistence.entity.OrganizationalSubUnitEntity;
import com.fich.sarh.planthistory.infrastructure.adapters.outbound.persistence.entity.PlantHistoryEntity;
import com.fich.sarh.position.infrastructure.adapters.output.persistence.entity.PositionEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@ToString
@Entity
@Table(name = "planta_cargos", indexes = {
        @Index(name = "idx_plant_status", columnList = "estado_vigente_id"),
        @Index(name = "idx_plant_character", columnList = "caracter")
})
public class PlantOfPositionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Version
    Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cargo_id", nullable = false)
    @JsonIgnore
    PositionEntity position;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agente_id")
    @JsonIgnore
    AgentEntity agent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subunidad_organizativa_id")
    @JsonIgnore
    OrganizationalSubUnitEntity organizationalSubUnit;

    @Enumerated(EnumType.ORDINAL)
    @Column(name ="caracter")
    CharacterPlant characterplantID;

    @Enumerated(EnumType.ORDINAL)
    @Column(name = "estado_vigente_id")
    PlantStatus currentStatusID;

    @Column(name = "fecha_desde")
    LocalDate dateFrom;

    @Column(name = "fecha_hasta")
    LocalDate dateTo;

    @Column(name = "fecha_licencia_transitoria")
    LocalDate licenseDate;

    @Column(name = "fecha_suspension")
    LocalDate suspensionDate;

    @OneToMany(mappedBy = "plant", cascade = CascadeType.ALL)
    @JsonIgnore
    List<MovementEntity> movements = new ArrayList<>();

    @OneToMany(mappedBy = "plantOfPosition",fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    List<PlantHistoryEntity> plantHistoryEntities;

}
