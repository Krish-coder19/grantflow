/*
 * ======================================================================
 * FILE: EligibilityDto.java
 * DTO: answer to "can I apply to this call?" - open, eligible and a message for the user.
 * ======================================================================
 */
package in.lnmiit.grantflow.grantcall.dto;

/** Result of GrantCall.isOpen() + checkEligibility(a) for the logged-in applicant. */
public record EligibilityDto(boolean open, boolean eligible, String message) {
}
