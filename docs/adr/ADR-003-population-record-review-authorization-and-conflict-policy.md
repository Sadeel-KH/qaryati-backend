# ADR-003: Population Record Review, Authorization and Conflict Policy

- **Status:** Accepted
- **Date:** 2026-12-02
- **Decision Makers:** Qaryati Backend Team

## 1. Context

The Qaryati platform allows users to contribute population data for Palestinian villages. Since population information may come from different sources and historical references, submitted records must undergo a controlled review process before they can be considered verified information.

Allowing every authenticated user to verify or reject population records would weaken data quality and undermine the reliability of the platform. Therefore, the system needs to distinguish between users who contribute population data and users who are authorized to review it.

Furthermore, different contributors or sources may provide different population figures for the same village and reference year. The system must handle these conflicts without silently overwriting existing information or losing historical records.

The platform therefore requires a consistent approach to authorization, record state management, verification, conflict resolution, and auditability.

## 2. Decision

The team adopted a role-based authorization model, domain-level state-transition validation, and a non-destructive superseding policy for population records.

### 2.1 Role-Based Authorization

Authorization is based on user roles and their associated permissions.

**CONTRIBUTOR**

- Can create population records.
- Can update population records while their status is `DRAFT`.
- Cannot verify or reject population records.
- Cannot modify records that have already been reviewed.

**REVIEWER**

- Can verify or reject population records.
- Can review only records whose status is `DRAFT`.
- Cannot bypass domain-level validation rules or perform invalid state transitions.

This separation ensures that population data contribution and review remain distinct responsibilities.

### 2.2 Population Record State Management

Population records follow a controlled lifecycle:

- Newly created records receive the `DRAFT` status by default.
- A `DRAFT` record can transition to either `VERIFIED` or `REJECTED`.
- A previously `VERIFIED` record can transition to `SUPERSEDED` when a newer record for the same village and reference year is verified.
- `VERIFIED`, `REJECTED`, and `SUPERSEDED` records cannot be manually modified or reviewed again.
- Rejected and superseded records remain stored for historical reference and audit purposes.

The permitted state transitions are:

| Current Status | Target Status | Allowed |
|---|---|---|
| DRAFT | VERIFIED | Yes |
| DRAFT | REJECTED | Yes |
| VERIFIED | SUPERSEDED | Yes, automatically |
| VERIFIED | DRAFT | No |
| VERIFIED | REJECTED | No |
| REJECTED | VERIFIED | No |
| REJECTED | DRAFT | No |
| SUPERSEDED | VERIFIED | No |
| SUPERSEDED | REJECTED | No |

### 2.3 Superseding Previously Verified Records

When a new population record is verified for a village and reference year that already has a verified record, the system automatically supersedes the previous verified record.

The following rules apply:

1. Only one population record can remain `VERIFIED` for the same village and reference year.
2. The existing verified record becomes `SUPERSEDED` when a new record for the same village and reference year is successfully verified.
3. The newly verified record becomes the current authoritative population record.
4. Superseded records are retained in the database and remain available for historical reference.
5. Superseded records cannot be modified or reviewed again manually.
6. Both the superseding operation and the new verification are recorded in the shared audit log.
7. Both status changes are performed within the same database transaction to maintain consistency.
8. Database-level uniqueness enforcement prevents multiple active verified records from existing for the same village and reference year, including concurrent verification attempts.

**Example**

| Record | Village | Reference Year | Population | Status |
|---|---|---:|---:|---|
| Previous record | Village 1 | 2020 | 5,000 | SUPERSEDED |
| New record | Village 1 | 2020 | 5,300 | VERIFIED |

This approach ensures that the platform always has one authoritative verified population figure for each village and reference year while preserving previous records and their history.

If a new record is rejected, the existing verified record remains unchanged and continues to be the authoritative record.

### 2.4 Authorization and Domain Validation

The system enforces security at two complementary levels:

- **Application Security:** Role and permission checks determine whether a user is authorized to perform an operation.
- **Domain/Application Logic:** Population record business rules validate whether the requested operation is allowed according to the record's current state.

Both levels are required. Having the appropriate role does not allow a user to bypass the population record lifecycle rules.

### 2.5 Auditability and Historical Traceability

The shared audit module records important population record operations, including:

- Record creation.
- Record updates.
- Record verification.
- Record rejection.
- Automatic superseding of previously verified records.

Audit entries preserve relevant before-and-after values, the responsible actor when available, and the operation timestamp.

Review-related information is also maintained on the population record through reviewer information and review timestamps. This allows the system to distinguish between the current state of a record and its historical sequence of changes.

## 3. Consequences

### 3.1 Positive Consequences

- Separates population data contribution from verification responsibilities.
- Prevents contributors from approving or rejecting their own records.
- Ensures that only authorized reviewers can perform review operations.
- Prevents invalid state transitions.
- Prevents conflicting verified population figures for the same village and reference year.
- Automatically supersedes previous verified records when newer records are approved.
- Preserves historical population information without deleting or overwriting previous records.
- Maintains a clear authoritative population figure for each village and reference year.
- Improves data reliability, integrity, and accountability.
- Provides an audit trail for important population record operations.
- Supports future expansion of roles, permissions, and review workflows.

### 3.2 Negative Consequences

- Requires managing user roles and permissions.
- Introduces additional authorization and domain validation rules.
- Requires authenticated reviewer identity for review operations.
- Adds complexity to the verification workflow because superseding and verification must be coordinated.
- Requires transactional consistency and database-level uniqueness enforcement.
- Requires additional integration tests to validate authorization, state transitions, and concurrent verification scenarios.

## 4. Verification and Testing

The authorization and population record review workflow were verified through API testing using users assigned different roles.

The following tests were performed using a user assigned the `CONTRIBUTOR` role:

| Operation | Expected HTTP Status | Actual HTTP Status |
|---|---:|---:|
| Login | 200 | 200 |
| Get authenticated user (`/auth/me`) | 200 | 200 |
| Create a population record | 201 | 201 |
| Update a DRAFT population record | 200 | 200 |
| Verify a population record as CONTRIBUTOR | 403 | 403 |
| Reject a population record as CONTRIBUTOR | 403 | 403 |

These results confirm that contributors can create and update draft records but cannot perform verification or rejection operations.

Additional testing covers the population record lifecycle, including:

- Successful verification of draft records by authorized reviewers.
- Successful rejection of draft records by authorized reviewers.
- Prevention of modifications to verified and rejected records.
- Prevention of unauthorized review operations.
- Automatic superseding of an existing verified record when a new record for the same village and reference year is verified.
- Preservation of previous records for historical reference.
- Audit logging of population record operations.
- Transactional consistency of the superseding and verification process.

The implemented workflow ensures that the authorization rules, record lifecycle, conflict resolution policy, and audit requirements work together to maintain population data integrity.

## 5. Alternatives Considered

### 5.1 Allow All Authenticated Users to Review Records

**Rejected.**

Allowing every authenticated user to verify or reject population records would weaken the separation of responsibilities and could negatively affect the reliability of population data.

### 5.2 Use Role Checks Only Without Domain State Validation

**Rejected.**

Role-based authorization alone does not prevent invalid state transitions. An authorized reviewer could potentially attempt to review a record that has already been verified, rejected, or superseded.

### 5.3 Use Domain State Validation Only Without Role-Based Authorization

**Rejected.**

Domain validation alone does not establish whether a user has permission to perform a review operation. Contributors could attempt to access review functionality without the required authorization.

### 5.4 Overwrite the Previous Verified Record

**Rejected.**

Overwriting an existing verified record would destroy historical information and weaken the platform's provenance and auditability.

### 5.5 Allow Multiple Verified Records for the Same Village and Reference Year

**Rejected.**

Allowing multiple verified records for the same village and reference year could create conflicting authoritative population figures and make it unclear which value should be used by the platform.

## 6. Final Decision

The team selected a combined approach consisting of:

- Role-based authorization to separate contribution and review responsibilities.
- Domain-level state-transition validation to enforce the population record lifecycle.
- Automatic superseding to resolve conflicts between verified population records.
- Database-level uniqueness enforcement to prevent multiple active verified records for the same village and reference year.
- Transactional execution to maintain consistency during verification and superseding.
- Shared audit logging to preserve historical changes and provide traceability.

This decision establishes a consistent, secure, and non-destructive population record review process. It ensures that verified population information remains reliable, historical records are preserved, and every important operation can be traced.