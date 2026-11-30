package com.fich.sarh.report.application.usecases;

import com.fich.sarh.common.UseCase;
import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportDescriptor;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;
import com.fich.sarh.report.domain.ports.inbound.ReportApiPort;
import com.fich.sarh.report.domain.ports.outbound.ReportDataPort;
import com.fich.sarh.report.domain.ports.outbound.ReportExportPort;
import com.fich.sarh.report.domain.service.ReportCatalog;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

@UseCase
@RequiredArgsConstructor
public class ReportUseCases implements ReportApiPort {

    private final ReportDataPort reportDataPort;
    private final ReportExportPort reportExportPort;

    @Override
    public List<ReportDescriptor> catalog() {
        return ReportCatalog.all();
    }

    @Override
    public ReportData generate(ReportType type, ReportFilter filter) {
        return reportDataPort.load(type, filter);
    }

    @Override
    public void export(ReportType type, ReportFilter filter, OutputStream out) throws IOException {
        reportExportPort.writeExcel(reportDataPort.load(type, filter), out);
    }
}
