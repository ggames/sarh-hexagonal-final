package com.fich.sarh.transformation.application.usecases;

import com.fich.sarh.common.UseCase;
import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.position.domain.ports.inbound.PositionApiPort;
import com.fich.sarh.transformation.domain.model.Transformation;
import com.fich.sarh.transformation.domain.model.TransformationPdf;
import com.fich.sarh.transformation.domain.model.TransformationPdfUpload;
import com.fich.sarh.transformation.domain.ports.inbound.TransformationApiPort;
import com.fich.sarh.transformation.domain.ports.outbound.TransformationPdfStoragePort;
import com.fich.sarh.transformation.domain.ports.outbound.TransformationSpiPort;
import jakarta.transaction.Transactional;
import org.springframework.context.annotation.Lazy;

import java.util.List;

@UseCase
public class TransformationUseCases implements TransformationApiPort {

    private final TransformationSpiPort transformationSpiPort;
    private final PositionApiPort positionApiPort;
    private final TransformationPdfStoragePort pdfStoragePort;

    public TransformationUseCases(
            TransformationSpiPort transformationSpiPort,
            @Lazy PositionApiPort positionApiPort,
            TransformationPdfStoragePort pdfStoragePort
    ) {
        this.transformationSpiPort = transformationSpiPort;
        this.positionApiPort = positionApiPort;
        this.pdfStoragePort = pdfStoragePort;
    }

    @Override
    public List<Transformation> findAllTransformations() {
        return transformationSpiPort.findAllTransformations();
    }

    @Override
    public Transformation findTransformationById(Long id) {
        return transformationSpiPort.findTransformationById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transformación"));
    }

    @Override
    public Transformation findByResolutionNumber(String resolutionNumber) {
        return transformationSpiPort.findByResolutionNumber(resolutionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Transformación"));
    }

    @Override
    public Transformation findFirstByOrderDesc() {
        return transformationSpiPort.findFirstByOrderDesc()
                .orElseThrow(() -> new ResourceNotFoundException("Transformación"));
    }

    @Override
    @Transactional
    public Transformation saveTransformation(Transformation transformation) {
        validateResolutionNotExists(transformation);
        return transformationSpiPort.saveTransformation(transformation);
    }

    @Override
    @Transactional
    public Transformation saveTransformation(Transformation transformation, TransformationPdfUpload pdfUpload) {
        validateResolutionNotExists(transformation);

        String storedPath = null;
        try {
            if (pdfUpload != null) {
                storedPath = pdfStoragePort.storePdf(pdfUpload);
                transformation.setPdfPath(storedPath);
                transformation.setPdfFileName(safeFileName(pdfUpload.originalFileName()));
                transformation.setPdfContentType(normalizeContentType(pdfUpload.contentType()));
            }
            return transformationSpiPort.saveTransformation(transformation);
        } catch (RuntimeException ex) {
            if (storedPath != null) {
                pdfStoragePort.deletePdf(storedPath);
            }
            throw ex;
        }
    }

    @Override
    public TransformationPdf downloadTransformationPdf(Long id) {
        Transformation transformation = findTransformationById(id);
        if (!transformation.hasPdf()) {
            throw new ResourceNotFoundException("La transformación no tiene PDF adjunto");
        }
        String fileName = transformation.getPdfFileName() == null || transformation.getPdfFileName().isBlank()
                ? "resolucion-" + id + ".pdf"
                : transformation.getPdfFileName();
        return new TransformationPdf(
                pdfStoragePort.readPdf(transformation.getPdfPath()),
                fileName,
                normalizeContentType(transformation.getPdfContentType())
        );
    }

    @Override
    @Transactional
    public Transformation updateTransformation(Long id, Transformation request) {
        return transformationSpiPort.updateTransformation(id, request);
    }

    @Override
    public boolean existByResolutionNumber(String resolutionNumber) {
        return transformationSpiPort.existByResolutionNumber(resolutionNumber);
    }

    @Override
    @Transactional
    public void deleteTransformation(Long id) {
        Transformation existing = transformationSpiPort.findTransformationById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resolución de transformación no encontrada con ID: " + id));

        if (positionApiPort.existsByTransformationId(id)) {
            throw new BusinessRuleViolationException("No se puede eliminar la resolución de transformación porque está asociada a uno o más cargos.");
        }

        transformationSpiPort.deleteTransformation(id);
        pdfStoragePort.deletePdf(existing.getPdfPath());
    }

    private void validateResolutionNotExists(Transformation transformation) {
        if (transformation != null && transformation.getResolutionNumber() != null
                && transformationSpiPort.existByResolutionNumber(transformation.getResolutionNumber())) {
            throw new BusinessRuleViolationException("La resolución de transformación ingresada ya existe");
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null || contentType.isBlank()
                || "application/octet-stream".equalsIgnoreCase(contentType)) {
            return "application/pdf";
        }
        return contentType;
    }

    private String safeFileName(String originalFileName) {
        if (originalFileName == null || originalFileName.isBlank()) {
            return "resolucion.pdf";
        }
        String sanitized = originalFileName.replace("\\", "/");
        sanitized = sanitized.substring(sanitized.lastIndexOf('/') + 1)
                .replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!sanitized.toLowerCase().endsWith(".pdf")) {
            sanitized += ".pdf";
        }
        return sanitized.length() > 120 ? sanitized.substring(sanitized.length() - 120) : sanitized;
    }
}
