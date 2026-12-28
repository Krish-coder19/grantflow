/*
 * ======================================================================
 * FILE: ApplicationRequest.java
 * DTO: JSON body of PUT /api/applications/{id} (Save draft). Only sizes/ranges are
 * validated here because drafts may be incomplete; completeness is checked at submit.
 * ======================================================================
 */
package in.lnmiit.grantflow.application.dto;

import in.lnmiit.grantflow.common.enums.BudgetCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * FR-008 application information. Drafts may be incomplete, so only lengths/ranges are checked here;
 * completeness is checked by Application.validate() on submit (BR-002).
 */
public record ApplicationRequest(
        @Size(max = 250) String title,
        @Size(max = 4000) String abstractText,
        @Size(max = 4000) String objectives,
        @Size(max = 4000) String methodology,
        @Size(max = 120) String researchArea,
        @Min(1) @Max(60) Integer durationMonths,
        String mentorId,
        @Size(max = 2000) String budgetJustification,
        @Valid List<BudgetItemRequest> budgetItems,
        @Valid List<CoInvestigatorRequest> coInvestigators) {

    /** One budget line sent from the Budget step (amount must be > 0, year 1-5). */
    public record BudgetItemRequest(
            @NotNull BudgetCategory category,
            @NotBlank @Size(max = 300) String description,
            @NotNull @DecimalMin(value = "0.01", message = "must be greater than zero") BigDecimal amount,
            @Min(1) @Max(5) Integer yearNo) {
    }

    /** One team member sent from the Team step (name and valid e-mail required). */
    public record CoInvestigatorRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email String email,
            @Size(max = 160) String institution,
            @Size(max = 120) String roleInProject) {
    }
}
