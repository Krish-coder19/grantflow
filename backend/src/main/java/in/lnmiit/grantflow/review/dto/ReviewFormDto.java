/*
 * ======================================================================
 * FILE: ReviewFormDto.java
 * DTO returned by the review form endpoints: the assignment, the criteria to score and
 * the saved review (draft or submitted).
 * ======================================================================
 */
package in.lnmiit.grantflow.review.dto;

import in.lnmiit.grantflow.grantcall.dto.CriterionDto;

import java.util.List;

/** Everything the reviewer's evaluation screen needs (UC-007 steps 3-4). */
public record ReviewFormDto(AssignmentDto assignment, List<CriterionDto> criteria, ReviewDto review) {
}
