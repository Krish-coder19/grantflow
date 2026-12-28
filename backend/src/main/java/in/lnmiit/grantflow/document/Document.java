/*
 * ======================================================================
 * FILE: Document.java
 * Entity: metadata of an uploaded file (name, type, size, kind, upload date, storagePath).
 * The file itself is stored on disk by FileStoreService under ./uploads/<applicationId>/;
 * only the path is stored in the database.
 * ALLOWED_TYPES and MAX_SIZE_KB define what can be uploaded - change them here to allow
 * other file types or sizes (also check spring.servlet.multipart.max-file-size).
 * ======================================================================
 */
package in.lnmiit.grantflow.document;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.common.enums.DocType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Set;

/**
 * A4 class 11 - Document. File uploaded with an application. The binary lives in file storage (IFileStore);
 * this class keeps the metadata and storagePath (A6 §1.3).
 */
@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
public class Document {

    public static final Set<String> ALLOWED_TYPES = Set.of("pdf", "doc", "docx", "xls", "xlsx", "png", "jpg", "jpeg");
    public static final int MAX_SIZE_KB = 10 * 1024;

    @Id
    @Column(length = 20)
    private String documentId;

    @Column(nullable = false, length = 255)
    private String fileName;

    /** File extension in lower case, e.g. "pdf". */
    @Column(nullable = false, length = 10)
    private String fileType;

    private int fileSizeKB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private DocType docType;

    private LocalDate uploadedOn;

    @Column(nullable = false, length = 500)
    private String storagePath;

    /** C3: owned by exactly one Application. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private Application application;

    /** + upload() : void - stamps the upload date; the bytes are written by FileStoreService. */
    public void upload() {
        this.uploadedOn = LocalDate.now();
    }

    /** + validateFormat() : Boolean - supported type and at most 10 MB. */
    public Boolean validateFormat() {
        return fileType != null && ALLOWED_TYPES.contains(fileType.toLowerCase())
                && fileSizeKB > 0 && fileSizeKB <= MAX_SIZE_KB;
    }

    // + download() : File and + delete() : void are realised by DocumentService (they need the file store).
}
