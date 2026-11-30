package com.fich.sarh.report.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReportFilter {

    private LocalDate dateFrom;
    private LocalDate dateTo;
    private Long unitId;

    @Builder.Default
    private int limit = 1000;
}
