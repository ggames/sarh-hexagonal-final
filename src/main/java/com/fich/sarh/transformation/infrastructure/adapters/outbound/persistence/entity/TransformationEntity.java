package com.fich.sarh.transformation.infrastructure.adapters.outbound.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Builder
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Table(name = "Transformaciones")
public class TransformationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    LocalDate date;

    String resolutionNumber;

    String reason;

    @Column(name = "pdf_path")
    String pdfPath;

    @Column(name = "pdf_file_name")
    String pdfFileName;

    @Column(name = "pdf_content_type")
    String pdfContentType;
}
