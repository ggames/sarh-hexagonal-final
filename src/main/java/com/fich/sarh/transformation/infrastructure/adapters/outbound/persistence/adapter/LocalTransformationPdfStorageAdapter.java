package com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.adapter;

import com.fich.sarh.common.PersistenceAdapter;
import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.common.exceptions.ResourceNotFoundException;
import com.fich.sarh.transformation.domain.model.TransformationPdfUpload;
import com.fich.sarh.transformation.domain.ports.outbound.TransformationPdfStoragePort;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.UUID;

@PersistenceAdapter
public class LocalTransformationPdfStorageAdapter implements TransformationPdfStoragePort {

    private static final String PDF_DIRECTORY = "transformation-pdfs";
    private static final byte[] PDF_MAGIC_BYTES = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final Path mediaRoot;
    private final Path pdfRoot;

    public LocalTransformationPdfStorageAdapter(@Value("${media.location:mediafiles}") String mediaLocation) {
        this.mediaRoot = Paths.get(mediaLocation).toAbsolutePath().normalize();
        this.pdfRoot = this.mediaRoot.resolve(PDF_DIRECTORY).normalize();
    }

    @Override
    public String storePdf(TransformationPdfUpload upload) {
        if (upload == null || upload.content() == null || upload.content().length == 0) {
            throw new BusinessRuleViolationException("El archivo PDF de la resolución es obligatorio");
        }
        if (!hasPdfHeader(upload.content())) {
            throw new BusinessRuleViolationException("El archivo de la resolución debe ser un PDF válido");
        }

        try {
            Files.createDirectories(pdfRoot);
            String storedName = UUID.randomUUID() + "_" + sanitizeFileName(upload.originalFileName());
            Path destination = pdfRoot.resolve(storedName).normalize();
            Files.write(destination, upload.content());
            return PDF_DIRECTORY + "/" + storedName;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el PDF de la transformación", e);
        }
    }

    @Override
    public byte[] readPdf(String storedPath) {
        Path path = resolveStoredPath(storedPath);
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("PDF de la transformación no encontrado");
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el PDF de la transformación", e);
        }
    }

    @Override
    public void deletePdf(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolveStoredPath(storedPath));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo eliminar el PDF de la transformación", e);
        }
    }

    private boolean hasPdfHeader(byte[] content) {
        if (content.length < PDF_MAGIC_BYTES.length) {
            return false;
        }
        return Arrays.equals(Arrays.copyOf(content, PDF_MAGIC_BYTES.length), PDF_MAGIC_BYTES);
    }

    private Path resolveStoredPath(String storedPath) {
        Path resolved = mediaRoot.resolve(storedPath).normalize();
        if (!resolved.startsWith(pdfRoot)) {
            throw new BusinessRuleViolationException("Ruta de PDF no válida");
        }
        return resolved;
    }

    private String sanitizeFileName(String originalFileName) {
        String fileName = originalFileName == null ? "" : originalFileName.replace("\\", "/");
        int lastSlash = fileName.lastIndexOf('/');
        if (lastSlash >= 0) {
            fileName = fileName.substring(lastSlash + 1);
        }
        fileName = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (fileName.isBlank()) {
            fileName = "resolucion.pdf";
        }
        if (!fileName.toLowerCase().endsWith(".pdf")) {
            fileName += ".pdf";
        }
        return fileName.length() > 120 ? fileName.substring(fileName.length() - 120) : fileName;
    }
}
