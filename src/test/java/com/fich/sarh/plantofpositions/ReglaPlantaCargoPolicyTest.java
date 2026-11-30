package com.fich.sarh.plantofpositions;

import com.fich.sarh.common.PlantStatus;
import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.plantofpositions.domain.service.ReglaPlantaCargoPolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Reglas de negocio de planta y cargo")
class ReglaPlantaCargoPolicyTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    @Test
    @DisplayName("Solo ACTIVO y OCUPADO_TRANSITORIAMENTE ocupan el cargo")
    void estadosQueOcupanCargo() {
        assertThat(ReglaPlantaCargoPolicy.ocupaCargo(PlantStatus.ACTIVO)).isTrue();
        assertThat(ReglaPlantaCargoPolicy.ocupaCargo(PlantStatus.OCUPADO_TRANSITORIAMENTE)).isTrue();
        assertThat(ReglaPlantaCargoPolicy.ocupaCargo(PlantStatus.LICENCIA_TRANSITORIA)).isFalse();
        assertThat(ReglaPlantaCargoPolicy.ocupaCargo(PlantStatus.SUSPENDIDO)).isFalse();
        assertThat(ReglaPlantaCargoPolicy.ocupaCargo(PlantStatus.FINALIZADO)).isFalse();
    }

    @Test
    @DisplayName("Licencia transitoria exige fecha de licencia dentro del periodo")
    void altaConLicenciaTransitoria() {
        assertThatCode(() -> ReglaPlantaCargoPolicy.validarAlta(
                PlantStatus.LICENCIA_TRANSITORIA, INICIO, FIN, LocalDate.of(2026, 6, 1), null))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> ReglaPlantaCargoPolicy.validarAlta(
                PlantStatus.LICENCIA_TRANSITORIA, INICIO, FIN, null, null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("fecha de licencia transitoria");

        assertThatThrownBy(() -> ReglaPlantaCargoPolicy.validarAlta(
                PlantStatus.LICENCIA_TRANSITORIA, INICIO, FIN, LocalDate.of(2025, 12, 31), null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("anterior al inicio");
    }

    @Test
    @DisplayName("Suspendido exige fecha de suspensión dentro del periodo")
    void altaSuspendido() {
        assertThatCode(() -> ReglaPlantaCargoPolicy.validarAlta(
                PlantStatus.SUSPENDIDO, INICIO, FIN, null, LocalDate.of(2026, 6, 1)))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> ReglaPlantaCargoPolicy.validarAlta(
                PlantStatus.SUSPENDIDO, INICIO, FIN, null, null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("fecha de suspensión");
    }

    @Test
    @DisplayName("La baja definitiva exige fecha de cese coherente")
    void bajaDefinitivaExigeFechaDeCese() {
        assertThatCode(() -> ReglaPlantaCargoPolicy.validarActualizacion(
                PlantStatus.ACTIVO, PlantStatus.FINALIZADO, INICIO, FIN, null, null))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> ReglaPlantaCargoPolicy.validarActualizacion(
                PlantStatus.ACTIVO, PlantStatus.FINALIZADO, INICIO, null, null, null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("fecha de cese");

        assertThatThrownBy(() -> ReglaPlantaCargoPolicy.validarActualizacion(
                PlantStatus.ACTIVO, PlantStatus.FINALIZADO, INICIO, INICIO.minusDays(1), null, null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("fecha de fin");
    }

    @Test
    @DisplayName("Licencia transitoria y suspendido se permiten también en actualizaciones")
    void estadosTransitoriosEnActualizacion() {
        assertThatCode(() -> ReglaPlantaCargoPolicy.validarActualizacion(
                PlantStatus.ACTIVO, PlantStatus.LICENCIA_TRANSITORIA, INICIO, FIN,
                LocalDate.of(2026, 6, 1), null))
                .doesNotThrowAnyException();

        assertThatCode(() -> ReglaPlantaCargoPolicy.validarActualizacion(
                PlantStatus.ACTIVO, PlantStatus.SUSPENDIDO, INICIO, FIN,
                null, LocalDate.of(2026, 6, 1)))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Una designación finalizada no puede reactivarse")
    void designacionFinalizadaNoSeReactiva() {
        assertThatThrownBy(() -> ReglaPlantaCargoPolicy.validarActualizacion(
                PlantStatus.FINALIZADO, PlantStatus.ACTIVO, INICIO, FIN, null, null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("estado finalizado");
    }

    @Test
    @DisplayName("Licencia y suspensión requieren designación interina de reemplazo")
    void reemplazoTransitorioDetectado() {
        assertThat(ReglaPlantaCargoPolicy.requiereReemplazoTransitorio(
                PlantStatus.LICENCIA_TRANSITORIA)).isTrue();
        assertThat(ReglaPlantaCargoPolicy.requiereReemplazoTransitorio(
                PlantStatus.SUSPENDIDO)).isTrue();
        assertThat(ReglaPlantaCargoPolicy.requiereReemplazoTransitorio(
                PlantStatus.ACTIVO)).isFalse();
        assertThat(ReglaPlantaCargoPolicy.requiereReemplazoTransitorio(
                PlantStatus.OCUPADO_TRANSITORIAMENTE)).isFalse();
        assertThat(ReglaPlantaCargoPolicy.requiereReemplazoTransitorio(
                PlantStatus.FINALIZADO)).isFalse();
    }

    @Test
    @DisplayName("La reincorporación se detecta desde licencia o suspensión")
    void reincorporacionDetectada() {
        assertThat(ReglaPlantaCargoPolicy.esReincorporacion(
                PlantStatus.LICENCIA_TRANSITORIA, PlantStatus.ACTIVO)).isTrue();
        assertThat(ReglaPlantaCargoPolicy.esReincorporacion(
                PlantStatus.SUSPENDIDO, PlantStatus.ACTIVO)).isTrue();
        assertThat(ReglaPlantaCargoPolicy.esReincorporacion(
                PlantStatus.ACTIVO, PlantStatus.ACTIVO)).isFalse();
    }
}
