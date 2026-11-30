package com.fich.sarh.report.domain.ports.inbound;

import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportDescriptor;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public interface ReportApiPort {

    List<ReportDescriptor> catalog();

    ReportData generate(ReportType type, ReportFilter filter);

    void export(ReportType type, ReportFilter filter, OutputStream out) throws IOException;
}
