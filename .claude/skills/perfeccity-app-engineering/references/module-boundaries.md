# Module Boundaries

Authoritative architecture: `docs/architecture/G4-project-structure-spring-modulith-architecture-v1.0-corrigendum-C1.md`. Enforced by `backend/src/test/java/com/perfeccity/wallcraft/architecture/`.

## Core principle

> **Dependencies must follow business ownership, not convenience.**

A module may depend on another only because it needs a fact or a service that the other module owns. "The data is already there", "it saves a call" and "it makes the feature compile" are never reasons.

Before adding any import, API call, event, foreign key, query, shared class or copied column, answer in order:

1. **Which fact is needed, and who owns it?** Product, Design or Project Truth. If no one clearly does, stop and ask.
2. **Is the consumer asking the owner?** The consumer depends on the owner's `api`. An owner never depends on its consumers.
3. **Is that dependency in the table below?** If not, it is an architecture change and needs approval. Do not add it.
4. **If the dependency seems to be needed the other way round,** the work is probably in the wrong module. Move the work to the module that owns the decision, or have the caller pass the data in.

| Convenient | Follows ownership |
|---|---|
| `design` reads projects to see whether a design is in use | `project` keeps the design reference; Design never knows about projects |
| `tps` looks up the project it is printing | `project` sends the complete request; `tps` returns a document reference |
| `bomcalculation` asks `product` for a role | The BOM's owner reads the role and passes it in |
| `project` checks a zone against its limits itself | `project` sends its values to `design :: api` (`ConfigurationCheckApi`); Design answers and stores nothing |
| `design` writes a role lock into the product schema | `design` calls `ProductRoleLockApi`; Product owns the lock and its rules |
| A foreign key or SQL join from `project` to `product` | Store the `skuId`; read the product through `product :: api` |
| Two modules share an entity or helper that holds a rule | The owner keeps the rule; others call it |

## Modules and allowed dependencies

There are exactly seven modules in `com.perfeccity.wallcraft`. Each has a public `api/` and a private `internal/`.

| Module | Kind | Owns | May depend on (`:: api` only) |
|---|---|---|---|
| `product` | Business authority (Admin) | Product Truth | infrastructure |
| `design` | Business authority (Designer) | Design Truth, Reference BOM | product, bomcalculation, infrastructure |
| `project` | Business authority (Consultant) | Project Truth, Actual BOM | product, design, bomcalculation, tps, infrastructure |
| `bomcalculation` | Shared capability | No business facts, no tables | infrastructure, only if an approved technical service is required |
| `tps` | Shared capability | Technical metadata of its documents | infrastructure |
| `security` | Technical | Users, roles, access rules | none |
| `infrastructure` | Technical | Storage, PDF and other adapters | none |

`@wallcraft/babylon-core` is a stateless front-end library. It owns no business data (`babylon-engineering.md`).

## Rules

- **No module depends on `project`**, directly or through an event listener.
- Never import another module's `internal` package. No circular dependencies.
- Never expose a JPA entity or repository through `api/`. Published types are immutable DTOs.
- Module interactions are synchronous `api` calls today; no application events are published. G4 allows an event where asynchronous communication is appropriate. A listener still depends on the publisher, so it must follow the table above and must not bypass ownership or approval.
- Every module declares `allowedDependencies` explicitly. An omitted declaration means "unrestricted".

## New module or dependency = architecture decision

Specify it, justify it by ownership and get the owner's approval first (Stages 2 and 3). The same applies to splitting a module into its own service, which conflicts with the approved modular monolith (Eval Scenario F).

## Verification

Run `ArchitectureTest`, `BoundaryRulesTest` and `PersistenceOwnershipTest` for any cross-module change. If one fails, fix the code. Changing `package-info.java`, or weakening a test so that it passes, is an architecture change. Adding a new migration and its owner to `PersistenceOwnershipTest` is routine.
