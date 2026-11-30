package com.fich.sarh.transformation.domain.model;

public record TransformationPdf(
        byte[] content,
        String fileName,
        String contentType
) {
}
