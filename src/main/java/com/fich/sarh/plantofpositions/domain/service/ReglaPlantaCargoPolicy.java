package com.fich.sarh.plantofpositions.domain.service;

import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.common.exceptions.BusinessRuleViolationException;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

public final class ReglaPlantaCargoPolicy {

    public static final Set<PlantStatus> ESTADOS_OCUPANTES =
            EnumSet.of(PlantStatus.ACTIVO, PlantStatus.OCUPADO_TRANSITORIAMENTE);

    private ReglaPlantaCargoPolicy() {
    }

    public static boolean esBajaDefinitiva(PlantStatus estado) {
        return estado == PlantStatus.FINALIZADO;
    }

    public static boolean esLicenciaTransitoria(PlantStatus estado) {
        return estado == PlantStatus.LICENCIA_TRANSITORIA;
    }

    public static boolean esSuspendido(PlantStatus estado) {
        return estado == PlantStatus.SUSPENDIDO;
    }

    public static boolean esReincorporacion(PlantStatus estadoActual, PlantStatus estadoNuevo) {
        return estadoNuevo == PlantStatus.ACTIVO
                && (estadoActual == PlantStatus.LICENCIA_TRANSITORIA
                    || estadoActual == PlantStatus.SUSPENDIDO);
    }

    public static boolean requiereReemplazoTransitorio(PlantStatus estado) {
        return esLicenciaTransitoria(estado) || esSuspendido(estado);
    }

    public static boolean ocupaCargo(PlantStatus estado) {
        return ESTADOS_OCUPANTES.contains(estado);
    }

    public static void validarAlta(PlantStatus estado, LocalDate fechaDesde, LocalDate fechaHasta,
                                   LocalDate fechaLicencia, LocalDate fechaSuspension) {
        validarFechas(estado, fechaDesde, fechaHasta, fechaLicencia, fechaSuspension);
    }

    public static void validarActualizacion(PlantStatus estadoActual, PlantStatus estadoNuevo,
                                            LocalDate fechaDesde, LocalDate fechaHasta,
                                            LocalDate fechaLicencia, LocalDate fechaSuspension) {
        if (esBajaDefinitiva(estadoActual) && estadoNuevo != PlantStatus.FINALIZADO) {
            throw new BusinessRuleViolationException("No se puede modificar una designación en estado finalizado");
        }
        if (estadoActual == PlantStatus.FINALIZADO && estadoNuevo == PlantStatus.FINALIZADO) {
            return;
        }
        validarFechas(estadoNuevo, fechaDesde, fechaHasta, fechaLicencia, fechaSuspension);
    }

    private static void validarFechas(PlantStatus estado, LocalDate fechaDesde, LocalDate fechaHasta,
                                      LocalDate fechaLicencia, LocalDate fechaSuspension) {
        validarRango(fechaDesde, fechaHasta);

        if (esBajaDefinitiva(estado) && fechaHasta == null) {
            throw new BusinessRuleViolationException("La fecha de cese es obligatoria para una baja definitiva");
        }
        if (esLicenciaTransitoria(estado) && fechaLicencia == null) {
            throw new BusinessRuleViolationException("La fecha de licencia transitoria es obligatoria");
        }
        if (esSuspendido(estado) && fechaSuspension == null) {
            throw new BusinessRuleViolationException("La fecha de suspensión es obligatoria");
        }
        validarDentroDelPeriodo(fechaDesde, fechaHasta, fechaLicencia, "licencia transitoria");
        validarDentroDelPeriodo(fechaDesde, fechaHasta, fechaSuspension, "suspensión");
    }

    private static void validarRango(LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaHasta.isBefore(fechaDesde)) {
            throw new BusinessRuleViolationException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
    }

    private static void validarDentroDelPeriodo(LocalDate fechaDesde, LocalDate fechaHasta,
                                                LocalDate fechaEspecial, String nombre) {
        if (fechaEspecial == null) {
            return;
        }
        if (fechaDesde != null && fechaEspecial.isBefore(fechaDesde)) {
            throw new BusinessRuleViolationException(nombre + " no puede ser anterior al inicio de la designación");
        }
        if (fechaHasta != null && fechaEspecial.isAfter(fechaHasta)) {
            throw new BusinessRuleViolationException(nombre + " no puede ser posterior al fin de la designación");
        }
    }
}
