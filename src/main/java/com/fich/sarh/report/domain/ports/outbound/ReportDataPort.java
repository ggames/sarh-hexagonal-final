package com.fich.sarh.report.domain.ports.outbound;

import com.fich.sarh.report.domain.model.ReportData;
import com.fich.sarh.report.domain.model.ReportFilter;
import com.fich.sarh.report.domain.model.ReportType;

public interface ReportDataPort {

    ReportData load(ReportType type, ReportFilter filter);
}
