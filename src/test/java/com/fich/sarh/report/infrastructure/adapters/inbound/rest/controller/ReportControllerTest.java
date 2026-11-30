package com.fich.sarh.report.infrastructure.adapters.inbound.rest.controller;

import com.fich.sarh.common.exceptions.GlobalExceptionHandler;
import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;
import com.fich.sarh.report.domain.ports.inbound.ReportApiPort;
import com.fich.sarh.report.domain.service.ReportCatalog;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportControllerTest {

    private final ReportApiPort reportApiPort = mock(ReportApiPort.class);

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ReportController(reportApiPort))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void catalogReturnsReportDescriptors() throws Exception {
        when(reportApiPort.catalog()).thenReturn(ReportCatalog.all());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "admin", null, AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
        try {
            mockMvc.perform(get("/reports/catalog"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(11))
                    .andExpect(jsonPath("$[1].id").value("distribucion-ocupacion"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void nonAdminCannotGenerateAccessReport() throws Exception {
        mockMvc.perform(get("/reports/accesos"))
                .andExpect(status().isForbidden());
    }

    @Test
    void generateUsesReportIdAndQueryParameters() throws Exception {
        ReportData data = ReportData.builder()
                .type(ReportType.OCUPACION_PLANTA)
                .title("Ocupación de la planta")
                .headers(java.util.List.of("Unidad"))
                .rows(java.util.List.of())
                .build();
        when(reportApiPort.generate(eq(ReportType.OCUPACION_PLANTA), any(ReportFilter.class))).thenReturn(data);

        mockMvc.perform(get("/reports/ocupacion-planta")
                        .param("unitId", "7")
                        .param("limit", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Ocupación de la planta"));

        ArgumentCaptor<ReportFilter> captor = ArgumentCaptor.forClass(ReportFilter.class);
        verify(reportApiPort).generate(eq(ReportType.OCUPACION_PLANTA), captor.capture());
        assertThat(captor.getValue().getUnitId()).isEqualTo(7L);
        assertThat(captor.getValue().getLimit()).isEqualTo(25);
    }

    @Test
    void exportReturnsExcelStreamWithAttachmentHeaders() throws Exception {
        byte[] excel = "excel".getBytes(StandardCharsets.UTF_8);
        doAnswer(invocation -> {
            OutputStream out = invocation.getArgument(2);
            out.write(excel);
            return null;
        }).when(reportApiPort).export(any(ReportType.class), any(ReportFilter.class), any(OutputStream.class));

        mockMvc.perform(get("/reports/movimientos/excel"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"movimientos.xlsx\""))
                .andExpect(content().bytes(excel));
    }

    @Test
    void unknownReportReturnsNotFound() throws Exception {
        when(reportApiPort.generate(any(ReportType.class), any(ReportFilter.class)))
                .thenThrow(new com.fich.sarh.common.exceptions.ResourceNotFoundException("Informe no encontrado: nope"));

        mockMvc.perform(get("/reports/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Informe no encontrado")));
    }
}
