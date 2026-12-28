/*
 * ======================================================================
 * FILE: DocumentDto.java
 * DTO: document metadata sent to the UI (never the storage path on disk).
 * ======================================================================
 */
package in.lnmiit.grantflow.document.dto;

import in.lnmiit.grantflow.common.enums.DocType;
import in.lnmiit.grantflow.document.Document;

import java.time.LocalDate;

/** Document data for screens. */
public record DocumentDto(String documentId, String fileName, String fileType, int fileSizeKB, DocType docType,
                          LocalDate uploadedOn) {

    /** Converts a Document entity to the DTO. */
    public static DocumentDto from(Document d) {
        return new DocumentDto(d.getDocumentId(), d.getFileName(), d.getFileType(), d.getFileSizeKB(), d.getDocType(),
                d.getUploadedOn());
    }
}
