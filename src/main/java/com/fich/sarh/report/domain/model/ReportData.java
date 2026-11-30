package com.fich.sarh.report.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class ReportData {

    private final ReportType type;
    private final String title;
    private final List<String> headers;
    private final List<List<Object>> rows;
    private final int limit;
    private final LocalDateTime generatedAt;
}
