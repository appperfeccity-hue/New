PERFECCITY WALLCRAFT OS

PROJECT STRUCTURE & SPRING MODULITH ARCHITECTURE v1.0

Architecture Model: Contract-Driven Modular Monolith

Architecture Layer| Technology
Backend| Java + Spring Boot
Modular Architecture| Spring Modulith
Frontend| React + TypeScript
Database| PostgreSQL
Database Migration| Flyway
3D Engine| Babylon.js
Object Storage| S3-Compatible Storage
API| REST
Build| Maven
Unit Testing| JUnit 5
Integration Testing| Testcontainers
Architecture Verification| Spring Modulith Verification

Document Status: Approved Governing Software Architecture Baseline

Approval: Approved by the Perfeccity owner on 2026-12-02 (Owner Approval Decisions, OD-1.4). Re-issued with an approved status header only; the technical content is unchanged from the supplied v1.0.

G4 v1.0 — Documentation Corrigendum C1: owner-approved documentation corrections AR-03 (Section 12.1) and AR-04 (Section 11.2 and Section 21 caption), approved 2026-12-05. No module, dependency, ownership or business rule is added, removed or changed. See the change record at the end of this document.

G4 v1.0 — Documentation Corrigendum C2: owner-approved documentation correction AR-05 (Section 3 and the package tables in Sections 4.2, 5.2, 6.2 and 8.2), approved 2026-12-05. It adds internal/web to the canonical structure and documents the three controllers permitted outside it. No module, dependency, ownership or business rule is added, removed or changed. See the change record at the end of this document.

---

1. ARCHITECTURAL FOUNDATION

Perfeccity WallCraft OS is designed as one integrated application using a Contract-Driven Modular Monolith architecture.

The application implements three independent business authorities connected through controlled information flows.

The software architecture must preserve these business boundaries without merging the three Truth Domains or introducing additional business authorities.

1.1 Core Architecture

The application consists of:

- One integrated backend application.
- One PostgreSQL database.
- Independently governed business modules.
- Separately bounded shared capability modules.
- Controlled module-to-module communication.
- Independently owned business persistence.
- Shared technical infrastructure.
- Three independent Truth Domains.
- One shared 3D rendering foundation.

Spring Modulith provides the software architecture enforcement mechanism.

It does not determine business authority or replace the approved functional architecture.

1.2 Three-Authority Architecture

Truth Domain| Authority| Business Responsibility| Authoritative Output
Product Truth| Admin| Defines what a product is| Authoritative SKU Product Master
Design Truth| Designer| Defines how products are arranged and placed| Published Design Template
Project Truth| Consultant| Defines how a published design is configured for an actual project| Protected Actual BOM and TPS

The three authorities remain independent.

Product Truth — Admin Authority

Owns:

- SKU Master
- Product Family Master
- Product Category Master
- Product Profile Master
- Product Variant definitions
- Product Attributes
- Dimensions and Coverage
- Finish and Colour definitions
- Technical Specifications
- BOM Classification
- Canonical Product Parameters

Design Truth — Designer Authority

Owns:

- Design Templates
- Layout
- Wall Structure
- Zones
- Placements
- SKU References
- Design Configuration
- Reference BOM
- Design Publication

Project Truth — Consultant Authority

Owns:

- Project Configuration
- Source Design Reference
- Actual Dimensions
- Selected Finishes and Variants
- Site Adaptations
- Actual Placement
- Actual BOM
- BOM Approval and Protection
- Project TPS authorization and association

1.3 Fundamental Ownership Principle

One Fact → One Authoritative Owner → Many Controlled Consumers.

A module may consume information from another authority without acquiring ownership of that information.

Business Authority ≠ Spring Modulith Module ≠ Workspace ≠ Capability ≠ Infrastructure.

---

2. COMPLETE SOFTWARE MODULE CLASSIFICATION

The architecture distinguishes business-authority modules, shared capability modules and technical modules.

2.1 Business-Authority Modules

Exactly three principal business-authority modules:

Module| Authority| Truth Domain
product| Admin| Product Truth
design| Designer| Design Truth
project| Consultant| Project Truth

These modules own authoritative business records.

2.2 Shared Capability Modules

Two separately bounded capability modules:

Module| Responsibility| Business Authority
bomcalculation| Calculation, comparison, validation and variance reporting| None
tps| Technical production document generation| None

These modules provide operations without becoming additional Truth Domains.

2.3 Technical Modules

Module| Responsibility| Business Authority
security| Authentication, authorization and access enforcement| None
infrastructure| Database, storage, PDF adapters, configuration and observability| None

2.4 Shared Frontend Foundation

"@wallcraft/babylon-core"

A shared frontend rendering library.

It is not a backend business module or Truth Domain.

Final Classification

- 3 business-authority modules.
- 2 shared capability modules.
- 2 technical modules.
- 1 shared 3D rendering library.
- 1 integrated Spring Boot application.

---

3. CANONICAL REPOSITORY STRUCTURE

Repository root:

perfeccity-wallcraft-os/
│
├── backend/
│   │
│   ├── pom.xml
│   │
│   └── src/
│       │
│       ├── main/
│       │   │
│       │   ├── java/
│       │   │   │
│       │   │   └── com/
│       │   │       └── perfeccity/
│       │   │           └── wallcraft/
│       │   │               │
│       │   │               ├── WallcraftApplication.java
│       │   │               │
│       │   │               ├── product/
│       │   │               │   ├── package-info.java
│       │   │               │   ├── api/
│       │   │               │   │   ├── package-info.java
│       │   │               │   │   ├── ProductQueryApi.java
│       │   │               │   │   ├── SkuReference.java
│       │   │               │   │   └── ProductSpecification.java
│       │   │               │   │
│       │   │               │   └── internal/
│       │   │               │       ├── sku/
│       │   │               │       ├── family/
│       │   │               │       ├── category/
│       │   │               │       ├── profile/
│       │   │               │       ├── variant/
│       │   │               │       ├── attributes/
│       │   │               │       ├── parameters/
│       │   │               │       ├── specifications/
│       │   │               │       ├── bomclassification/
│       │   │               │       ├── persistence/
│       │   │               │       ├── service/
│       │   │               │       └── web/
│       │   │               │
│       │   │               ├── design/
│       │   │               │   ├── package-info.java
│       │   │               │   ├── api/
│       │   │               │   │   ├── package-info.java
│       │   │               │   │   ├── PublishedDesignApi.java
│       │   │               │   │   ├── DesignReference.java
│       │   │               │   │   └── ReferenceBomApi.java
│       │   │               │   │
│       │   │               │   └── internal/
│       │   │               │       ├── template/
│       │   │               │       ├── layout/
│       │   │               │       ├── zone/
│       │   │               │       ├── placement/
│       │   │               │       ├── skuassociation/
│       │   │               │       ├── referencebom/
│       │   │               │       ├── publication/
│       │   │               │       ├── library/
│       │   │               │       ├── geometry/
│       │   │               │       ├── persistence/
│       │   │               │       ├── service/
│       │   │               │       └── web/
│       │   │               │
│       │   │               ├── project/
│       │   │               │   ├── package-info.java
│       │   │               │   ├── api/
│       │   │               │   │   ├── package-info.java
│       │   │               │   │   ├── ProjectQueryApi.java
│       │   │               │   │   └── ProjectReference.java
│       │   │               │   │
│       │   │               │   └── internal/
│       │   │               │       ├── configuration/
│       │   │               │       ├── source/
│       │   │               │       ├── dimensions/
│       │   │               │       ├── finishes/
│       │   │               │       ├── adaptations/
│       │   │               │       ├── placement/
│       │   │               │       ├── actualbom/
│       │   │               │       ├── lifecycle/
│       │   │               │       ├── tpsassociation/
│       │   │               │       ├── persistence/
│       │   │               │       ├── service/
│       │   │               │       └── web/
│       │   │               │
│       │   │               ├── bomcalculation/
│       │   │               │   ├── package-info.java
│       │   │               │   ├── api/
│       │   │               │   │   ├── package-info.java
│       │   │               │   │   ├── BomCalculationApi.java
│       │   │               │   │   ├── BomCalculationRequest.java
│       │   │               │   │   └── BomCalculationResult.java
│       │   │               │   │
│       │   │               │   └── internal/
│       │   │               │       ├── calculation/
│       │   │               │       ├── comparison/
│       │   │               │       ├── validation/
│       │   │               │       └── variance/
│       │   │               │
│       │   │               ├── tps/
│       │   │               │   ├── package-info.java
│       │   │               │   ├── api/
│       │   │               │   │   ├── package-info.java
│       │   │               │   │   ├── TpsGenerationApi.java
│       │   │               │   │   ├── TpsGenerationRequest.java
│       │   │               │   │   └── TpsDocumentReference.java
│       │   │               │   │
│       │   │               │   └── internal/
│       │   │               │       ├── generation/
│       │   │               │       ├── document/
│       │   │               │       ├── validation/
│       │   │               │       ├── storage/
│       │   │               │       └── web/
│       │   │               │
│       │   │               ├── security/
│       │   │               │   ├── package-info.java
│       │   │               │   ├── api/
│       │   │               │   └── internal/
│       │   │               │       ├── authentication/
│       │   │               │       ├── authorization/
│       │   │               │       ├── accesspolicy/
│       │   │               │       └── configuration/
│       │   │               │
│       │   │               └── infrastructure/
│       │   │                   ├── package-info.java
│       │   │                   ├── api/
│       │   │                   │   ├── package-info.java
│       │   │                   │   ├── ObjectStorageApi.java
│       │   │                   │   └── PdfRenderingApi.java
│       │   │                   │
│       │   │                   └── internal/
│       │   │                       ├── database/
│       │   │                       ├── storage/
│       │   │                       ├── pdf/
│       │   │                       ├── events/
│       │   │                       ├── configuration/
│       │   │                       └── observability/
│       │   │
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       ├── application-test.yml
│       │       └── db/
│       │           └── migration/
│       │
│       └── test/
│           └── java/
│               └── com/perfeccity/wallcraft/
│                   ├── architecture/
│                   ├── product/
│                   ├── design/
│                   ├── project/
│                   ├── bomcalculation/
│                   ├── tps/
│                   └── integration/
│
├── frontend/
│   │
│   ├── src/
│   │   ├── app/
│   │   │
│   │   ├── modules/
│   │   │   ├── product/
│   │   │   │   ├── sku-master/
│   │   │   │   ├── sku-editor/
│   │   │   │   └── mini-plm/
│   │   │   │
│   │   │   ├── design/
│   │   │   │   ├── designer-canvas/
│   │   │   │   ├── design-library/
│   │   │   │   └── mini-cad/
│   │   │   │
│   │   │   └── project/
│   │   │       ├── consultant-canvas/
│   │   │       ├── project-configuration/
│   │   │       ├── actual-bom/
│   │   │       └── tps/
│   │   │
│   │   └── shared/
│   │       ├── components/
│   │       ├── api/
│   │       ├── utilities/
│   │       └── types/
│   │
│   └── package.json
│
├── babylon/
│   └── babylon-core/
│       ├── src/
│       │   ├── engine/
│       │   ├── camera/
│       │   ├── materials/
│       │   ├── lighting/
│       │   ├── assets/
│       │   ├── geometry/
│       │   └── rendering/
│       └── package.json
│
├── contracts/
│   ├── api-contracts/
│   ├── parameter-dictionary/
│   └── architecture-contracts/
│
├── docs/
│   ├── architecture/
│   ├── contracts/
│   ├── decisions/
│   ├── data-model/
│   ├── business-workflows/
│   └── api/
│
├── docker/
│   ├── Dockerfile
│   └── docker-compose.yml
│
├── pom.xml
└── README.md

This is the canonical logical package structure.

It describes one deployable backend application, not separate applications or microservices.

The Maven project may use a single backend module with Spring Modulith package boundaries. The package structure must not be interpreted as a requirement for independently deployable Maven modules.

Controller placement (Documentation Corrigendum C2). A module's REST controllers, its HTTP adapter, are placed in its internal/web package. Controllers are module-internal: they are not part of a module's public API and are never used by another module. The following controllers are permitted outside internal/web:

Controller| Package| Purpose
DesignLibraryController| design/internal/library| Design Library endpoints
CurrentUserController| security/internal/authentication| Current authenticated user endpoint
SpaForwardingController| infrastructure/internal/configuration| Forwards frontend routes to the single-page application

No other controller placement outside internal/web is permitted without architectural approval.

---

4. PRODUCT MODULE

Module: "product"

Authority: Admin

Truth Domain: Product Truth

4.1 Responsibility

The Product module owns the complete authoritative SKU Product Master.

Its responsibility is to define the identity, attributes, specifications and technical properties of every product.

4.2 Internal Capabilities

Package| Responsibility
sku| SKU identity and lifecycle
family| Product Family Master
category| Product Category Master
profile| Product Profile Master
variant| Product variants
attributes| Product attributes
parameters| Canonical Parameter Dictionary implementation
specifications| Dimensions, coverage and technical specifications
bomclassification| Permitted BOM classification
persistence| Product-owned persistence
service| Product business rules
web| Product REST controllers (HTTP adapter)

4.3 Product Identity

The permanent product identity is:

"skuId"

Rules:

1. One SKU has one stable "skuId".
2. "skuId" is never reused.
3. Editing a SKU does not change its identity.
4. Activating or deactivating a SKU does not change its identity.
5. No separate SKU version identity is introduced in the MVP.

4.4 Product Ownership Rules

Product Truth owns:

- Product identity.
- Product attributes.
- Product specifications.
- Product parameters.
- Product classification.
- Product technical properties.

Other modules consume Product Truth through the Product public API.

They cannot directly modify Product Master records.

4.5 Product Output

Authoritative SKU Product Truth

---

5. DESIGN MODULE

Module: "design"

Authority: Designer

Truth Domain: Design Truth

5.1 Responsibility

The Design module owns reusable Design Templates.

A Design Template combines multiple SKU Product Truth references with spatial and structural design information.

5.2 Internal Capabilities

Package| Responsibility
template| Design Template identity and lifecycle
layout| Layout and wall structure
zone| Zone topology and boundaries
placement| Product placement
skuassociation| SKU references
referencebom| Designer-owned Reference BOM
publication| Publish/unpublish workflow
library| Design Library
geometry| Design geometry validation
persistence| Design-owned persistence
service| Design business rules
web| Design REST controllers (HTTP adapter)

5.3 Design Geometry Hierarchy

The authoritative hierarchy is:

Wall
  |
  └── Layout
        |
        └── Zone
              |
              └── Placement
                    |
                    └── SKU Reference

Placement belongs to Zone, not directly to Layout.

The hierarchy must preserve the approved geometry and placement rules.

Design Structure

- A Layout represents the design area.
- Zones are created using existing internal dividing geometry.
- A Zone contains Placements.
- Each Placement references a SKU.
- A Design Template can reference multiple SKU products.
- Published designs are reusable across projects.

The approved geometric validation rules remain governed by the functional architecture and implementation contract.

5.4 Reference BOM Ownership

The Reference BOM belongs exclusively to the Design module.

It is:

- Designer-owned.
- Manually authored.
- Part of reusable Design Truth.
- Associated with the Design Template.

The Design module owns Reference BOM quantities and lifecycle.

BOM Calculation cannot independently modify Reference BOM quantities.

5.5 Design Identity

"designId"

Rules:

- Design identity remains stable.
- Publication references provide traceability.
- Published Design Templates can be consumed by Project.
- The Consultant cannot modify the original Designer-owned Design Template.
- No separate design-version identity or design-version table is introduced in the MVP.

5.6 Publication

The Design module controls:

- Design creation.
- Design editing.
- Publication.
- Unpublication.
- Design Library visibility.

The Consultant can consume published Design Templates through the published Design API.

5.7 Design Output

Published, Reusable Design Template

---

6. PROJECT MODULE

Module: "project"

Authority: Consultant

Truth Domain: Project Truth

6.1 Responsibility

The Project module instantiates a published Design Template and applies project-specific configuration.

It owns the actual project configuration and the actual project material requirements.

6.2 Internal Capabilities

Package| Responsibility
configuration| Project configuration identity
source| Source Design Template reference
dimensions| Actual site dimensions
finishes| Selected finishes and variants
adaptations| Permitted site adaptations
placement| Actual project placement
actualbom| Consultant-owned Actual BOM
lifecycle| Project lifecycle
tpsassociation| Project-to-TPS document association
persistence| Project-owned persistence
service| Project business rules
web| Project REST controllers (HTTP adapter)

6.3 Project Identity

The project configuration identity is:

"configurationDesignId"

Source traceability:

- "sourceDesignId"
- "sourcePublicationReference"

The Project must retain the source publication reference.

The source Design Template must not be modified when a Consultant creates a project-specific configuration.

6.4 Project Configuration

Project Truth owns:

- Actual wall dimensions.
- Selected finishes.
- Selected variants.
- Project-specific adaptations.
- Actual placements.
- Project configuration states.
- Actual BOM.

The Consultant can adapt a published design only within approved design and configuration rules.

The Consultant cannot create or modify the original Designer-owned layout and zone topology.

6.5 Actual BOM Ownership

The Actual BOM belongs exclusively to the Project module.

It is:

- Consultant-owned.
- Project-specific.
- Manually prepared and adjusted.
- Based on actual site conditions.
- Validated before approval.
- Approved before protection.

The Project module owns Actual BOM quantities and lifecycle.

BOM Calculation cannot modify those quantities.

6.6 Actual BOM Lifecycle

PREPARE
   |
   v
VALIDATE
   |
   v
APPROVE
   |
   v
PROTECT

Only a protected Actual BOM is eligible for TPS generation.

The protection decision belongs to Project Truth.

6.7 Project Output

Project-Specific, Configured and Validated Project Truth

---

7. BOM CALCULATION MODULE

Module: "bomcalculation"

Classification: Shared Business Capability

Business Authority: None

7.1 Responsibility

BOM Calculation provides deterministic calculation, comparison, validation and variance-reporting operations.

It does not own either authoritative BOM.

7.2 Internal Capabilities

Package| Responsibility
calculation| Deterministic calculation
comparison| Reference BOM and Actual BOM comparison
validation| BOM validation operations
variance| Variance reporting

7.3 BOM Ownership

BOM| Authoritative Owner
Reference BOM| Design
Actual BOM| Project
Calculation Logic| BOM Calculation

Exactly two authoritative BOM records exist in the MVP.

7.4 Module Interaction

DESIGN MODULE
     |
     | Reference BOM input DTO
     |
     v
BOM CALCULATION
     ^
     |
     | Actual BOM / Comparison input DTO
     |
PROJECT MODULE

The calling authority supplies the necessary information through immutable request DTOs.

BOM Calculation returns calculation results, validation results and variance reports.

The results are returned to the requesting authority.

7.5 Dependency Restrictions

BOM Calculation:

- Does not depend on Product persistence.
- Does not depend on Design persistence.
- Does not depend on Project persistence.
- Does not access another module's repositories.
- Does not own Reference BOM persistence.
- Does not own Actual BOM persistence.
- Does not change BOM quantities.
- Does not approve BOMs.
- Does not protect BOMs.
- Does not automatically generate quantities from geometry.
- Does not introduce unapproved quantity formulas.

Quantities remain explicit inputs under the MVP rules.

7.6 Calculation Output

BOM Calculation produces:

- Calculation results.
- Comparison results.
- Validation results.
- Variance reports.

These outputs do not automatically mutate authoritative BOM records.

BOM Calculation is a capability, not a third BOM authority.

---

8. TPS GENERATION MODULE

Module: "tps"

Classification: Shared Technical Document Capability

Business Authority: None

8.1 Responsibility

TPS Generation produces the Technical Production Specification using an approved project input.

It does not own Project Truth or Actual BOM.

8.2 Internal Capabilities

Package| Responsibility
generation| TPS generation
document| Document assembly
validation| Technical document validation
storage| TPS document storage operations
web| TPS REST controllers (HTTP adapter)

8.3 TPS Generation Input

The Project module provides an immutable TPS Generation Request DTO.

The input must contain the required protected project information, including:

- Project identity.
- Source Design reference.
- Publication reference.
- Approved project configuration.
- Actual placement information.
- Protected Actual BOM snapshot.
- Actual BOM protection reference.

TPS Generation does not retrieve these records directly from Project repositories.

8.4 TPS Generation Sequence

PROJECT MODULE
      |
      v
Actual BOM Preparation
      |
      v
Actual BOM Validation
      |
      v
Consultant Approval
      |
      v
Actual BOM Protection
      |
      v
Protected TPS Generation Request
      |
      v
TPS MODULE
      |
      v
Document Validation
      |
      v
TPS PDF Generation
      |
      v
Document Storage
      |
      v
TPS Document Reference
      |
      v
PROJECT MODULE

8.5 TPS Dependency Resolution

The dependency direction is strictly:

Project → TPS

TPS must not depend on Project.

TPS must not access Project repositories or Project database tables.

The Project module is responsible for verifying that the Actual BOM is protected before invoking TPS Generation.

TPS receives the protected data through its request contract.

TPS may perform technical input validation, but it does not make the business decision to approve or protect an Actual BOM.

This eliminates circular dependencies.

8.6 TPS Ownership Separation

Responsibility| Owner
Project configuration| Project
Actual BOM| Project
BOM protection decision| Project
TPS generation eligibility| Project
TPS generation request| Project
TPS document assembly| TPS
TPS PDF generation| TPS
Technical artifact metadata| TPS
TPS document storage| TPS capability through Infrastructure
Project-to-TPS association| Project

TPS owns technical document artifact metadata.

Project owns the business relationship between the generated TPS document and its project.

The document identity and project association must not be duplicated as competing authoritative records.

8.7 Official TPS Title

TECHNICAL PRODUCTION SPECIFICATION — NOT A COMMERCIAL QUOTATION

TPS must contain technical production and installation information.

TPS must not contain:

- Product selling prices.
- Labour charges.
- Freight.
- Discounts.
- Margins.
- GST.
- Payment details.

8.8 TPS Output

Protected Technical Production Specification PDF

---

9. SECURITY MODULE

Module: "security"

Classification: Technical Module

Business Authority: None

9.1 Responsibility

Security provides authentication, authorization and application access enforcement.

It does not own Product Truth, Design Truth or Project Truth.

9.2 Internal Capabilities

Package| Responsibility
authentication| Authentication
authorization| Authorization enforcement
accesspolicy| Access policy
configuration| Security configuration

9.3 Actor Permissions

Actor| Business Authority| Permitted Access
Admin| Product| Product management
Designer| Design| Design management and permitted Product reads
Consultant| Project| Project management and permitted Product/Design reads
Manufacturing Team| None| External TPS recipient
Customer| None| External TPS recipient

Manufacturing Team and Customer are not default application users.

No customer login is required for the MVP.

9.4 Security Boundaries

Security must distinguish:

- Authentication.
- Role authorization.
- Business ownership.
- Module access.
- Data-level permissions.

Having permission to read information does not confer authority to modify it.

Security provides technical enforcement.

The respective business module remains responsible for validating its business commands and ownership rules.

Security must not introduce a fourth business authority.

---

10. INFRASTRUCTURE MODULE

Module: "infrastructure"

Classification: Technical Infrastructure

Business Authority: None

10.1 Responsibility

Infrastructure provides shared technical services.

It must not own Product, Design or Project business records.

10.2 Internal Capabilities

Package| Responsibility
database| Database configuration
storage| Object storage adapters
pdf| PDF rendering infrastructure
events| Technical event infrastructure
configuration| Application configuration
observability| Logging, monitoring and diagnostics

10.3 Infrastructure Boundaries

Infrastructure provides approved technical interfaces.

Business modules consume those interfaces without depending on infrastructure implementation details.

Infrastructure must not:

- Own SKU records.
- Own Design Templates.
- Own Reference BOM.
- Own Project Configuration.
- Own Actual BOM.
- Make business approval decisions.
- Implement business-domain calculations.
- Become a shared business-data repository.

Infrastructure is a technical provider, not a business authority.

---

11. FINAL SPRING MODULITH DEPENDENCY ARCHITECTURE

This section defines the permitted software dependency direction.

Business information flow and software dependency direction are related but are not always identical.

11.1 Approved Module Dependencies

Consumer Module| Provider Module| Permitted Purpose
Design| Product| Read SKU Product Truth
Project| Product| Read and validate product specifications
Project| Design| Consume published Design Templates
Design| BOM Calculation| Calculate and validate Reference BOM data
Project| BOM Calculation| Calculate, compare and validate Actual BOM data
Project| TPS| Submit protected TPS Generation Request
Product| Infrastructure| Approved technical services
Design| Infrastructure| Approved technical services
Project| Infrastructure| Approved technical services
BOM Calculation| Infrastructure| Only if an approved technical service is required
TPS| Infrastructure| PDF and object storage services

Security is applied through centrally configured authentication and authorization enforcement.

Business modules must not depend on Security implementation internals.

Infrastructure and Security must not depend on Product, Design or Project business implementations.

11.2 Business Information Flow and Software Dependency Graph

Two different views are shown. They must not be read as each other.

11.2a Business Information Flow (not a software dependency)

This view shows how business information moves between authorities and capabilities. It does not permit any software dependency.

                    PRODUCT
                       |
                       |
                       v
                     DESIGN
                       |
                       |
                       v
                     PROJECT
                       |
                       |
             +---------+---------+
             |                   |
             v                   v
       BOM CALCULATION       TPS GENERATION
             |                   |
             v                   v
        RESULTS              PDF OUTPUT

Arrows in 11.2a mean "information flows to". Information flows Product → Design → Project; the software dependencies run the other way (consumer → provider), as shown in 11.2b.

11.2b Software Dependency Graph (consumer → provider)

This view is the permitted software dependency graph. It contains exactly the dependencies of Section 11.1 and no others. An arrow means "depends on the public API of".

PROJECT ──────────> PRODUCT :: api
PROJECT ──────────> DESIGN :: api
PROJECT ──────────> BOM CALCULATION :: api
PROJECT ──────────> TPS :: api
PROJECT ──────────> INFRASTRUCTURE :: api

DESIGN ───────────> PRODUCT :: api
DESIGN ───────────> BOM CALCULATION :: api
DESIGN ───────────> INFRASTRUCTURE :: api

PRODUCT ──────────> INFRASTRUCTURE :: api

TPS ──────────────> INFRASTRUCTURE :: api

BOM CALCULATION ··> INFRASTRUCTURE :: api   (only if an approved technical service is required)

SECURITY           no dependency on any module
INFRASTRUCTURE     no dependency on any module

BOM Calculation and TPS do not depend on the business modules that provide their input data.
No module depends on Project. The graph is acyclic.

11.3 Prohibited Dependencies

The following dependencies are prohibited:

1. Product → Design.
2. Product → Project.
3. Design → Project.
4. BOM Calculation → Product internal packages.
5. BOM Calculation → Design internal packages.
6. BOM Calculation → Project internal packages.
7. TPS → Product internal packages.
8. TPS → Design internal packages.
9. TPS → Project internal packages.
10. Security → Business module implementations.
11. Infrastructure → Business module implementations.

Also prohibited:

- Circular module dependencies.
- Direct cross-module repository access.
- Direct cross-module entity manipulation.
- Unrestricted database table access.
- Cross-module mutation of authoritative records.

---

12. SPRING MODULITH IMPLEMENTATION RULES

Each functional module must have an explicit module boundary.

The "api" package exposes controlled interfaces.

The "internal" package contains private implementations.

12.1 Module Definition

Every module declares its permitted dependencies explicitly. The declarations below are the required declarations; they contain exactly the dependencies of Section 11.1.

Verified framework behaviour (Spring Modulith 1.4.14, the selected version):

- When "allowedDependencies" is omitted, it defaults to an open token: the module may depend on any other module. An omitted declaration therefore does not enforce Section 11.3.
- An explicitly empty declaration, "allowedDependencies = {}", permits no dependency on any module.
- The "module :: interface" form, with spaces around "::", is accepted and enforced.

Every module therefore carries an explicit "allowedDependencies" declaration, including an explicitly empty one where no dependency is permitted.

Product:

@ApplicationModule(
    allowedDependencies = {
        "infrastructure :: api"
    }
)
package com.perfeccity.wallcraft.product;

import org.springframework.modulith.ApplicationModule;

Design:

@ApplicationModule(
    allowedDependencies = {
        "product :: api",
        "bomcalculation :: api",
        "infrastructure :: api"
    }
)
package com.perfeccity.wallcraft.design;

import org.springframework.modulith.ApplicationModule;

Project:

@ApplicationModule(
    allowedDependencies = {
        "product :: api",
        "design :: api",
        "bomcalculation :: api",
        "tps :: api",
        "infrastructure :: api"
    }
)
package com.perfeccity.wallcraft.project;

import org.springframework.modulith.ApplicationModule;

BOM Calculation:

@ApplicationModule(
    allowedDependencies = {
        "infrastructure :: api"
    }
)
package com.perfeccity.wallcraft.bomcalculation;

import org.springframework.modulith.ApplicationModule;

The "infrastructure :: api" dependency is used only if an approved technical service is required (Section 11.1).

TPS:

@ApplicationModule(
    allowedDependencies = {
        "infrastructure :: api"
    }
)
package com.perfeccity.wallcraft.tps;

import org.springframework.modulith.ApplicationModule;

Security:

@ApplicationModule(allowedDependencies = {})
package com.perfeccity.wallcraft.security;

import org.springframework.modulith.ApplicationModule;

Infrastructure:

@ApplicationModule(allowedDependencies = {})
package com.perfeccity.wallcraft.infrastructure;

import org.springframework.modulith.ApplicationModule;

Every "api" package carries the named-interface declaration, for example:

@NamedInterface("api")
package com.perfeccity.wallcraft.product.api;

import org.springframework.modulith.NamedInterface;

All other packages remain internal.

If the selected Spring Modulith version changes, these semantics must be re-verified before the declarations are relied on.

12.2 Public API Rules

Each module exposes only the interfaces necessary for approved consumers.

Example:

product/
│
├── api/
│   ├── ProductQueryApi.java
│   ├── SkuReference.java
│   └── ProductSpecification.java
│
└── internal/
    ├── sku/
    ├── attributes/
    ├── persistence/
    └── service/

Allowed:

productQueryApi.getProduct(skuId);

Prohibited:

productRepository.findById(skuId);

The repository remains internal to Product.

12.3 API Contract Rules

1. Expose only necessary public interfaces.
2. Use immutable DTOs across module boundaries.
3. Do not expose JPA entities across modules.
4. Do not expose internal repositories.
5. Do not allow another module to modify authoritative data directly.
6. Validate business commands inside the owning module.
7. Use explicit request and response contracts.
8. Use application events only where asynchronous or decoupled communication is appropriate.
9. Do not use events to bypass ownership or approval workflows.

---

13. DATABASE OWNERSHIP ARCHITECTURE

One PostgreSQL database does not mean unrestricted database access.

Each business module owns its tables, entities and repositories.

13.1 Logical Schema Boundaries

                  POSTGRESQL
                      |
      +---------------+---------------+
      |               |               |
      v               v               v
   PRODUCT          DESIGN          PROJECT
      |               |               |
      v               v               v
 Product Data     Design Data     Project Data

Additional technical schemas:

PostgreSQL
│
├── product
├── design
├── project
├── tps
└── security

BOM Calculation does not require authoritative BOM persistence.

13.2 Database Ownership Matrix

Module| Persistence Ownership
Product| SKU Master and Product Truth
Design| Design Templates, Layouts, Zones, Placements and Reference BOM
Project| Project Configuration, Actual Placement and Actual BOM
BOM Calculation| No authoritative BOM persistence
TPS| Technical document artifact metadata
Security| Authentication and authorization records
Infrastructure| Technical database configuration only

13.3 Database Rules

1. Each module owns its entities.
2. Each module owns its repositories.
3. Cross-module queries use public APIs.
4. Cross-module writes are prohibited.
5. JPA entities are not shared across modules.
6. Database ownership must be documented.
7. Flyway centrally manages database migrations.
8. Each module's migrations must respect its ownership boundary.

The schemas are logical ownership boundaries within one database.

They are not separate databases or independently deployed services.

---

14. OBJECT STORAGE OWNERSHIP

Use one S3-compatible object storage infrastructure with controlled module-level access.

Module| Storage Responsibility
Product| Product images, variant assets and technical files
Design| Design assets, geometry files and published design assets
Project| Project-specific files and configuration assets
TPS| Generated TPS PDFs

Storage Rules

1. Product owns Product assets.
2. Design owns Design assets.
3. Project owns Project assets.
4. TPS owns generated technical document artifacts.
5. Infrastructure provides storage connectivity.
6. Storage ownership remains with the respective module.
7. Modules cannot directly modify another module's private storage objects.
8. Object Storage does not become an alternative business database.

---

15. BABYLON.JS ARCHITECTURE

Babylon.js is shared frontend rendering infrastructure.

It is not a business authority.

15.1 Shared Foundation

Create one shared stateless library:

"@wallcraft/babylon-core"

Structure:

babylon/
│
└── babylon-core/
    └── src/
        ├── engine/
        ├── camera/
        ├── materials/
        ├── lighting/
        ├── assets/
        ├── geometry/
        └── rendering/

15.2 Three Isolated 3D Environments

              @wallcraft/babylon-core
                         |
            +------------+------------+
            |            |            |
            v            v            v
         MINI PLM      MINI CAD    MINI CONFIGURATOR
            |            |            |
            v            v            v
         PRODUCT       DESIGN        PROJECT
           3D            3D             3D

Environment| Application| Responsibility
Product 3D| Mini PLM| Product visualization
Design 3D| Mini CAD| Design visualization
Project 3D| Mini Configurator| Actual project visualization

15.3 Babylon Core Restrictions

Babylon Core must not own:

- SKU Master.
- Product Truth.
- Design Templates.
- Project Configuration.
- BOM.
- Pricing.
- Business persistence.
- Business APIs.
- Business lifecycle.

It provides only:

- Rendering engine.
- Camera management.
- Lighting.
- Material rendering.
- Asset loading.
- Mesh utilities.
- Geometry visualization.
- Reusable scene utilities.

Each 3D environment owns its own application state and communicates with its corresponding backend authority.

---

16. FRONTEND APPLICATION ARCHITECTURE

Frontend: React + TypeScript

The frontend mirrors the three business authorities.

It does not create additional business authorities.

16.1 Frontend Structure

frontend/
│
└── src/
    │
    ├── app/
    │
    ├── modules/
    │   │
    │   ├── product/
    │   │   ├── sku-master/
    │   │   ├── sku-editor/
    │   │   └── mini-plm/
    │   │
    │   ├── design/
    │   │   ├── designer-canvas/
    │   │   ├── design-library/
    │   │   └── mini-cad/
    │   │
    │   └── project/
    │       ├── consultant-canvas/
    │       ├── project-configuration/
    │       ├── actual-bom/
    │       └── tps/
    │
    └── shared/
        ├── components/
        ├── api/
        ├── utilities/
        └── types/

16.2 Admin Workspace

Authority: Product Truth.

Capabilities:

- SKU creation.
- SKU editing.
- SKU activation/deactivation.
- SKU deletion.
- Product specification management.

16.3 Designer Workspace

Authority: Design Truth.

Capabilities:

- Design Template creation.
- DXF import and geometry processing.
- Layout definition.
- Zone subdivision.
- Placement definition.
- SKU selection.
- Reference BOM authoring.
- Design publication.
- Design Library management.

16.4 Consultant Workspace

Authority: Project Truth.

Capabilities:

- Published Design Template selection.
- Project instantiation.
- Actual dimension configuration.
- Permitted finish and variant selection.
- Permitted site adaptations.
- Actual placement.
- Actual BOM preparation.
- BOM validation and approval.
- Actual BOM protection.
- TPS generation.

16.5 MVP Screens

Exactly seven principal MVP screens:

1. SKU Master.
2. New/Edit SKU.
3. Designer Canvas.
4. Design Library — Designer.
5. Design Library — Consultant.
6. Consultant Canvas.
7. Project PDF.

These are UI scopes, not independent business authorities.

No customer login is required.

Manufacturing Team and Customer are external TPS recipients.

---

17. STANDARDIZED SPECIFICATIONS — OWNERSHIP AND REUSE

Standardization must not create duplicate authorities.

Information| Authority| Reuse
SKU dimensions| Product Truth| Across designs and projects
Technical specifications| Product Truth| Across designs and projects
Product coverage| Product Truth| Across designs and projects
Standard finish definitions| Product Truth / Admin master data| Across eligible products and projects
Layout and zone structure| Design Truth| Across projects using the design
Product placement| Design Truth| Across projects using the design
Reference BOM| Design Truth| Across projects using the design
Actual wall dimensions| Project Truth| Within the project
Selected finish| Project Truth| Within the project
Project-specific adaptations| Project Truth| Within the project
Actual BOM| Project Truth| Within the project

Governing Interpretation

Product defines standardized product specifications.

Design defines reusable spatial and structural arrangements.

Project defines actual site-specific configuration.

Standardized specifications can be reused without transferring ownership to another authority.

---

18. IDENTITY AND CONTRACT GOVERNANCE

The implementation must preserve the approved identity model.

Entity| Identity
SKU Product| "skuId"
Design Template| "designId"
Project Configuration| "configurationDesignId"
Source Design| "sourceDesignId"
Source Publication| "sourcePublicationReference"

Identity Rules

1. "skuId" remains stable.
2. "designId" remains stable.
3. "configurationDesignId" identifies the project configuration.
4. Source Design traceability is preserved.
5. Publication references provide traceability.
6. No SKU versioning is introduced.
7. No separate design-version identity is introduced.
8. No additional BOM identity or BOM revision history is introduced into the MVP.

The Canonical Parameter Dictionary remains an independent implementation contract.

Its parameter definitions, ownership and persistence rules must be followed by the Product, Design and Project modules.

It does not become another Truth Domain.

---

19. ARCHITECTURAL VERIFICATION AND TESTING

Spring Modulith must verify the module architecture.

Architecture verification is mandatory, not optional.

19.1 Spring Modulith Verification

Example:

class ArchitectureTest {

    ApplicationModules modules =
        ApplicationModules.of(WallcraftApplication.class);

    @Test
    void verifyApplicationModules() {
        modules.verify();
    }
}

This test must be part of the automated build.

19.2 Required Testing

Test Category| Verification
Architecture tests| Module boundaries and dependencies
API boundary tests| Public API contracts
Product tests| SKU ownership and lifecycle
Design tests| Design geometry and publication
Project tests| Project configuration and adaptations
BOM tests| Calculation and comparison correctness
TPS tests| Protected input and document generation
Authorization tests| Actor permissions
Persistence tests| Database ownership
Integration tests| Controlled module interactions
Migration tests| Flyway migration correctness
Storage tests| Module-level storage access

19.3 Mandatory Architecture Checks

1. No circular module dependencies.
2. No unauthorized internal package access.
3. No cross-module repository access.
4. No duplicate ownership of authoritative data.
5. No unauthorized Product Truth mutation.
6. No unauthorized modification of published Design Truth.
7. No unauthorized Actual BOM quantity mutation.
8. TPS cannot be invoked through the Project workflow before Actual BOM protection.
9. TPS cannot retrieve Project data through direct repository access.
10. BOM Calculation cannot mutate authoritative BOM records.
11. Babylon Core cannot contain business-domain persistence.
12. All module dependencies must be explicitly declared and verified.

---

20. ARCHITECTURAL GOVERNANCE RULES

The following rules are non-negotiable.

Rule 1 — Independent Authority

Product, Design and Project remain separate business authorities.

Rule 2 — Single Ownership

Every authoritative business fact has exactly one owner.

Rule 3 — Controlled Consumption

Other modules consume information through approved public interfaces.

Rule 4 — No Unauthorized Mutation

A consuming module cannot modify another module's authoritative information.

Rule 5 — Capability Separation

BOM Calculation and TPS Generation perform controlled operations without becoming additional Truth Domains.

Rule 6 — Persistence Ownership

Each module controls its own persistence and repositories.

Rule 7 — Explicit Dependencies

Every module dependency must be declared and verified.

Rule 8 — No Circular Dependencies

The dependency graph must remain acyclic.

Rule 9 — No Direct Cross-Module Persistence

Modules cannot directly access another module's private repositories or tables.

Rule 10 — Stable Identity

SKU, Design and Project identities must follow the approved identity contracts.

Rule 11 — No Unapproved Calculation

Geometry must not automatically generate BOM quantities without an approved calculation contract.

Rule 12 — No Unapproved Architecture Expansion

No additional business authority, module, microservice, database ownership or cross-module dependency may be introduced without architectural approval.

---

21. FINAL ARCHITECTURAL MODEL

This is a business model view: it shows authorities, outputs and the BOM and TPS flow. It is not the software dependency graph, which is defined only in Section 11.2b.

                 PERFECCITY WALLCRAFT OS
                   ONE MODULAR MONOLITH
                            |
                  SPRING BOOT APPLICATION
                            |
          +-----------------+-----------------+
          |                 |                 |
          v                 v                 v
       PRODUCT            DESIGN            PROJECT
       MODULE             MODULE             MODULE
          |                 |                 |
          v                 v                 v
     PRODUCT TRUTH      DESIGN TRUTH      PROJECT TRUTH
          |                 |                 |
        ADMIN             DESIGNER          CONSULTANT
          |                 |                 |
          v                 v                 v
      SKU MASTER      DESIGN TEMPLATE      PROJECT
                            |                 |
                            v                 v
                      REFERENCE BOM       ACTUAL BOM
                                              |
                                              v
                                         PREPARE
                                              |
                                              v
                                         VALIDATE
                                              |
                                              v
                                          APPROVE
                                              |
                                              v
                                          PROTECT
                                              |
                                              v
                                  PROTECTED TPS REQUEST
                                              |
                                              v
                                       TPS MODULE
                                              |
                                              v
                                       TPS DOCUMENT
                                              |
                                              v
                                        PDF STORAGE
                                              |
                                              v
                                   MANUFACTURING TEAM
                                         / CUSTOMER


             SHARED BUSINESS CAPABILITY MODULES

                    BOM CALCULATION
                           |
               Calculation / Comparison
                Validation / Variance


               SHARED TECHNICAL MODULES

                       SECURITY
                           |
                    INFRASTRUCTURE
                           |
                 PostgreSQL / Storage /
                  PDF / Observability


                 SHARED 3D FOUNDATION

                 @wallcraft/babylon-core
                           |
                +----------+----------+
                |          |          |
                v          v          v
              MINI PLM   MINI CAD   MINI CONFIGURATOR
                |          |          |
                v          v          v
             PRODUCT     DESIGN     PROJECT
                3D         3D         3D

---

22. FINAL ARCHITECTURAL RECOMMENDATION

Build Perfeccity WallCraft OS as one integrated Contract-Driven Modular Monolith using Spring Boot and Spring Modulith.

Maintain three independent business authorities.

Use separately bounded Spring Modulith capability modules for BOM Calculation and TPS Generation.

Keep Security and Infrastructure as technical modules.

Maintain one shared Babylon.js rendering foundation with three isolated application environments.

Use one PostgreSQL database with independently governed module persistence boundaries.

Do not convert the three Truth Domains into microservices.

Do not merge Product, Design and Project ownership.

Do not create additional business authorities merely to organize technical capabilities.

Do not permit shared infrastructure to become a business-data owner.

The Governing Business Relationship

PRODUCT TRUTH → DESIGN TRUTH → PROJECT TRUTH

Product Truth defines WHAT a product is.

Design Truth defines HOW multiple products are arranged and placed.

Project Truth defines HOW a published design is configured and adapted for an actual project.

The Governing Software Relationship

ONE MODULAR MONOLITH → CONTROLLED MODULE DEPENDENCIES → INDEPENDENT PERSISTENCE OWNERSHIP

The Governing BOM Relationship

REFERENCE BOM (DESIGN) + ACTUAL BOM (PROJECT) → BOM CALCULATION

Calculation results return to their respective owners.

Neither BOM is mutated by the calculation capability.

The Governing TPS Relationship

PROTECTED ACTUAL BOM → PROJECT-OWNED AUTHORIZATION → TPS GENERATION → PROTECTED TECHNICAL DOCUMENT

TPS Generation consumes protected project information without acquiring Project Truth ownership.

---

FINAL GOVERNING STATEMENT

Perfeccity WallCraft OS is one integrated software application with three independent business authorities, separately bounded capabilities, controlled module dependencies, independently owned persistence and shared technical infrastructure.

The architecture must preserve:

One Fact → One Authoritative Owner → Many Controlled Consumers.

One Product Truth → Many Design Templates → Many Project Configurations.

One Authority at Each Business Layer. Connected, Not Confused.

This document defines the target software architecture. It becomes the implementation baseline only after its module dependency graph, public API contracts, persistence ownership and acceptance tests are reconciled with the governing functional architecture and Implementation Contract Specification.


---

CHANGE RECORD — G4 v1.0 — DOCUMENTATION CORRIGENDA C1 AND C2

Corrigendum| Section| Change| Basis
AR-03| 12.1| Illustrative declarations replaced by explicit "allowedDependencies" declarations for all seven modules; verified Spring Modulith 1.4.14 semantics stated; "@NamedInterface" requirement stated for every api package| Owner approval 2026-12-05; L3 v1.4 §9.3; Phase 5 verification (annotation default inspected in spring-modulith-api 1.4.14; undeclared dependencies rejected by module verification)
AR-04| 11.2, 21| Diagram split into 11.2a Business Information Flow and 11.2b Software Dependency Graph; caption added to Section 21 identifying it as a business model view| Owner approval 2026-12-05; L3 v1.4 §9 (Q-04, Q-05)
AR-05 (Corrigendum C2)| 3, 4.2, 5.2, 6.2, 8.2| "web" (REST controllers, the module's HTTP adapter) added to the canonical internal structure of product, design, project and tps; Section 3 states the controller placement rule and lists the three controllers permitted outside internal/web| Owner approval 2026-12-05 (AR-05: "document the three controllers as permitted"); matches the existing implementation

Unchanged: the approval of G4 v1.0 under OD-1.4; Sections 1 to 10, 11.1, 11.3, 12.2 onward; all module boundaries, dependencies, ownership and business rules.
Version label: G4 v1.0 — Documentation Corrigenda C1 and C2 (owner decisions, 2026-12-05). The version number remains v1.0.
Not decided by these corrigenda: AR-06. ED-01 / Q-06 were closed separately by owner decision on 2026-12-05, on the verified Spring Modulith 1.4.14 semantics stated in Section 12.1 (recorded in docs/decisions/engineering-decisions.md).