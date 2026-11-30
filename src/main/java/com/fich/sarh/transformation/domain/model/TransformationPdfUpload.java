package com.fich.sarh.transformation.domain.model;

public record TransformationPdfUpload(
        byte[] content,
        String originalFileName,
        String contentType
) {
}
