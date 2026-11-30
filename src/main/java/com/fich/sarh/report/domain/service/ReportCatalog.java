package com.fich.sarh.report.domain.service;

import com.fich.sarh.report.domain.model.ReportDescriptor;
import com.fich.sarh.report.domain.model.ReportType;

import java.util.List;

public final class ReportCatalog {

    private static final List<ReportDescriptor> DESCRIPTORS = List.of(
            ReportDescriptor.builder()
                    .id("ocupacion-planta")
                    .type(ReportType.OCUPACION_PLANTA)
                    .title("Ocupación de la planta")
                    .description("Cargos totales, ocupados y vacantes por unidad y subunidad")
                    .dateRangeSupported(false)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("distribucion-ocupacion")
                    .type(ReportType.DISTRIBUCION_OCUPACION)
                    .title("Distribución de ocupación")
                    .description("Ocupación y vacantes por unidad con gráficos de círculo y barras")
                    .dateRangeSupported(false)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("vacantes-criticas")
                    .type(ReportType.VACANTES_CRITICAS)
                    .title("Vacantes críticas")
                    .description("Vacantes con puntos disponibles y antigüedad de la resolución de creación")
                    .dateRangeSupported(false)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("movimientos")
                    .type(ReportType.MOVIMIENTOS)
                    .title("Movimientos de planta")
                    .description("Altas, bajas y traslados en el rango de fechas")
                    .dateRangeSupported(true)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("carga-puntos")
                    .type(ReportType.CARGA_PUNTOS)
                    .title("Carga por puntos")
                    .description("Puntos disponibles y asignados por unidad organizacional")
                    .dateRangeSupported(false)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("historial-planta")
                    .type(ReportType.HISTORIAL_PLANTA)
                    .title("Historial de planta")
                    .description("Cambios de estado de la planta por cargo y agente")
                    .dateRangeSupported(true)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("resoluciones")
                    .type(ReportType.RESOLUCIONES)
                    .title("Resoluciones")
                    .description("Resoluciones de creación y supresión de cargos")
                    .dateRangeSupported(true)
                    .unitFilterSupported(false)
                    .build(),
            ReportDescriptor.builder()
                    .id("jerarquia-cargos")
                    .type(ReportType.JERARQUIA_CARGOS)
                    .title("Jerarquía de cargos")
                    .description("Relaciones de dependencia entre cargos padre e hijo")
                    .dateRangeSupported(false)
                    .unitFilterSupported(true)
                    .build(),
            ReportDescriptor.builder()
                    .id("integridad-datos")
                    .type(ReportType.INTEGRIDAD_DATOS)
                    .title("Integridad de datos")
                    .description("Cargos sin punto, unidades sin director y documentos duplicados")
                    .dateRangeSupported(false)
                    .unitFilterSupported(false)
                    .build(),
            ReportDescriptor.builder()
                    .id("accesos")
                    .type(ReportType.ACCESOS)
                    .title("Accesos y tokens")
                    .description("Usuarios, estado de cuenta y tokens de refresco vigentes")
                    .dateRangeSupported(false)
                    .unitFilterSupported(false)
                    .build(),
            ReportDescriptor.builder()
                    .id("coste-puntos")
                    .type(ReportType.COSTE_PUNTOS)
                    .title("Coste estimado por puntos")
                    .description("Coste estimado usando el parámetro REPORT_COST_PER_POINT")
                    .dateRangeSupported(false)
                    .unitFilterSupported(true)
                    .build()
    );

    private ReportCatalog() {
    }

    public static List<ReportDescriptor> all() {
        return DESCRIPTORS;
    }
}
