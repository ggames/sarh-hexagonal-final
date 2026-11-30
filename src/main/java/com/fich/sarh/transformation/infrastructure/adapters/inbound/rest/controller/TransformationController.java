package com.fich.sarh.transformation.infrastructure.adapters.inbound.rest.controller;

import com.fich.sarh.common.WebAdapter;
import com.fich.sarh.common.exceptions.BusinessRuleViolationException;
import com.fich.sarh.transformation.domain.model.Transformation;
import com.fich.sarh.transformation.domain.model.TransformationPdf;
import com.fich.sarh.transformation.domain.model.TransformationPdfUpload;
import com.fich.sarh.transformation.domain.ports.inbound.TransformationApiPort;
import com.fich.sarh.transformation.infrastructure.adapters.inbound.rest.mapper.TransformationRestMapper;
import com.fich.sarh.transformation.infrastructure.adapters.inbound.rest.model.response.TransformationResponse;
import com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.mapper.TransformationMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@WebAdapter
@RestController
@RequiredArgsConstructor
@RequestMapping("/transformation")
public class TransformationController {

    public static final String AES = "AES";
    Logger logger = LoggerFactory.getLogger(TransformationController.class);

    private final TransformationApiPort transformationApiPort;
    private final TransformationMapper mapper;
    private final TransformationRestMapper restMapper;

    @PostMapping("create")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> save(@Valid @RequestBody Transformation request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                restMapper.toTransformationResponse(
                        transformationApiPort.saveTransformation(request)
                )
        );
    }

    @PostMapping(value = "create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> saveWithPdf(
            @Valid @RequestPart("transformation") Transformation request,
            @RequestPart(value = "pdf", required = false) MultipartFile pdf
    ) {
        TransformationPdfUpload upload = toUpload(pdf);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                restMapper.toTransformationResponse(
                        transformationApiPort.saveTransformation(request, upload)
                )
        );
    }

    @GetMapping("all")
    @PreAuthorize("hasAnyRole('USER','ONLY_CONSULT')")
    public List<TransformationResponse> getAll() {
        return transformationApiPort.findAllTransformations().stream()
                .map(restMapper::toTransformationResponse)
                .toList();
    }

    @GetMapping("last")
    @PreAuthorize("hasAnyRole('USER','ONLY_CONSULT')")
    public TransformationResponse getTransformationLast() {
        return restMapper.toTransformationResponse(transformationApiPort.findFirstByOrderDesc());
    }

    @GetMapping(value = "{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('USER','ONLY_CONSULT')")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        TransformationPdf pdf = transformationApiPort.downloadTransformationPdf(id);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.add(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + sanitizeForHeader(pdf.fileName()) + "\"");

        return new ResponseEntity<>(pdf.content(), headers, HttpStatus.OK);
    }

    @DeleteMapping(value = {"{id}", "delete/{id}"})
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> deleteTransformation(@PathVariable Long id) {
        transformationApiPort.deleteTransformation(id);
        return ResponseEntity.ok().body("Resolución de transformación eliminada con éxito");
    }

    private TransformationPdfUpload toUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            return new TransformationPdfUpload(
                    file.getBytes(),
                    file.getOriginalFilename(),
                    file.getContentType()
            );
        } catch (IOException e) {
            throw new BusinessRuleViolationException("No se pudo leer el archivo PDF de la resolución");
        }
    }

    private String sanitizeForHeader(String fileName) {
        String safe = fileName == null ? "resolucion.pdf" : fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!safe.toLowerCase().endsWith(".pdf")) {
            safe += ".pdf";
        }
        return safe;
    }
}
