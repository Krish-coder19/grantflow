# GrantFlow – Design-to-Code Traceability

How the implementation maps to Lab Assignments 1–7 (Team T084).
Backend package root: `backend/src/main/java/in/lnmiit/grantflow/`.

## 1. Classes (A4 §1.3 / A6 Fig. 1A–1B)

All 20 analysis classes exist with the A4 attribute names and types. The A4 operations are methods on the entities. Operations that need infrastructure, such as `login()` and `download()`, are realised in the service named in the right-hand column.

| # | A4 class | Java class | Notes |
|---|---|---|---|
| 1 | User «abstract» | `auth/User` | JOINED inheritance; `login()`, `updateProfile()`; `logout()` → `AuthService`, `getNotifications()` → `NotificationService` |
| 2 | Applicant | `auth/Applicant` | + `rollNo`, `category` (decision: students allowed), `employeeId` optional |
| 3 | Reviewer | `auth/Reviewer` | `viewAssignments / declareConflict / submitReview` → `ReviewService` |
| 4 | GrantAdministrator | `auth/GrantAdministrator` | `publishCall` → `GrantCallService.open`, `assignReviewer` → `ReviewService.assign`, `recordDecision` → `DecisionService.record` |
| 5 | FinanceOfficer | `auth/FinanceOfficer` | `verifyFundAvailability / allocateFunds / releaseDisbursement` → `FundService` |
| 6 | GrantCall | `grantcall/GrantCall` | `isOpen()`, `checkEligibility(a)`, `open()`, `close()` + `eligibilityCriteria`, `eligibleApplicants` |
| 7 | Application | `application/Application` | `saveDraft / validate / submit / withdraw / updateStatus` (State Diagram 01) + `objectives`, `methodology`, `mentor`, `reviewRound` |
| 8 | CoInvestigator | `application/CoInvestigator` | `updateDetails()`, `validateEmail()` |
| 9 | Budget | `application/Budget` | `addItem / removeItem / calculateTotal / validateAgainstCap` |
| 10 | BudgetItem | `application/BudgetItem` | `updateAmount`, `getAmount` |
| 11 | Document | `document/Document` | `upload()`, `validateFormat()`; `download/delete` → `DocumentService` |
| 12 | ReviewAssignment | `review/ReviewAssignment` | `accept / decline / markCompleted / isOverdue` (State Diagram 02) + `round` |
| 13 | Review | `review/Review` | `addScore / computeOverallScore / saveDraft / submit` |
| 14 | EvaluationCriterion | `grantcall/EvaluationCriterion` | `isValidScore`, `getWeightedScore` |
| 15 | CriterionScore | `review/CriterionScore` | `setScore`, `getWeightedScore` |
| 16 | Decision | `decision/Decision` | `record / isApproved / finalizeDecision` |
| 17 | FundPool | `fund/FundPool` | `getAvailableBalance / hasSufficientFunds / reserve / refund` |
| 18 | FundAllocation | `fund/FundAllocation` | `create / validate / approve / generateSanctionOrder / close` (State Diagram 03) |
| 19 | Disbursement | `fund/Disbursement` | `schedule / release / cancel` |
| 20 | Notification | `notification/Notification` | `send()` (in-app), `markAsRead()` |

### Added classes (agreed discrepancy fixes)

| Class | Why |
|---|---|
| `auth/FacultyMentor` | FR-013 / UC-005 needs a mentor role (A4 left it out as a Could-Have) |
| `auth/InstituteManagement` | FR-046 / US-014 management dashboards |
| `application/MentorEndorsement` | Stores the endorsement / comments (FR-013) |
| `fund/UtilizationRecord` | A2 §16 entity, required by FR-028 / FR-029 / BR-008 |
| `progress/ProgressUpdate` | A2 §16 entity, required by FR-032 / 033 / 037 |
| `progress/Milestone` | FR-034 milestone tracking |
| `progress/FinalReport` | FR-035 / 036, needed for closure (FR-031, BR-011) |
| `audit/AuditLog` | FR-025, NFR-007, NFR-020 |

Infrastructure only (not domain classes): `common/id/IdSequence` (readable IDs such as `APP-2026-0042`), DTO records, services, controllers.

### Enumerations (A4 §1.5)
All values are kept. Added: `UserRole.MENTOR / MANAGEMENT`; extra `NotificationType`s for FR-040–042; `DocType.PROGRESS_REPORT / FINAL_REPORT / OTHER`; new `ApplicantCategory`, `EligibilityScope`, `MilestoneStatus`, `FinalReportStatus`.

### Relationships (A4 §3.2)
- **Composition** (cascade + orphan removal): C1 Application–Budget, C2 Budget–BudgetItem, C3 Application–Document, C4 Review–CriterionScore, C5 FundAllocation–Disbursement.
- **Aggregation** (no cascade delete): A1 GrantCall–EvaluationCriterion (many-to-many), A2 Application–CoInvestigator, A3 FundPool–FundAllocation.
- **Associations S1–S12**: foreign keys with the A4 multiplicities. S8 is relaxed to `[0..*]` because every decision is kept (decision 3).
- **Dependencies D1–D7**: method calls in the services, e.g. D1 `ApplicationService.submit` → `NotificationService.notify`.

## 2. Components (A5 §3 / A6 §2.3)

| A5 component | Package | Provided interface |
|---|---|---|
| Web UI | `frontend/` (React) | – |
| API Controller Layer | `*Controller` classes + `config/SecurityConfig` | IGrantFlowAPI (`/api/**`, Swagger at `/swagger-ui.html`) |
| Auth & Access Control | `auth/` | IAuthentication |
| Grant Call Management | `grantcall/` | IGrantCall |
| Application Management | `application/` | IApplication |
| Document Management | `document/` | IDocument (+ `FileStoreService` = IFileStore) |
| Review Management | `review/` | IReview |
| Decision Management | `decision/` | IDecision |
| Fund Management | `fund/` | IFund (+ `PaymentGateway` = IPayment, stubbed) |
| Notification Service | `notification/` | INotify (in-app only; no SMTP – decision 7) |
| Data Access Layer | `*Repository` interfaces (Spring Data JPA) | IRepository → MySQL |
| (added) Progress | `progress/` | FR-031..037 |
| (added) Reports | `report/` | FR-043..047 |

## 3. Functional requirements

| FR | Where enforced (backend) | Endpoint | UI screen | Test |
|---|---|---|---|---|
| 001 Login | `AuthService.login` | POST /api/auth/login | Login | AuthAndAdminApiTest.loginAndFailure |
| 002 Auth failure | generic message `LOGIN_FAILED` | ″ | Login | ″ |
| 003 Logout | `TokenRevocationList` | POST /api/auth/logout | top bar | .logout |
| 004 Role assignment | `UserAdminService.update` | PUT /api/users/{id} | Manage Users | .userManagement |
| 005 Role-based access | `@PreAuthorize`, `ApplicationAccess` | all | `RequireAuth`, role nav | many |
| 006 Grant calls | `GrantCallService` | /api/calls | Admin → Grant Calls | .grantCalls |
| 007 Create application | `ApplicationService.create` | POST /api/applications | Grant Calls → Start | GrantLifecycleApiTest |
| 008 Application info | `ApplicationService.saveDraft` | PUT /api/applications/{id} | Application form (Details/Team/Budget) | ″ |
| 009 Document upload | `DocumentService.upload` | POST /api/applications/{id}/documents | Documents step | ″ |
| 010 Save draft | `Application.saveDraft` | PUT /api/applications/{id} | Save draft | ″ |
| 011 Edit by status | `Application.isEditable` | PUT (409 otherwise) | Edit button | ″ |
| 012 Submit before deadline | `ApplicationService.submit` | POST …/submit | Review & Submit | ″, .budgetCap |
| 013 Mentor endorsement | `ApplicationService.endorse` | POST …/endorsement | Application (mentor card) | ″ |
| 014 Reviewer assignment | `ReviewService.assign` | POST …/assignments | Reviews & Decision tab | ″ |
| 015 Evaluate | `ReviewService.saveDraft/submit` | PUT/POST /api/assignments/{id}/review | Application Review | ″ |
| 016 Score & comment | `Review.addScore` | ″ | ″ | ″, DomainModelTest.review |
| 017 Recommendation | `Review.submit` | ″ | ″ | ″ |
| 018 Consolidated view | `ReviewService.consolidated` | GET …/reviews/consolidated | Reviews & Decision tab | ″ |
| 019 Request revision | `DecisionService.record(REVISE)` | POST …/decision | ″ | ″ |
| 020 Approve | ″ | ″ | ″ | ″ |
| 021 Reject | ″ | ″ | ″ | .rejection |
| 022 Rejection reason | `Decision.record` | ″ | ″ | .rejection |
| 023 Decision notification | `DecisionService.record` | – | Notifications | ″ |
| 024 Withdraw | `Application.withdraw` | POST …/withdraw | Withdraw button | .withdrawal |
| 025 Approval record | `Decision` rows + `AuditLog` | GET /api/applications/{id} (`decisions`) | Decision history | ″ |
| 026 Fund allocation | `FundService.allocate/approve` | POST /api/allocations, …/approve | Allocate Funds | ″ |
| 027 Installments | `FundService.approve` (tranches) | ″ | Installment schedule | ″ |
| 028 Utilization | `FundService.recordUtilization` | POST /api/allocations/{id}/utilizations | Allocation detail | ″ |
| 029 Budget validation | ″ (≤ allocated) | ″ | ″ | ″ |
| 030 Fund status view | `FundService.fundStatus` | GET …/funds | Funds tab | ″ |
| 031 Grant closure | `ProgressService.closeGrant` | POST …/close | Progress tab | ″ |
| 032 Progress update | `ProgressService.submitUpdate` | POST …/progress | Progress tab | ″ |
| 033 Progress review | `ProgressService.reviewUpdate` | POST /api/progress/{id}/review | Progress tab | ″ |
| 034 Milestones | `ProgressService.*Milestone` | /milestones | Progress tab | ″ |
| 035 Final report | `ProgressService.submitFinalReport` | POST …/final-report | Progress tab | ″ |
| 036 Final report review | `ProgressService.reviewFinalReport` | POST …/final-report/review | Progress tab | ″ |
| 037 Progress history | `ProgressOverviewDto.updates` | GET …/progress | Progress tab | ″ |
| 038 Submission notification | `ApplicationService.submit` | – | Notifications | ″ |
| 039 Assignment notification | `ReviewService.assign` | – | ″ | ″ |
| 040 Decision notification | `DecisionService.record` | – | ″ | ″ |
| 041 Deadline reminder | `ReminderService` (daily 09:00) | POST /api/reports/reminders/run | Admin dashboard button | .grantCalls |
| 042 Disbursement notification | `FundService.release` | – | Notifications | ″ |
| 043 Application report | `ReportService.applicationReport` | GET /api/reports/applications | Reports → Applications | ″ |
| 044 Review report | `ReportService.reviewReport` | GET /api/reports/reviews | Reports → Reviewer activity | ″ |
| 045 Fund utilization report | `ReportService.fundReport` | GET /api/reports/funds | Reports → Fund utilization | ″ |
| 046 Progress summary | `ReportService.progressReport` | GET /api/reports/progress | Reports → Project progress | ″ |
| 047 Admin dashboard | `ReportService.dashboard` | GET /api/reports/dashboard | Dashboard (admin / management) | ″ |

## 4. Business rules

| BR | Enforced in |
|---|---|
| 001 only authenticated applicants create/submit | `ApplicationService.create`, `ApplicationAccess.loadOwned` |
| 002 complete + proposal before submission | `Application.validationErrors()` |
| 003 before the call deadline | `GrantCall.isOpen()` / `isBeforeDeadline()` |
| 004 ≥ 1 completed review before decision | `DecisionService.record` |
| 005 only an administrator decides | `@PreAuthorize("hasRole('ADMIN')")` |
| 006 rejection needs a reason | `Decision.record()` |
| 007 funds only for approved applications | `FundService.allocate` |
| 008 utilization ≤ allocated, allocation ≤ approved | `FundService.recordUtilization`, `FundAllocation.validate()` |
| 009 only finance records disbursement/utilization | `@PreAuthorize("hasRole('FINANCE')")` |
| 010 progress only for active grants | `ProgressService.activeOwned` |
| 011 close only after accepted final report | `ProgressService.closeGrant` |
| 012 reports only for authorised users | `ReportService` `@PreAuthorize` |
| 013 allocation ≤ call funding limit (agreed definition) | `DecisionService.record`, `FundService.checkAmount` |

## 5. Decisions taken on the discrepancies

1. The classes listed in §1 were added. All 20 A4 classes are unchanged in meaning.
2. Applicants can be faculty, students or researchers. `employeeId` is optional, and `rollNo` and `category` were added.
3. Several `Decision` rows can exist per application, e.g. REVISE and later APPROVED. Only APPROVED and REJECTED are final.
4. A reviewer's REVISE recommendation feeds the administrator's decision. Only the administrator returns an application, following A5 State Diagram 01.
5. BR-013 is defined as "an allocation cannot exceed the call's funding limit".
6. Applicants register themselves. All other roles are created by the administrator.
7. Notifications are in-app only. `Channel.EMAIL` is kept in the enum for a future SMTP integration.
8. The database is MySQL. The schema is generated from the entity classes (`ddl-auto=update`).
9. A resubmitted application starts a new review round. Reviewers who completed the previous round are re-assigned and notified ("reviewers re-notified").
10. A reviewer who declines or declares a conflict loses access to the application.
