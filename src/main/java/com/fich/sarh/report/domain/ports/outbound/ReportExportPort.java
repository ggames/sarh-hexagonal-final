package com.fich.sarh.report.domain.ports.outbound;

import com.fich.sarh.report.domain.model.ReportData;

import java.io.IOException;
import java.io.OutputStream;

public interface ReportExportPort {

    void writeExcel(ReportData data, OutputStream out) throws IOException;
}
