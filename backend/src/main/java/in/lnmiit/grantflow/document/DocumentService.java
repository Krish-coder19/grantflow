/*
 * ======================================================================
 * FILE: DocumentService.java
 * Business logic for documents (component IDocument, FR-009):
 * - upload: only the owner; normal documents only while the application is editable,
 *   progress/final reports only while the project is funded. The file name is cleaned,
 *   type/size checked with validateFormat(), then the bytes are saved to disk.
 * - download: anyone allowed to view the application (incl. assigned reviewers).
 * - delete: only the owner while editable; removes the DB row and the file.
 * ======================================================================
 */
package in.lnmiit.grantflow.document;

import in.lnmiit.grantflow.application.Application;
import in.lnmiit.grantflow.application.ApplicationAccess;
import in.lnmiit.grantflow.auth.security.AuthUser;
import in.lnmiit.grantflow.common.enums.AppStatus;
import in.lnmiit.grantflow.common.enums.DocType;
import in.lnmiit.grantflow.common.error.BusinessException;
import in.lnmiit.grantflow.common.id.IdGenerator;
import in.lnmiit.grantflow.document.dto.DocumentDto;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.EnumSet;
import java.util.Locale;

/** IDocument - upload, format check, download and delete (FR-009, UC-004 / UC-007). */
@Service
@RequiredArgsConstructor
public class DocumentService {

    /** Report documents can be added while the project is funded (FR-032, FR-035). */
    private static final EnumSet<DocType> REPORT_TYPES = EnumSet.of(DocType.PROGRESS_REPORT, DocType.FINAL_REPORT);
    private static final EnumSet<AppStatus> FUNDED = EnumSet.of(AppStatus.FUND_ALLOCATED, AppStatus.IN_PROGRESS);

    private final ApplicationAccess access;
    private final DocumentRepository documents;
    private final FileStoreService fileStore;
    private final IdGenerator ids;

    /** Document.upload() - stores the file and links it to the application. */
    @Transactional
    public DocumentDto upload(String applicationId, MultipartFile file, DocType docType, AuthUser u) {
        Application a = access.loadOwned(applicationId, u);
        if (REPORT_TYPES.contains(docType)) {
            if (!FUNDED.contains(a.getStatus())) {
                throw BusinessException.conflict("Report documents can be uploaded only for a funded project.");
            }
        } else if (!a.isEditable()) {
            throw BusinessException.conflict("Documents can be changed only while the application is a draft or returned for revision.");
        }
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("Choose a file to upload.");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String name = original.replaceAll("[\\\\/:*?\"<>|]", "_");
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";

        Document d = new Document();
        d.setDocumentId(ids.next("DOC"));
        d.setFileName(name);
        d.setFileType(ext);
        d.setFileSizeKB((int) Math.max(1, (file.getSize() + 1023) / 1024));
        d.setDocType(docType);
        if (!d.validateFormat()) { // validateFormat() before anything is stored
            throw BusinessException.badRequest("File type/format is not supported.",
                    java.util.List.of("Allowed: " + String.join(", ", Document.ALLOWED_TYPES) + "; maximum 10 MB."));
        }
        try {
            d.setStoragePath(fileStore.save(applicationId, d.getDocumentId() + (ext.isEmpty() ? "" : "." + ext), file.getInputStream()));
        } catch (IOException e) {
            throw BusinessException.badRequest("The file could not be read.");
        }
        d.upload();
        d.setApplication(a);
        // save() first: with an assigned id it merges and returns the managed copy, which is then added to the
        // application. Adding the unsaved object to the cascading collection as well would register two
        // different Document#id instances in the session (NonUniqueObjectException on MySQL).
        Document saved = documents.save(d);
        a.addDocument(saved);
        return DocumentDto.from(saved);
    }

    /** Document.download() : File - anyone allowed to view the application (reviewers via D5 «use»). */
    @Transactional(readOnly = true)
    public DownloadedFile download(String documentId, AuthUser u) {
        Document d = documents.findById(documentId).orElseThrow(() -> BusinessException.notFound("Document", documentId));
        access.loadForView(d.getApplication().getApplicationId(), u);
        return new DownloadedFile(d.getFileName(), fileStore.load(d.getStoragePath()));
    }

    /** Document.delete() - only while the application is editable. */
    @Transactional
    public void delete(String documentId, AuthUser u) {
        Document d = documents.findById(documentId).orElseThrow(() -> BusinessException.notFound("Document", documentId));
        Application a = access.loadOwned(d.getApplication().getApplicationId(), u);
        if (!a.isEditable()) {
            throw BusinessException.conflict("Documents can be changed only while the application is a draft or returned for revision.");
        }
        a.getDocuments().remove(d);
        fileStore.delete(d.getStoragePath());
    }

    /** File name + file content returned to the controller for download. */
    public record DownloadedFile(String fileName, Resource resource) {
    }
}
