package com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.adapter;

import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.transformation.domain.model.TransformationPdfUpload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalTransformationPdfStorageAdapterTest {

    @TempDir
    Path tempDir;

    @Test
    void storesReadsAndDeletesPdfUsingSafeFileName() throws Exception {
        LocalTransformationPdfStorageAdapter adapter =
                new LocalTransformationPdfStorageAdapter(tempDir.toString());
        byte[] content = "%PDF-1.4\nresolución\n%%EOF".getBytes(StandardCharsets.UTF_8);

        String storedPath = adapter.storePdf(
                new TransformationPdfUpload(content, "../../resolución.pdf", "application/pdf")
        );

        assertThat(storedPath).startsWith("transformation-pdfs/").endsWith("_resoluci_n.pdf");
        assertThat(adapter.readPdf(storedPath)).isEqualTo(content);
        assertThat(Files.isRegularFile(tempDir.resolve(storedPath))).isTrue();

        adapter.deletePdf(storedPath);
        assertThat(Files.exists(tempDir.resolve(storedPath))).isFalse();
    }

    @Test
    void rejectsFileWithoutPdfHeader() {
        LocalTransformationPdfStorageAdapter adapter =
                new LocalTransformationPdfStorageAdapter(tempDir.toString());
        byte[] content = "not a pdf".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> adapter.storePdf(
                new TransformationPdfUpload(content, "resolucion.pdf", "application/pdf")
        )).isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("PDF válido");
    }

    @Test
    void rejectsPathOutsidePdfDirectory() throws Exception {
        LocalTransformationPdfStorageAdapter adapter =
                new LocalTransformationPdfStorageAdapter(tempDir.toString());
        Path outside = tempDir.resolve("secret.txt");
        Files.write(outside, "%PDF-1.4".getBytes(StandardCharsets.US_ASCII));

        assertThatThrownBy(() -> adapter.readPdf("../secret.txt"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Ruta de PDF no válida");
    }
}
