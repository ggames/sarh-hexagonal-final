package com.fich.sarh.report.application.usecases;

import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportDescriptor;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;
import com.fich.sarh.report.domain.ports.outbound.ReportDataPort;
import com.fich.sarh.report.domain.ports.outbound.ReportExportPort;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportUseCasesTest {

    @Test
    void catalogReturnsAllDescriptors() {
        ReportUseCases useCases = new ReportUseCases(mock(ReportDataPort.class), mock(ReportExportPort.class));

        List<ReportDescriptor> descriptors = useCases.catalog();

        assertThat(descriptors).hasSize(11);
        assertThat(descriptors).extracting(ReportDescriptor::getId)
                .contains("ocupacion-planta", "distribucion-ocupacion", "movimientos", "coste-puntos");
    }

    @Test
    void generateDelegatesToDataPort() {
        ReportDataPort dataPort = mock(ReportDataPort.class);
        ReportUseCases useCases = new ReportUseCases(dataPort, mock(ReportExportPort.class));
        ReportFilter filter = ReportFilter.builder().unitId(3L).build();
        ReportData data = ReportData.builder().type(ReportType.OCUPACION_PLANTA).build();
        when(dataPort.load(ReportType.OCUPACION_PLANTA, filter)).thenReturn(data);

        assertThat(useCases.generate(ReportType.OCUPACION_PLANTA, filter)).isSameAs(data);
        verify(dataPort).load(ReportType.OCUPACION_PLANTA, filter);
    }

    @Test
    void exportLoadsDataAndWritesToOutputStream() throws IOException {
        ReportDataPort dataPort = mock(ReportDataPort.class);
        ReportExportPort exportPort = mock(ReportExportPort.class);
        ReportUseCases useCases = new ReportUseCases(dataPort, exportPort);
        ReportFilter filter = ReportFilter.builder().build();
        ReportData data = ReportData.builder().type(ReportType.MOVIMIENTOS).build();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        when(dataPort.load(ReportType.MOVIMIENTOS, filter)).thenReturn(data);

        useCases.export(ReportType.MOVIMIENTOS, filter, out);

        verify(dataPort).load(ReportType.MOVIMIENTOS, filter);
        verify(exportPort).writeExcel(data, out);
    }
}
