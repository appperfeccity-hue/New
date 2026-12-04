# ADR AB-01: Enforcing Product Role immutability at Design publication (Product Role lock)

| | |
|---|---|
| **Status** | **PROPOSED — ARCHITECTURE APPROVAL REQUIRED.** Not approved. Not implemented. |
| **Date** | 2026-12-04 |
| **Enforces** | G2-R5 (approved business rule), G2-R5b locked case (approved business rule) |
| **Does not decide** | Any business rule. G2-R10, Q-ROLE-1, Q-ROLE-2, MIG-01, MIG-02, A-11 and Q-16 remain open. |
| **Related** | `docs/contracts/g2-amendment-primary-product-role-v1.0.md`; `docs/compliance/product-role-assessment-v1.1.md` |

## 1. Context

### 1.1 Approved business rules this ADR must enforce (not re-opened here)

- Admin exclusively controls the Product Role; Product Truth exclusively owns and persists it (G2-R4, G2-R5).
- The role must be assigned before the SKU's first use in a published Design (G2-R5, G2-R5b point 4).
- The role becomes immutable once the SKU is referenced in a published Design. Later changes are rejected. No
  override workflow (G2-R5).
- Removing PRIMARY permission after that point is rejected (G2-R5b).

### 1.2 Enforcement gap

The checks above run in the **product module**, but the fact that triggers them ("referenced in a published Design")
is owned by the **design module**.

| Constraint | Source |
|---|---|
| `product` may depend only on `infrastructure :: api` | `product/package-info.java`, L3 §9.3 |
| `design` may depend on `product :: api` | `design/package-info.java` |
| `ProductQueryApi` is read-only: "no consumer can create or change a SKU or its permitted classification" | `ProductQueryApi` Javadoc (DR-10, AC-02, AC-38) |
| Authority direction Product Truth → Design → Project → BOM Calculation → TPS; no reverse dependency | Owner brief §5 |

So Product cannot ask Design which SKUs are published, and no consumer can tell Product to record anything. This is an
**implementation and architecture gap**, not an open business question.

## 2. Decision drivers

1. Product Truth stays the sole authority for role state, including the lock.
2. No reverse dependency and no new module dependency.
3. No window in which a role can change after publication (G2-R5 says changes are *rejected*, not detected later).
4. Publication and lock are consistent: never a published design without locks, never a lock without a committed
   publication.
5. The smallest change to the approved API surface.

## 3. Proposed decision

### 3.1 Flow

1. **Design** detects publication: `DesignService.publish(designId)`, inside its existing transaction.
2. Design calls a new product API operation, **`ProductRoleLockApi.lockForPublication(...)`**, passing the skuIds
   the design references (scope in §3.4).
3. **Product** validates and persists the lock in its own schema, and returns the locked roles.
4. Design runs its role-dependent publication validation (PANEL-only counting, completeness, Reference BOM) **using
   the roles returned by the lock call**, then commits the publication.
5. Product remains the sole authority. Design cannot set, change or clear a role, and cannot release a lock.

### 3.2 API (new, in `product :: api`)

```java
/** Product-owned lock of Product Roles at Design publication (G2-R5). The only write operation exposed to consumers. */
public interface ProductRoleLockApi {

    /**
     * Locks the Product Role of each given SKU, or confirms an existing lock. Validates every SKU first and changes
     * nothing if any fails. Joins the caller's transaction.
     *
     * @return the authoritative locked role per skuId
     * @throws RoleLockRejected listing every SKU that cannot be locked and why
     */
    Map<String, ProductRole> lockForPublication(Collection<String> skuIds);
}
```

- **Separate interface.** `ProductQueryApi` stays read-only, unchanged.
- **Narrow.** The operation cannot set, change or clear a role or a permitted classification. It can only move a SKU
  from "unlocked" to "locked", never back.
- **Restricted caller.** An ArchUnit rule allows only `design..` to depend on `ProductRoleLockApi`. Project is
  excluded while A-11 is open.
- **No REST endpoint.** It is an in-process module API only.

### 3.3 Persistence (product schema only)

```sql
-- Proposed, not written. Product-owned. No other schema gets a role or lock column.
CREATE TABLE product.sku_role_lock (
    sku_id      VARCHAR(60) PRIMARY KEY REFERENCES product.sku (sku_id),
    locked_role VARCHAR(20) NOT NULL CHECK (locked_role IN ('PANEL', 'SUPPORTING_PRODUCT')),
    locked_at   TIMESTAMPTZ NOT NULL
);
-- Plus a trigger rejecting UPDATE and DELETE on sku_role_lock (locks are permanent: no override, G2-R5).
```

- `locked_role` duplicates nothing outside Product; it lets the database reject a role change on a locked SKU
  (trigger on the PRIMARY permission row: role must equal `locked_role`, and the row cannot be deleted while a lock
  exists).
- No design identifier is stored, so Product holds no Design data. Whether the lock should record its first source
  (design id / publication reference) for audit is **question ADR-Q2**.

### 3.4 Validation performed by Product at lock time

For each skuId, the lock is refused when:

| Check | Rule enforced |
|---|---|
| SKU unknown | — |
| SKU does not permit PRIMARY | Role applies only to PRIMARY use (G2-R2, G2-R3). Applies only to SKUs in lock scope (ADR-Q1) |
| Role not assigned | Role must exist before first published use (G2-R5 point 2) |
| Already locked with a different role | Cannot happen if the database guard works; reported as an integrity error |

All failures are collected and returned together. Nothing is written if any SKU fails (all-or-nothing).

**Lock scope (ADR-Q1, needs confirmation).** Proposed: the skuIds of the design's **PRIMARY placements** and its
Reference BOM **PRIMARY lines**, because the role applies only to PRIMARY use (G2-R3). G2-R5 says "referenced in a
published Design" without that qualification. A SKU permitted PRIMARY and OPTION that appears in a design **only as
OPTION** would not be locked under this proposal. The owner must confirm the scope; it is not assumed.

### 3.5 Transaction consistency

The application is a Spring Modulith **modular monolith on one PostgreSQL database** (one schema per module). The
lock call is a **synchronous in-process call that joins the publication transaction** (`Propagation.MANDATORY`):

| Situation | Outcome |
|---|---|
| Lock succeeds, publication commits | Locks and publication are committed together |
| Lock refused (missing role, no PRIMARY permission, unknown SKU) | `RoleLockRejected` → Design reports the reasons as publication blockers (HTTP 422) → transaction rolls back; nothing locked, nothing published |
| Lock succeeds, a later publication step fails | The whole transaction rolls back, **locks included**. No orphan locks |
| Database or infrastructure error | Transaction rolls back; publication reported as failed; caller may retry |

**Why not events.** A Spring Modulith event (after-commit or outbox) would leave a window between commit and lock in
which Admin could still change the role, contradicting "changes are rejected" (driver 3). It would also require
`product` to depend on a design event type (reverse dependency) or put a business event in `infrastructure`.

### 3.6 Concurrency (Admin role change racing a publication)

- `lockForPublication` reads the SKUs' PRIMARY permission rows with `SELECT … FOR UPDATE` before validating.
- `SkuService.update` (role change, PRIMARY removal) takes the same row lock and then checks `sku_role_lock`.
- Result: the two serialize. If Admin's change commits first, the lock validates the new role and Design validates
  against it (step 4 uses the returned roles). If the lock commits first, Admin's change is rejected as locked.
- Row locks are taken in skuId order to avoid deadlocks between concurrent publications.

### 3.7 Idempotency

- Locking an already-locked SKU with the same role is a successful no-op. Many designs may reference the same SKU.
- Retrying a failed publication repeats the call safely.
- A lock is never released or modified (no override, G2-R5).

### 3.8 Publication rollback and unpublication

- **Rollback within the publication transaction:** locks roll back with it (§3.5).
- **Unpublication after commit:** not defined. Q-16 (publication reference and unpublication) is open, with developer
  assumptions A-05/A-06. Under this ADR a committed lock is **permanent** even if a design were later withdrawn,
  because G2-R5 allows no override. Whether withdrawing a design should release locks is a business question
  (**ADR-Q3**), not assumed here.

### 3.9 Enforcement of G2-R5b with the lock

| Admin action in Product | Not locked | Locked |
|---|---|---|
| Change role | Allowed (Admin) | Rejected |
| Remove PRIMARY permission | Allowed; role cleared | Rejected |
| Add PRIMARY to an existing SKU | Requires a role in the same change | (Not applicable: a locked SKU already permits PRIMARY) |
| Create SKU with PRIMARY, no role | Allowed | — |

### 3.10 Existing data

Designs already published before this change hold no locks. Back-filling locks requires roles on existing SKUs, which
depends on **MIG-01** and **MIG-02** (open). Until then, existing published designs are reported, not locked. No
back-fill is assumed.

## 4. Alternatives considered

| Option | Description | Why not proposed |
|---|---|---|
| AB-01-b | Design publishes `DesignPublished(skuIds)`; Product listens | Reverse dependency on a design event type (or a business event in `infrastructure`); eventual consistency leaves a change window |
| AB-01-c | Allow `product` to read `design :: api` | Reverses the approved dependency matrix; creates a cycle design ↔ product |
| AB-01-d | Accept role changes; Design detects them later | Violates G2-R5 ("changes are rejected") |
| AB-01-e | Add the lock operation to `ProductQueryApi` | Mixes a write into the read-only API that AC-02 / AC-38 rely on |

## 5. Architectural effects requiring approval

| Effect | Detail |
|---|---|
| New write operation in `product :: api` | `ProductRoleLockApi` (separate interface). It changes only lock state, never role or classification. Needs approval as an exception to the "read-only Product API" position (DR-10, AC-02, AC-38). |
| New product table | `product.sku_role_lock` with immutability trigger |
| Transaction coupling | Design's publication transaction includes a product write (same database) |
| ArchUnit rule | Only `design` may use `ProductRoleLockApi` |
| No change | `allowedDependencies` of all modules; no new module; no event; no role or lock data outside `product` |

## 6. Verification (tests to write after approval)

| ID | Test |
|---|---|
| LK-01 | Publication locks the roles of the in-scope SKUs |
| LK-02 | Publication refused when an in-scope SKU has no role; nothing locked |
| LK-03 | Failure after locking rolls back the locks (simulated publication failure) |
| LK-04 | Locking an already-locked SKU is a no-op; second design publishes |
| LK-05 | Admin role change on a locked SKU rejected (service and database trigger) |
| LK-06 | Admin PRIMARY removal on a locked SKU rejected; on an unlocked SKU, role cleared |
| LK-07 | Concurrent publication and Admin role change serialize (two transactions) |
| LK-08 | ArchUnit: only `design` depends on `ProductRoleLockApi`; `ProductQueryApi` exposes no write method |
| LK-09 | `sku_role_lock` rows cannot be updated or deleted |
| LK-10 | `ApplicationModules.verify()` passes with unchanged `allowedDependencies` |

## 7. Questions for the owner / architecture approver

| ID | Question |
|---|---|
| ADR-AB01 | Approve the new write operation `ProductRoleLockApi` and the synchronous in-transaction lock (§3)? |
| ADR-Q1 | Lock scope: SKUs referenced under **PRIMARY** use only (proposed), or every SKU referenced in the published design? |
| ADR-Q2 | Should the lock record its first source (design id / publication reference) for audit? (Proposed: no, so Product holds no Design data.) |
| ADR-Q3 | If a published design is ever withdrawn (Q-16, open), do its locks remain? (This ADR assumes nothing; a committed lock is permanent under G2-R5 as written.) |

**Approval of this ADR does not authorize implementation** of any step blocked by G2-R10, Q-ROLE-1, Q-ROLE-2,
MIG-01, MIG-02 or A-11.

| Role | Name | Decision | Date |
|---|---|---|---|
| Architecture approver | | | |
| Product Truth owner | | | |
