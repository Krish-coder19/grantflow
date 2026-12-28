/*
 * ======================================================================
 * FILE: FileStoreService.java
 * Saves, loads and deletes uploaded files on the local disk (component IFileStore).
 * Root folder = grantflow.storage-dir (default ./uploads). Files are stored as
 * uploads/<applicationId>/<documentId>.<ext>. resolve() blocks path tricks like "../"
 * so a request can never read files outside the uploads folder.
 * To store files elsewhere (e.g. cloud storage), only this class needs to change.
 * ======================================================================
 */
package in.lnmiit.grantflow.document;

import in.lnmiit.grantflow.common.error.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** IFileStore - keeps uploaded binaries on disk; Document.storagePath holds the relative path (A6 §2.5). */
@Service
public class FileStoreService {

    private final Path root;

    /** Reads the storage folder from application.yml and creates it if missing. */
    public FileStoreService(@Value("${grantflow.storage-dir:./uploads}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    /** Writes the uploaded bytes to disk and returns the relative path saved in Document.storagePath. */
    public String save(String folder, String storedName, InputStream in) {
        try {
            Path dir = resolve(folder);
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName).normalize();
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            return root.relativize(target).toString().replace('\\', '/');
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "The file could not be stored. Please try again.");
        }
    }

    /** Returns the stored file for download, or 404 if it no longer exists. */
    public Resource load(String storagePath) {
        Path p = resolve(storagePath);
        if (!Files.exists(p)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "The file is no longer available.");
        }
        return new FileSystemResource(p);
    }

    /** Deletes the stored file (ignores errors: the DB row is removed anyway). */
    public void delete(String storagePath) {
        try {
            Files.deleteIfExists(resolve(storagePath));
        } catch (IOException ignored) {
            // the database row is removed anyway; a leftover file is harmless
        }
    }

    /** Turns a relative path into an absolute one and rejects anything outside the root folder. */
    private Path resolve(String relative) {
        Path p = root.resolve(relative).normalize();
        if (!p.startsWith(root)) {
            throw BusinessException.badRequest("Invalid file path.");
        }
        return p;
    }
}
