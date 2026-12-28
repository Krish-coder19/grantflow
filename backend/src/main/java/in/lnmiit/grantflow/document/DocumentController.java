/*
 * ======================================================================
 * FILE: DocumentController.java
 * REST endpoints for documents: upload (multipart form), download, delete.
 * ======================================================================
 */
package in.lnmiit.grantflow.document;

import in.lnmiit.grantflow.auth.security.CurrentUser;
import in.lnmiit.grantflow.common.enums.DocType;
import in.lnmiit.grantflow.document.dto.DocumentDto;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/** HTTP layer for documents. */
@RestController
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    /** POST /api/applications/{id}/documents - multipart upload with fields "file" and "docType". */
    @PostMapping(value = "/api/applications/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentDto upload(@PathVariable String id, @RequestParam("file") MultipartFile file,
                              @RequestParam("docType") DocType docType) {
        return service.upload(id, file, docType, CurrentUser.get());
    }

    /**
     * GET /api/documents/{id}/download - streams the file; Content-Disposition "inline" lets
     * the browser show PDFs/images directly. The media type is guessed from the file name.
     */
    @GetMapping("/api/documents/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable String id) {
        DocumentService.DownloadedFile f = service.download(id, CurrentUser.get());
        MediaType type = MediaTypeFactory.getMediaType(f.fileName()).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(f.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(f.resource());
    }

    /** DELETE /api/documents/{id} - owner removes a document while the application is editable. */
    @DeleteMapping("/api/documents/{id}")
    public void delete(@PathVariable String id) {
        service.delete(id, CurrentUser.get());
    }
}
