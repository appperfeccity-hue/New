# 02 — Security Remediation

| | |
|---|---|
| **Date** | 2026-12-05 |
| **Status** | **No security code changed.** Everything in this report is a plan or a recommendation awaiting the owner. |

## 1. N-01 / R-03 — Data-level authorization on Project and TPS records

| Field | Content |
|---|---|
| Finding ID | N-01 (data-level permissions), R-03 (sequential document ids) |
| Original audit reference | Report 4 (N-01, R-03); Report 5 §4 observations; Report 7 P1-4 |
| Root cause | `AccessRules` authorizes by role and URL namespace only. Neither `ProjectController`/`ProjectQueryService` nor `TpsController` checks any relation between the authenticated user and the record. `project_configuration.created_by` is stored but not used for authorization. Document ids `TPS-yyyyMMdd-NNNNN` are predictable |
| Evidence | Live baseline 01 §2.2: Consultant B read A's project detail and project list, plus the TPS metadata and PDF through both `/api/tps/documents/{id}/content` and `/api/project/projects/{id}/tps/{doc}/content` (all HTTP 200) |
| Actual correction | **None.** Blocked on a business decision |
| Files changed | None |
| Tests added / executed | None added. Evidence is the live probe (executed) |
| Verification result | Defect **confirmed**, not corrected |
| Remaining risk | Any Consultant can read every project and every TPS, including site name and address |

### 1.1 Decision required (C-09 / TR-30)

**The question is: which Consultant(s) may read, change and download a given project and its TPS?** The code has no
rule for this. Answering it by assumption would create a business rule, so it is not implemented.

| Option | Behaviour | Data needed | Consequences |
|---|---|---|---|
| **S-A** Creator only | Only `created_by` may read, change and download; Admin is decided separately | Existing `created_by` | Simple. A colleague cannot take over a project unless there is a reassignment function, which would be a new function needing approval |
| **S-B** Team / branch scope | Consultants see projects of their team | New team membership data in `security` and a team on the project | Needs a team model that no governing document defines. **Risk of inventing a new business concept** |
| **S-C** Explicit assignment | Project has an assigned Consultant (initially the creator), reassignable by Admin | New column in `project` | Flexible; adds a reassignment workflow that must be specified |
| **S-D** Status quo, explicitly accepted | All Consultants see all projects | None | No code change; the risk is accepted in writing |

**Recommendation (not a decision): S-A now, keeping the option to move to S-C.** It uses data the project module
already owns and adds no concept.

### 1.2 Implementation shape (for any of S-A / S-C), respecting module ownership

- **No new business authority.** Project Truth already owns the project ↔ TPS association
  (`project.project_tps_document`, C-01), so **project** is the module that decides who may reach a TPS.
- **TPS download path.** Serve TPS content only through `GET /api/project/projects/{id}/tps/{doc}/content`, after
  project's ownership check. Restrict or remove the direct `/api/tps/documents/**` endpoints from Consultant access.
  The `tps` module must not call `project`: the dependency direction is project → tps, and a reverse call would break
  the approved graph (G4 §11.1).
- **Not found, not forbidden.** Records the user may not see are answered with 404, so that they cannot be enumerated.
- **Ids.** Non-sequential ids (R-03) are defence in depth only and do not replace the check. Changing the id format
  touches A-21, which awaits approval.
- **Tests.** A two-Consultant integration test covering read, list, change, lifecycle and TPS download, plus a role
  matrix extension.

## 2. Authentication (D-09) — current state

| Aspect | Current | Assessment |
|---|---|---|
| Mechanism | HTTP Basic, stateless, CSRF disabled (A-22, REQUIRES APPROVAL) | Credentials are sent on every request. Acceptable only over TLS, and only for a pilot |
| User source | `wallcraft.security.bootstrap-users` configuration, BCrypt-hashed into `security.app_user` | No user lifecycle: create, disable, reset or expiry |
| Lockout / throttling | None. Audit probe P-5: six wrong passwords, then success | Brute force is not limited |
| MFA, password policy | None | — |
| Session revocation | Not applicable (stateless); a password change is the only revocation | — |
| Dev credentials | dev profile only (`admin/admin`, …) | Must never reach production |
| DB password fallback (DB-5) | `application.yml:7` defaults to `wallcraft` | Should fail fast outside dev |

## 3. Logging (D-06, D-07) — security-relevant part

Only `BootstrapUsers` logs. Failed logins, authorization refusals, lifecycle transitions (approve, protect) and TPS
generation are not logged, and errors carry no correlation id.

**Proposal (not implemented).** Log these events at INFO/WARN with user, project id and outcome, and add an MDC
correlation id via a servlet filter.

The **audit trail** itself (what is retained, for how long, for whom) waits on Q-07 and is not proposed here.

## 4. Production authentication recommendation — **for owner approval, presented separately**

This is a recommendation only. Choosing the identity provider and the policies is an owner and architecture decision.

| Option | Description | Pros | Cons |
|---|---|---|---|
| **AUTH-1** Harden current Basic | Keep Basic; add DB-managed users, lockout/backoff, password policy, admin user screens | Smallest change | Credentials on every request; MFA and SSO must be built in-house; the user lifecycle is ours to maintain |
| **AUTH-2** Server session + form login | Session cookie, CSRF re-enabled, lockout | Standard for a browser SPA on the same origin | Stateful sessions; still in-house user lifecycle |
| **AUTH-3** OpenID Connect with an external identity provider | Spring Security OAuth2 Login (BFF) or Resource Server with JWTs; roles mapped from IdP groups to ADMIN/DESIGNER/CONSULTANT | MFA, lockout, password policy and user lifecycle delegated to the IdP; SSO; auditable | Needs an IdP choice and hosting; role mapping must be specified; more setup |

**Recommendation:** **AUTH-3** for production, with the BFF pattern (session cookie toward the SPA, tokens kept
server-side) and roles taken from IdP groups. AUTH-1 is acceptable only as a time-boxed pilot measure.

In every option:
- `AccessRules` stays the single role matrix;
- the dev bootstrap users stay dev-only;
- DB-5 is fixed (no default password outside dev).

**Decisions required from the owner:**
1. Mechanism (AUTH-1/2/3).
2. Identity provider, if AUTH-3.
3. Lockout and password policy, if AUTH-1/2.
4. Who administers users.
5. Whether Admin may read all projects. This interacts with §1.1.
