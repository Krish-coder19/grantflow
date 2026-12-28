/*
 * ======================================================================
 * FILE: EndorsementRequest.java
 * DTO: JSON body of POST /api/applications/{id}/endorsement. Comments are required
 * when endorsed=false (checked in ApplicationService.endorse()).
 * ======================================================================
 */
package in.lnmiit.grantflow.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** FR-013 mentor endorsement or comments. */
public record EndorsementRequest(@NotNull Boolean endorsed, @Size(max = 2000) String comments) {
}
