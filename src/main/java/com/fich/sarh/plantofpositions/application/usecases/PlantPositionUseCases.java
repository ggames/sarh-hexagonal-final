package com.fich.sarh.plantofpositions.application.usecases;

import com.fich.sarh.agent.domain.ports.outbound.AgentSpiPort;
import com.fich.sarh.common.CharacterPlant;
import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.common.UseCase;
import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.movement.domain.ports.inbound.MovementApiPort;
import com.fich.sarh.organizationalsubunit.domain.ports.outbound.OrganizationalSubunitSpiPort;
import com.fich.sarh.planthistory.domain.ports.inbound.PlantHistoryApiPort;
import com.fich.sarh.plantofpositions.application.factory.PlantPositionFactory;
import com.fich.sarh.plantofpositions.application.handlers.MovementHandler;
import com.fich.sarh.plantofpositions.application.handlers.PlantHistoryHandler;
import com.fich.sarh.plantofpositions.domain.model.*;
import com.fich.sarh.plantofpositions.domain.ports.inbound.PlantPositionApiPort;
import com.fich.sarh.plantofpositions.domain.ports.outbound.PlantExportReportPort;
import com.fich.sarh.plantofpositions.domain.ports.outbound.PlantPositionSpiPort;
import com.fich.sarh.plantofpositions.domain.service.PlantPositionService;
import com.fich.sarh.plantofpositions.domain.service.ReglaPlantaCargoPolicy;
import com.fich.sarh.position.domain.ports.outbound.PositionSpiPort;
import jakarta.transaction.Transactional;
import org.springframework.context.annotation.Lazy;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@UseCase
public class PlantPositionUseCases implements PlantPositionApiPort {

    private final PlantPositionSpiPort plantPositionSpiPort;
    private final PositionSpiPort positionSpiPort;
    private final AgentSpiPort agentSpiPort;
    private final OrganizationalSubunitSpiPort subunitSpiPort;

    private final PlantPositionService plantPositionService;

    private final PlantPositionFactory factory;
    private final MovementHandler movementHandler;
    private final PlantHistoryHandler plantHistoryHandler;

    private final MovementApiPort movementApiPort;
    private final PlantHistoryApiPort plantHistoryApiPort;
    private final PlantExportReportPort plantExportReportPort;

    @org.springframework.beans.factory.annotation.Autowired
    public PlantPositionUseCases(
            PlantPositionSpiPort plantPositionSpiPort,
            PositionSpiPort positionSpiPort,
            AgentSpiPort agentSpiPort,
            OrganizationalSubunitSpiPort subunitSpiPort,
            PlantPositionService plantPositionService,
            PlantPositionFactory factory,
            MovementHandler movementHandler,
            PlantHistoryHandler plantHistoryHandler,
            @Lazy MovementApiPort movementApiPort,
            @Lazy PlantHistoryApiPort plantHistoryApiPort,
            java.util.Optional<PlantExportReportPort> plantExportReportPort) {
        this.plantPositionSpiPort = plantPositionSpiPort;
        this.positionSpiPort = positionSpiPort;
        this.agentSpiPort = agentSpiPort;
        this.subunitSpiPort = subunitSpiPort;
        this.plantPositionService = plantPositionService;
        this.factory = factory;
        this.movementHandler = movementHandler;
        this.plantHistoryHandler = plantHistoryHandler;
        this.movementApiPort = movementApiPort;
        this.plantHistoryApiPort = plantHistoryApiPort;
        this.plantExportReportPort = plantExportReportPort != null ? plantExportReportPort.orElse(null) : null;
    }

    public PlantPositionUseCases(
            PlantPositionSpiPort plantPositionSpiPort,
            PositionSpiPort positionSpiPort,
            AgentSpiPort agentSpiPort,
            OrganizationalSubunitSpiPort subunitSpiPort,
            PlantPositionService plantPositionService,
            PlantPositionFactory factory,
            MovementHandler movementHandler,
            PlantHistoryHandler plantHistoryHandler,
            MovementApiPort movementApiPort,
            PlantHistoryApiPort plantHistoryApiPort,
            PlantExportReportPort plantExportReportPort) {
        this(plantPositionSpiPort, positionSpiPort, agentSpiPort, subunitSpiPort,
             plantPositionService, factory, movementHandler, plantHistoryHandler,
             movementApiPort, plantHistoryApiPort, java.util.Optional.ofNullable(plantExportReportPort));
    }

    public PlantPositionUseCases(
            PlantPositionSpiPort plantPositionSpiPort,
            PositionSpiPort positionSpiPort,
            AgentSpiPort agentSpiPort,
            OrganizationalSubunitSpiPort subunitSpiPort,
            PlantPositionService plantPositionService,
            PlantPositionFactory factory,
            MovementHandler movementHandler,
            PlantHistoryHandler plantHistoryHandler,
            MovementApiPort movementApiPort,
            PlantHistoryApiPort plantHistoryApiPort) {
        this(plantPositionSpiPort, positionSpiPort, agentSpiPort, subunitSpiPort,
             plantPositionService, factory, movementHandler, plantHistoryHandler,
             movementApiPort, plantHistoryApiPort, (PlantExportReportPort) null);
    }

    @Override
    public ByteArrayInputStream createExcel(List<PlantProjectionDTO> plants) {
        if (plantExportReportPort != null) {
            return plantExportReportPort.createExcel(plants);
        }
        return new ByteArrayInputStream(new byte[0]);
    }

    @Override
    public void writeExcel(List<PlantProjectionDTO> plants, java.io.OutputStream out) throws java.io.IOException {
        if (plantExportReportPort == null) {
            throw new IllegalStateException("No hay un servicio de exportación de plantas configurado");
        }
        plantExportReportPort.writeExcel(plants, out);
    }

    @Override
    public List<PlantOfPositionDto> findAllPlantPositions() {

        return plantPositionSpiPort.findAllPlantPositions();
    }

    @Override
    public Optional<PlantOfPosition> findPlantPositionById(Long id) {

        return plantPositionSpiPort.findPlantPositionById(id);
    }

    @Override
    @Transactional
    public PlantOfPosition addPlantOfPosition(PlantOfPositionCommand request) {

       ReglaPlantaCargoPolicy.validarAlta(request.getCurrentStatusID(), request.getDateFrom(),
               request.getDateTo(), request.getLicenseDate(), request.getSuspensionDate());
       plantPositionService.validateActivePlant(request);

       var position = positionSpiPort.findPositionById(request.getPositionId())
               .orElseThrow(()-> new ResourceNotFoundException("No existe al cargo seleccionado"));

       var agent = agentSpiPort.findAgentById(request.getAgentId())
               .orElseThrow(()-> new ResourceNotFoundException("No existe el agente seleccionado"));

       var subunit = subunitSpiPort.findOrganizationalSubunitById(request.getOrganizationalSubUnit())
               .orElseThrow(()-> new ResourceNotFoundException("No existe la materia seleccionada"));

        PlantStatus estado = request.getCurrentStatusID();
        CharacterPlant caracter = request.getCharacterplantID();
        PlantStatus estadoDelTitular = plantPositionSpiPort.existsPlantByPositionAndStatus(
                position.getId(), PlantStatus.LICENCIA_TRANSITORIA, null)
                ? PlantStatus.LICENCIA_TRANSITORIA
                : (plantPositionSpiPort.existsPlantByPositionAndStatus(
                        position.getId(), PlantStatus.SUSPENDIDO, null)
                    ? PlantStatus.SUSPENDIDO
                    : null);
        if (ReglaPlantaCargoPolicy.requiereReemplazoTransitorio(estadoDelTitular)) {
            estado = PlantStatus.OCUPADO_TRANSITORIAMENTE;
            caracter = CharacterPlant.INTERINO;
        }

       var plant = factory.build(agent, position, subunit, estado, caracter,
               request.getDateFrom(), request.getDateTo(), request.getLicenseDate(), request.getSuspensionDate());

       plant = plantPositionSpiPort.savePlantOfPosition(plant);

       movementHandler.register(plant, position, request.getDateFrom(), request.getReasonForMovement());

       LocalDate fechaHistorial = fechaInicialHistorial(estado, request);
       plantHistoryHandler.register(plant, fechaHistorial, estado);

       return plant;
    }

    @Override
    public List<PlantProjectionDTO> search(PlantFilter filter) {
        return plantPositionSpiPort.search(filter);
    }

    @Override
    @Transactional
    public PlantOfPosition updatePlantOfPosition(Long id, PlantOfPositionCommand request) {
        if (request == null || request.getPositionId() == null || request.getAgentId() == null
                || request.getOrganizationalSubUnit() == null || request.getCharacterplantID() == null
                || request.getCurrentStatusID() == null) {
            throw new BusinessRuleViolationException("Datos incompletos para actualizar la planta de cargo");
        }

        var position = positionSpiPort.findPositionById(request.getPositionId())
                .orElseThrow(() -> new ResourceNotFoundException("No existe el cargo seleccionado"));

        var agent = agentSpiPort.findAgentById(request.getAgentId())
                .orElseThrow(() -> new ResourceNotFoundException("No existe el agente seleccionado"));

        var subunit = subunitSpiPort.findOrganizationalSubunitById(request.getOrganizationalSubUnit())
                .orElseThrow(() -> new ResourceNotFoundException("No existe la materia seleccionada"));

        var plantRequest = PlantOfPosition.builder()
                .position(position)
                .agent(agent)
                .organizationalSubUnit(subunit)
                .characterplantID(request.getCharacterplantID())
                .currentStatusID(request.getCurrentStatusID())
                .dateFrom(request.getDateFrom())
                .dateTo(request.getDateTo())
                .licenseDate(request.getLicenseDate())
                .suspensionDate(request.getSuspensionDate())
                .build();

        PlantOfPosition actualizada = updatePlantOfPosition(id, plantRequest);
        sincronizarHistorial(id, actualizada);
        return actualizada;
    }

    @Override
    @Transactional
    public PlantOfPosition updatePlantOfPosition(Long id, PlantOfPosition request) {
        var entity = plantPositionSpiPort.findPlantPositionById(id)
                .orElseThrow(()-> new ResourceNotFoundException("La plaza seleccionada no fue encontrada"));

        PlantStatus estadoActual = entity.getCurrentStatusID();
        PlantStatus estadoNuevo = request.getCurrentStatusID();
        boolean reincorporacion = ReglaPlantaCargoPolicy.esReincorporacion(estadoActual, estadoNuevo);

        LocalDate fechaDesde = request.getDateFrom();
        LocalDate fechaHasta = request.getDateTo();
        LocalDate fechaLicencia = request.getLicenseDate();
        LocalDate fechaSuspension = request.getSuspensionDate();

        if (reincorporacion) {
            fechaDesde = fechaDesde != null ? fechaDesde : LocalDate.now();
            fechaHasta = fechaHasta != null ? fechaHasta : fechaDesde;
            fechaLicencia = null;
            fechaSuspension = null;
        } else {
            if (!ReglaPlantaCargoPolicy.esLicenciaTransitoria(estadoNuevo)) {
                fechaLicencia = null;
            }
            if (!ReglaPlantaCargoPolicy.esSuspendido(estadoNuevo)) {
                fechaSuspension = null;
            }
        }

        LocalDate licenciaParaValidar = reincorporacion
                ? null
                : (fechaLicencia != null ? fechaLicencia : entity.getLicenseDate());
        LocalDate suspensionParaValidar = reincorporacion
                ? null
                : (fechaSuspension != null ? fechaSuspension : entity.getSuspensionDate());

        ReglaPlantaCargoPolicy.validarActualizacion(estadoActual, estadoNuevo,
                fechaDesde != null ? fechaDesde : entity.getDateFrom(),
                fechaHasta != null ? fechaHasta : entity.getDateTo(),
                licenciaParaValidar,
                suspensionParaValidar);

        if (request.getPosition() != null && request.getPosition().getId() != null
                && (entity.getPosition() == null
                    || !Objects.equals(entity.getPosition().getId(), request.getPosition().getId()))
                && plantPositionSpiPort.existsBlockingDesignation(request.getPosition().getId(), id)) {
            throw new BusinessRuleViolationException("El cargo ya tiene una designación vigente");
        }

        entity.setPosition(request.getPosition());
        entity.setAgent(request.getAgent());
        entity.setCharacterplantID(request.getCharacterplantID());
        entity.setCurrentStatusID(estadoNuevo);
        entity.setOrganizationalSubUnit(request.getOrganizationalSubUnit());
        entity.setDateFrom(fechaDesde != null ? fechaDesde : entity.getDateFrom());
        entity.setDateTo(fechaHasta != null ? fechaHasta : entity.getDateTo());
        entity.setLicenseDate(fechaLicencia);
        entity.setSuspensionDate(fechaSuspension);

        if (reincorporacion && entity.getPosition() != null && entity.getPosition().getId() != null) {
            finalizarInterino(entity.getPosition().getId(), fechaDesde);
        }

        return plantPositionSpiPort.savePlantOfPosition(entity);
    }

    private LocalDate fechaInicialHistorial(PlantStatus estado, PlantOfPositionCommand request) {
        if (ReglaPlantaCargoPolicy.esLicenciaTransitoria(estado)) {
            return request.getLicenseDate();
        }
        if (ReglaPlantaCargoPolicy.esSuspendido(estado)) {
            return request.getSuspensionDate();
        }
        return request.getDateFrom();
    }

    private void sincronizarHistorial(Long plantaId, PlantOfPosition planta) {
        PlantStatus estado = planta.getCurrentStatusID();
        LocalDate fecha;
        if (ReglaPlantaCargoPolicy.esLicenciaTransitoria(estado)) {
            fecha = planta.getLicenseDate();
        } else if (ReglaPlantaCargoPolicy.esSuspendido(estado)) {
            fecha = planta.getSuspensionDate();
        } else if (ReglaPlantaCargoPolicy.esBajaDefinitiva(estado)) {
            fecha = planta.getDateTo();
        } else {
            fecha = planta.getDateFrom();
        }

        var ultimo = plantHistoryApiPort.findTopByPlantIdOrderHistoryIdDesc(plantaId);
        PlantStatus estadoPrevio = ultimo != null ? ultimo.getPlantStatus() : null;
        if (fecha != null) {
            cerrarHistorial(plantaId, fecha);
        }

        boolean abrir = ReglaPlantaCargoPolicy.esLicenciaTransitoria(estado)
                || ReglaPlantaCargoPolicy.esSuspendido(estado)
                || (estado == PlantStatus.ACTIVO
                    && (estadoPrevio == PlantStatus.LICENCIA_TRANSITORIA
                        || estadoPrevio == PlantStatus.SUSPENDIDO));
        if (abrir && fecha != null) {
            plantHistoryHandler.register(planta, fecha, estado);
        }
    }

    private void finalizarInterino(Long cargoId, LocalDate fechaReactivacion) {
        if (cargoId == null || fechaReactivacion == null) {
            return;
        }
        var interinos = plantPositionSpiPort.findPlantsByPositionAndStatus(
                cargoId, PlantStatus.OCUPADO_TRANSITORIAMENTE);
        for (var interino : interinos) {
            interino.setCurrentStatusID(PlantStatus.FINALIZADO);
            interino.setDateTo(fechaReactivacion);
            interino.setLicenseDate(null);
            interino.setSuspensionDate(null);
            plantPositionSpiPort.savePlantOfPosition(interino);
            cerrarHistorial(interino.getId(), fechaReactivacion);
        }
    }

    private void cerrarHistorial(Long plantaId, LocalDate fechaCierre) {
        if (fechaCierre == null) {
            return;
        }
        var historial = plantHistoryApiPort.findTopByPlantIdOrderHistoryIdDesc(plantaId);
        if (historial == null || historial.getDateTo() != null) {
            return;
        }
        historial.setDateTo(fechaCierre);
        plantHistoryApiPort.updatePlantHistory(historial.getId(), historial);
    }

    @Override
    public boolean existsByAgentId(Long agentId) {
        return plantPositionSpiPort.existsByAgentId(agentId);
    }

    @Override
    public boolean existsByPositionId(Long positionId) {
        return plantPositionSpiPort.existsByPositionId(positionId);
    }

    @Override
    public boolean existsBySubUnitId(Long subUnitId) {
        return plantPositionSpiPort.existsBySubUnitId(subUnitId);
    }

    @Override
    @Transactional
    public void deletePlantPosition(Long id) {
        plantPositionSpiPort.findPlantPositionById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Planta de cargo no encontrada con ID: " + id));

        if (movementApiPort.existsByPlantId(id)) {
            throw new BusinessRuleViolationException("No se puede eliminar el registro de planta porque tiene movimientos asociados.");
        }

        if (plantHistoryApiPort.existsByPlantId(id)) {
            throw new BusinessRuleViolationException("No se puede eliminar el registro de planta porque tiene historial de revista asociado.");
        }

        plantPositionSpiPort.deletePlantPosition(id);
    }
}
