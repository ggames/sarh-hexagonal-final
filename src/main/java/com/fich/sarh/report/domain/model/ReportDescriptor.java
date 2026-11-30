package com.fich.sarh.report.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class ReportDescriptor {

    private final String id;
    private final ReportType type;
    private final String title;
    private final String description;
    private final boolean dateRangeSupported;
    private final boolean unitFilterSupported;
}
