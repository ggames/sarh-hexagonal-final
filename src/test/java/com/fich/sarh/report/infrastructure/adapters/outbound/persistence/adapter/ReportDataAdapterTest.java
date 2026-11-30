package com.fich.sarh.report.infrastructure.adapters.outbound.persistence.adapter;

import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;
import com.fich.sarh.report.infrastructure.adapters.outbound.persistence.repository.ReportQueryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportDataAdapterTest {

    private final ReportQueryRepository repository = mock(ReportQueryRepository.class);
    private final ReportDataAdapter adapter = new ReportDataAdapter(repository);

    @Test
    void distributionReportAggregatesTotalAndUnits() {
        when(repository.distributionRows(isNull(), any())).thenReturn(List.<Object[]>of(
                new Object[]{"Unidad A", 1L, 2L, 150L, true},
                new Object[]{"Unidad A", 2L, 3L, 150L, false},
                new Object[]{"Unidad B", 3L, 4L, 150L, true}));

        ReportData data = adapter.load(ReportType.DISTRIBUCION_OCUPACION, ReportFilter.builder().build());

        assertThat(data.getHeaders())
                .containsExactly("Dimension", "Categoria", "Cargos", "Ocupados", "Vacantes", "Puntos");
        assertThat(data.getRows()).hasSize(3);
        assertThat(data.getRows().get(0))
                .containsExactly("TOTAL", "Total", 3L, 2L, 1L, 13L);
        assertThat(data.getRows().get(1))
                .containsExactly("UNIDAD", "Unidad A", 2L, 1L, 1L, 7L);
        assertThat(data.getRows().get(2))
                .containsExactly("UNIDAD", "Unidad B", 1L, 1L, 0L, 6L);
    }

    @Test
    void criticalVacanciesConvertPointsToNominalValue() {
        when(repository.criticalVacancies(isNull(), any())).thenReturn(List.<Object[]>of(
                new Object[]{1L, "Analista", "Unidad A", "ACTIVO", 25L,
                        LocalDate.of(2024, 1, 2), "CD 1/2024", 200L}));

        ReportData data = adapter.load(ReportType.VACANTES_CRITICAS, ReportFilter.builder().build());

        assertThat(data.getRows().get(0).get(3)).isEqualTo(50L);
    }

    @Test
    void normalizeSwapsInvertedDatesAndAppliesDefaultLimit() {
        when(repository.movements(any(), any(), isNull(), any())).thenReturn(List.<Object[]>of(
                new Object[]{LocalDate.of(2024, 1, 2), "Analista", 1L, "Ana", "Lopez", "Alta", "Unidad A"}));

        ReportData data = adapter.load(ReportType.MOVIMIENTOS, ReportFilter.builder()
                .dateFrom(LocalDate.of(2024, 2, 1))
                .dateTo(LocalDate.of(2024, 1, 1))
                .limit(0)
                .build());

        assertThat(data.getLimit()).isEqualTo(1000);
        assertThat(data.getRows()).hasSize(1);
        verify(repository).movements(eq(LocalDate.of(2024, 1, 1)), eq(LocalDate.of(2024, 2, 1)), isNull(), any());
    }

    @Test
    void integrityReportIncludesDuplicateDocumentsWithinLimit() {
        when(repository.countPositionsWithoutPoint()).thenReturn(1L);
        when(repository.countUnitsWithoutDirector()).thenReturn(2L);
        when(repository.countOrphanPlants()).thenReturn(3L);
        when(repository.countPositionsWithoutPoints()).thenReturn(4L);
        when(repository.duplicateDocuments()).thenReturn(List.<Object[]>of(new Object[]{"87654321", 2L}));

        ReportData data = adapter.load(ReportType.INTEGRIDAD_DATOS, ReportFilter.builder().limit(5).build());

        assertThat(data.getHeaders()).contains("Control", "Detalle", "Cantidad", "Severidad");
        assertThat(data.getRows()).hasSize(5);
        assertThat(data.getRows().get(4)).containsExactly("Documento duplicado", "87654321", 2L, "Crítica");
    }

    @Test
    void costReportUsesConfiguredCostPerPoint() {
        ReflectionTestUtils.setField(adapter, "costPerPoint", new BigDecimal("2.50"));
        when(repository.costByUnit(isNull(), any())).thenReturn(List.<Object[]>of(
                new Object[]{"Unidad A", 3L, 4L}));

        ReportData data = adapter.load(ReportType.COSTE_PUNTOS, ReportFilter.builder().build());

        assertThat(data.getRows().get(0))
                .containsExactly("Unidad A", 3L, 4L, new BigDecimal("2.50"), new BigDecimal("10.00"));
    }
}
