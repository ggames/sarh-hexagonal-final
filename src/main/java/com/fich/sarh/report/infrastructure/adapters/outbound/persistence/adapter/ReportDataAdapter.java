package com.fich.sarh.report.infrastructure.adapters.outbound.persistence.adapter;

import com.fich.sarh.common.PersistenceAdapter;
import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;
import com.fich.sarh.report.domain.ports.outbound.ReportDataPort;
import com.fich.sarh.report.domain.service.ReportCatalog;
import com.fich.sarh.report.infrastructure.adapters.outbound.persistence.repository.ReportQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@PersistenceAdapter
@RequiredArgsConstructor
public class ReportDataAdapter implements ReportDataPort {

    private final ReportQueryRepository repository;

    @Value("${report.cost.per.point:0}")
    private BigDecimal costPerPoint = BigDecimal.ZERO;

    @Override
    public ReportData load(ReportType type, ReportFilter filter) {
        ReportFilter safeFilter = normalize(filter);
        int limit = safeFilter.getLimit();
        return switch (type) {
            case OCUPACION_PLANTA -> build(type,
                    List.of("Unidad", "Subunidad", "Estado", "Cargos", "Ocupados", "Vacantes", "Puntos disponibles"),
                    repository.occupancy(safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> {
                                long total = number(row[3]);
                                long occupied = number(row[4]);
                                return row(text(row[0]), text(row[1]), text(row[2]),
                                        total, occupied, Math.max(0, total - occupied), number(row[5]));
                            })
                            .toList(),
                    limit);
            case DISTRIBUCION_OCUPACION -> build(type,
                    List.of("Dimension", "Categoria", "Cargos", "Ocupados", "Vacantes", "Puntos"),
                    distributionRows(safeFilter.getUnitId(), limit),
                    limit);
            case VACANTES_CRITICAS -> build(type,
                    List.of("Cargo", "Unidad", "Estado", "Puntos", "Fecha resolución", "Resolución", "Antigüedad (días)"),
                    repository.criticalVacancies(safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> {
                                LocalDate creation = asLocalDate(row[5]);
                                Long age = creation == null ? null : Math.max(0, ChronoUnit.DAYS.between(creation, LocalDate.now()));
                                return row(text(row[1]), text(row[2]), text(row[3]),
                                        nominalPoints(row[4], row[7]), creation, text(row[6]), age);
                            })
                            .toList(),
                    limit);
            case MOVIMIENTOS -> build(type,
                    List.of("Fecha", "Cargo", "Cargo ID", "Nombre", "Apellido", "Motivo", "Unidad"),
                    repository.movements(safeFilter.getDateFrom(), safeFilter.getDateTo(), safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> row(asLocalDate(row[0]), text(row[1]), number(row[2]), text(row[3]),
                                    text(row[4]), text(row[5]), text(row[6])))
                            .toList(),
                    limit);
            case CARGA_PUNTOS -> build(type,
                    List.of("Unidad", "Cargos", "Ocupados", "Puntos disponibles", "Puntos del cargo", "Ocupación %"),
                    repository.workloadByUnit(safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> {
                                long total = number(row[1]);
                                long occupied = number(row[2]);
                                int percentage = total == 0 ? 0 : (int) Math.round(occupied * 100.0 / total);
                                return row(text(row[0]), total, occupied, number(row[3]), number(row[4]), percentage);
                            })
                            .toList(),
                    limit);
            case HISTORIAL_PLANTA -> build(type,
                    List.of("Desde", "Hasta", "Estado", "Cargo", "Nombre", "Apellido", "Planta ID"),
                    repository.plantHistory(safeFilter.getDateFrom(), safeFilter.getDateTo(), safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> row(asLocalDate(row[0]), asLocalDate(row[1]), text(row[2]), text(row[3]),
                                    text(row[4]), text(row[5]), number(row[6])))
                            .toList(),
                    limit);
            case RESOLUCIONES -> build(type,
                    List.of("Fecha", "Resolución", "Motivo", "Cargos creados", "Cargos suprimidos"),
                    repository.resolutions(safeFilter.getDateFrom(), safeFilter.getDateTo(), page(limit)).stream()
                            .map(row -> row(asLocalDate(row[0]), text(row[1]), text(row[2]),
                                    number(row[3]), number(row[4])))
                            .toList(),
                    limit);
            case JERARQUIA_CARGOS -> build(type,
                    List.of("Cargo padre", "Cargo hijo", "Unidad padre", "Unidad hija"),
                    repository.hierarchy(safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> row(text(row[0]), text(row[1]), text(row[2]), text(row[3])))
                            .toList(),
                    limit);
            case INTEGRIDAD_DATOS -> build(type,
                    List.of("Control", "Detalle", "Cantidad", "Severidad"),
                    integrityRows(limit),
                    limit);
            case ACCESOS -> build(type,
                    List.of("Usuario", "Email", "Habilitado", "Cambio de clave pendiente", "Tokens vigentes", "Tokens revocados"),
                    accessRows(limit),
                    limit);
            case COSTE_PUNTOS -> build(type,
                    List.of("Unidad", "Cargos", "Puntos disponibles", "Coste por punto", "Coste estimado"),
                    repository.costByUnit(safeFilter.getUnitId(), page(limit)).stream()
                            .map(row -> {
                                BigDecimal points = BigDecimal.valueOf(number(row[2]));
                                return row(text(row[0]), number(row[1]), number(row[2]),
                                        costPerPoint, points.multiply(costPerPoint));
                            })
                            .toList(),
                    limit);
        };
    }

    private List<List<Object>> distributionRows(Long unitId, int limit) {
        Map<String, long[]> byUnit = new LinkedHashMap<>();
        for (Object[] source : repository.distributionRows(unitId, page(10000))) {
            long[] totals = byUnit.computeIfAbsent(text(source[0]), key -> new long[3]);
            totals[0]++;
            if (Boolean.TRUE.equals(source[4])) {
                totals[1]++;
            }
            totals[2] += nominalPoints(source[2], source[3]);
        }

        long total = byUnit.values().stream().mapToLong(values -> values[0]).sum();
        long occupied = byUnit.values().stream().mapToLong(values -> values[1]).sum();
        long points = byUnit.values().stream().mapToLong(values -> values[2]).sum();

        List<List<Object>> rows = new ArrayList<>();
        rows.add(row("TOTAL", "Total", total, occupied, Math.max(0, total - occupied), points));
        byUnit.forEach((unit, values) -> rows.add(row(
                "UNIDAD", unit, values[0], values[1], Math.max(0, values[0] - values[1]), values[2])));
        return rows.stream().limit(Math.max(1, limit)).toList();
    }

    private List<List<Object>> integrityRows(int limit) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(row("Cargos sin punto", "PositionEntity.point is null",
                repository.countPositionsWithoutPoint(), "Alta"));
        rows.add(row("Unidades sin director", "OrganizationalUnitEntity.director is null",
                repository.countUnitsWithoutDirector(), "Alta"));
        rows.add(row("Plantas huérfanas", "planta sin cargo o sin agente",
                repository.countOrphanPlants(), "Crítica"));
        rows.add(row("Cargos sin puntos", "puntos disponibles nulos o <= 0",
                repository.countPositionsWithoutPoints(), "Media"));
        repository.duplicateDocuments().stream()
                .limit(Math.max(0, limit - rows.size()))
                .forEach(row -> rows.add(row("Documento duplicado", text(row[0]), number(row[1]), "Crítica")));
        return rows;
    }

    private List<List<Object>> accessRows(int limit) {
        Instant now = Instant.now();
        Map<Long, Long> active = counters(repository.activeTokens(now));
        Map<Long, Long> revoked = counters(repository.revokedTokens());
        return repository.users().stream()
                .limit(limit)
                .map(row -> {
                    long userId = number(row[0]);
                    return row(text(row[1]), text(row[2]), row[3], row[4],
                            active.getOrDefault(userId, 0L), revoked.getOrDefault(userId, 0L));
                })
                .toList();
    }

    private Map<Long, Long> counters(List<Object[]> rows) {
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            result.put(number(row[0]), number(row[1]));
        }
        return result;
    }

    private ReportData build(ReportType type, List<String> headers, List<List<Object>> rows, int limit) {
        return ReportData.builder()
                .type(type)
                .title(ReportCatalog.all().stream()
                        .filter(descriptor -> descriptor.getType() == type)
                        .findFirst()
                        .map(descriptor -> descriptor.getTitle())
                        .orElse(type.name()))
                .headers(headers)
                .rows(rows)
                .limit(limit)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    private ReportFilter normalize(ReportFilter filter) {
        ReportFilter source = filter == null ? new ReportFilter() : filter;
        LocalDate from = source.getDateFrom() == null ? LocalDate.of(1900, 1, 1) : source.getDateFrom();
        LocalDate to = source.getDateTo() == null ? LocalDate.now().plusDays(1) : source.getDateTo();
        if (to.isBefore(from)) {
            LocalDate swap = from;
            from = to;
            to = swap;
        }
        return ReportFilter.builder()
                .dateFrom(from)
                .dateTo(to)
                .unitId(source.getUnitId())
                .limit(Math.max(1, Math.min(source.getLimit() == 0 ? 1000 : source.getLimit(), 10000)))
                .build();
    }

    private PageRequest page(int limit) {
        return PageRequest.of(0, limit);
    }

    private List<Object> row(Object... values) {
        return Arrays.asList(values);
    }

    private long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private long nominalPoints(Object percentage, Object amountPoint) {
        return BigDecimal.valueOf(number(percentage))
                .multiply(BigDecimal.valueOf(number(amountPoint)))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR)
                .longValue();
    }

    private String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private LocalDate asLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return null;
    }
}
