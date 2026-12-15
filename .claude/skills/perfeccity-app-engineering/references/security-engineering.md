# Security Engineering

Module: `security` (`security/api`, `security/internal`). Companion skills: `ecc:springboot-security`, `security-reviewer`, `hunt-springboot` (for reviewing the app's own exposure, white-box, read-only).

## Authentication & authorization

- Follow the project's established auth mechanism (HTTP Basic + BCrypt as currently implemented — confirm in `security/` before changing). Do not swap the auth scheme as part of a feature; that is an architecture decision.
- Role boundaries are enforced server-side. Example established rule: non-GET `/api/product/**` is ADMIN-only. **Do not loosen an existing authorization restriction to make a feature work** — if a role genuinely needs new access, specify it and get approval (Stage 2/3).
- Authorization (who may do what) is distinct from authentication (who you are) and from the business-rule layer (e.g. placement immutability). Placement immutability is a *domain* invariant, not merely an authz check — enforce it in the domain even for otherwise-authorized users.

## API & data security

- Validate and bound all input at the backend; never rely on the frontend for security.
- No secrets in code, migrations, logs, or committed files. Keep credentials in the environment/secret store.
- Follow least privilege for DB roles and object-storage access (`infrastructure`).
- Be careful with Spring Boot exposure: do not expose sensitive Actuator endpoints (`env`, `heapdump`, `shutdown`, etc.) publicly; keep management endpoints locked down. (If reviewing the app's exposure, `hunt-springboot` enumerates these — white-box, against a disposable local copy only.)

## Privacy

- Treat customer/project data as confidential. Do not place personal data (names, emails) into logs, error messages, test fixtures, or any artifact that could be published.
- Never put personal data or credentials into repository-committed files, including this skill's own files.

## When you touch security

1. Confirm whether the change is a feature within the existing model or a change *to* the model (the latter is an architecture decision → Stage 3).
2. Add tests that assert both allow and **deny** paths (an authz test that only checks success is incomplete — `test-engineering.md`).
3. Have the change independently reviewed (Stage 6); security changes are high-blast-radius.
