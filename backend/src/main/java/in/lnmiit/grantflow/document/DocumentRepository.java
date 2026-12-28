/*
 * ======================================================================
 * FILE: DocumentRepository.java
 * Spring Data JPA repository for Document.
 * ======================================================================
 */
package in.lnmiit.grantflow.document;

import org.springframework.data.jpa.repository.JpaRepository;

/** IRepository for Document (A5 Data Access Layer). */
public interface DocumentRepository extends JpaRepository<Document, String> {
}
