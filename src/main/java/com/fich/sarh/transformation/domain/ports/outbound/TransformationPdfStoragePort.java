package com.fich.sarh.transformation.domain.ports.outbound;

import com.fich.sarh.transformation.domain.model.TransformationPdfUpload;

public interface TransformationPdfStoragePort {

    String storePdf(TransformationPdfUpload upload);

    byte[] readPdf(String storedPath);

    void deletePdf(String storedPath);
}
