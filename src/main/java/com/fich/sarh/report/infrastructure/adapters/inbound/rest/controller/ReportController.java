package com.fich.sarh.report.infrastructure.adapters.inbound.rest.controller;

import com.fich.sarh.common.WebAdapter;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportDescriptor;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;
import com.fich.sarh.report.domain.ports.inbound.ReportApiPort;
import com.fich.sarh.report.domain.service.ReportCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@WebAdapter
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportApiPort reportApiPort;

    @GetMapping("/catalog")
    @PreAuthorize("hasAnyRole('ADMIN','USER','ONLY_CONSULT')")
    public List<ReportDescriptor> catalog() {
        List<ReportDescriptor> descriptors = reportApiPort.catalog();
        if (isAdmin()) {
            return descriptors;
        }
        return descriptors.stream()
                .filter(descriptor -> descriptor.getType() != ReportType.ACCESOS)
                .toList();
    }

    @GetMapping("/{report}")
    @PreAuthorize("hasAnyRole('ADMIN','USER','ONLY_CONSULT')")
    public ReportData generate(
            @PathVariable String report,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) Long unitId,
            @RequestParam(required = false, defaultValue = "1000") int limit) {
        ReportType type = resolveType(report);
        ensureReportAccess(type);
        return reportApiPort.generate(type, filter(dateFrom, dateTo, unitId, limit));
    }

    @GetMapping(value = "/{report}/excel", produces = XLSX)
    @PreAuthorize("hasAnyRole('ADMIN','USER','ONLY_CONSULT')")
    public ResponseEntity<StreamingResponseBody> export(
            @PathVariable String report,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) Long unitId,
            @RequestParam(required = false, defaultValue = "1000") int limit) {
        ReportFilter filter = filter(dateFrom, dateTo, unitId, limit);
        ReportType type = resolveType(report);
        ensureReportAccess(type);

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + report + ".xlsx\"");
        headers.add(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");

        StreamingResponseBody body = out -> {
            try {
                reportApiPort.export(type, filter, out);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        };

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(XLSX))
                .body(body);
    }

    private ReportFilter filter(LocalDate dateFrom, LocalDate dateTo, Long unitId, int limit) {
        return ReportFilter.builder()
                .dateFrom(dateFrom)
                .dateTo(dateTo)
                .unitId(unitId)
                .limit(limit)
                .build();
    }

    private ReportType resolveType(String report) {
        return Arrays.stream(ReportType.values())
                .filter(type -> type.name().equalsIgnoreCase(report))
                .findFirst()
                .or(() -> ReportCatalog.all().stream()
                        .filter(descriptor -> descriptor.getId().equalsIgnoreCase(report))
                        .map(ReportDescriptor::getType)
                        .findFirst())
                .orElseThrow(() -> new ResourceNotFoundException("Informe no encontrado: " + report));
    }

    private void ensureReportAccess(ReportType type) {
        if (type == ReportType.ACCESOS && !isAdmin()) {
            throw new AccessDeniedException("Acceso denegado al informe de accesos");
        }
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }
}
