# REST API

All endpoints are under `/api`. They use HTTP Basic authentication and are stateless.

Errors are RFC 7807 `application/problem+json` responses with three extra fields:

- `code`: a machine-readable error code;
- `module`: the module that raised the error;
- `violations`: a list of human-readable rule violations.

| Status | Meaning |
|---|---|
| 401 | Not authenticated |
| 403 | Role not allowed |
| 404 | Resource not found |
| 409 | State conflict (for example, the item is published, locked or not eligible) |
| 422 | Business rule rejected |

## Security
| Method | Path | Roles |
|---|---|---|
| GET | `/api/security/me` | any authenticated |

## Product — `/api/product` (reads: all roles; writes: ADMIN)
| Method | Path | Description |
|---|---|---|
| GET | `/skus` | List all SKUs |
| GET | `/skus/{skuId}` | SKU detail |
| POST | `/skus` | Create a SKU. The ID is generated from family, category, profile and variant. |
| PUT | `/skus/{skuId}` | Update attributes (full replacement, including `primaryRole`, `colourOfSkuId`, `clearance` and `optionLighting`). Identity changes return 422; a role or PRIMARY change on a locked SKU returns 409 `PRODUCT_ROLE_LOCKED`. |
| PUT | `/skus/{skuId}/status` | Set status: `ACTIVE`, `INACTIVE` or `RETIRED` |
| DELETE | `/skus/{skuId}` | Retire the SKU (soft delete; the ID is never reused) |
| GET | `/skus/{skuId}/variants` | Active SKUs that Admin linked as colours of the same product |
| POST/GET | `/skus/{skuId}/image` | Upload or download the SKU image (multipart `file`) |
| GET/POST | `/masters/{families\|categories\|profiles\|variants}` | Identity masters |
| PUT | `/masters/{type}/{code}` | Update a master entry |
| GET | `/parameters` | Canonical Parameter Dictionary |

## Design — `/api/design` (DESIGNER)
| Method | Path | Description |
|---|---|---|
| GET/POST | `/designs` | List or create designs (`{name, description, wallType: STRAIGHT\|L_CORNER}`) |
| GET/PUT/DELETE | `/designs/{id}` | Detail, rename, or delete a draft |
| PUT | `/designs/{id}/layouts/{layoutId}` | Resize (`{widthMm, heightMm, confirmReset}`) |
| POST/GET | `/designs/{id}/layouts/{layoutId}/dxf` | Upload a DXF (multipart `file`) or list its entities |
| POST | `/designs/{id}/layouts/{layoutId}/geometry` | Validate geometry (`{entityIds, unit, originX, originY, confirmReset}`) and release zones |
| POST | `/designs/{id}/zones/{zoneId}/placements` | Add a placement (`{skuId, classification, xMm, yMm, notes}`) |
| PUT/DELETE | `/designs/{id}/placements/{placementId}` | Update or remove a placement |
| POST | `/designs/{id}/reference-bom/validate` | Dry-run the BOM rules and return totals |
| PUT | `/designs/{id}/reference-bom` | Save the Reference BOM; 422 if invalid |
| POST | `/designs/{id}/publish` / `unpublish` | Publish a draft, withdraw a design, or offer a withdrawn design again unchanged (same publication reference) |
| PUT | `/designs/{id}/facts` | State `{wallPurpose, room, lightingType}` (full replacement; null = not stated) |
| PUT | `/designs/{id}/layouts/{layoutId}/wall` | State the wall the layout was drawn for: `{wallWidthMm, wallHeightMm, xMm, yMm}` |
| POST | `/designs/{id}/layouts/{layoutId}/wall-items` | Place furniture or a decor light on the wall: `{skuId, xMm, yMm, required, clearOfFittings, notes}` |
| PUT/DELETE | `/designs/{id}/wall-items/{wallItemId}` | Change or remove a wall item |
| PUT | `/designs/{id}/zones/{zoneId}/limits` | Sizes a project may give a rectangular zone: `{minWidthMm, maxWidthMm, minHeightMm, maxHeightMm}` |
| PUT | `/designs/{id}/placements/{placementId}/colours` | Further linked colours offered for a wall panel: `{skuIds}` |
| POST | `/designs/{id}/copy` | Copy a published or withdrawn design as a new draft (`{name}` optional) |

## Design Library — `/api/design/library/published` (DESIGNER, CONSULTANT)
| Method | Path | Description |
|---|---|---|
| GET | `/` | Published designs |
| GET | `/{designId}` | Published design snapshot and its Reference BOM |

## Project — `/api/project` (CONSULTANT)
| Method | Path | Description |
|---|---|---|
| GET/POST | `/projects` | List projects, or create one from a published design (`{designId, name, siteName, siteAddress, wallPurpose, wallType, copyReferenceBom}`) |
| GET/PUT | `/projects/{id}` | Detail (including `allowedActions` and the open `findings`) or rename |
| PUT | `/projects/{id}/customer-wall` | State the wall purpose and shape of an older project (`{wallPurpose, wallType}`) |
| PUT | `/projects/{id}/layouts/{layoutId}/wall` | Enter the customer's wall (`{wallWidthMm, wallHeightMm}`); the layout follows in proportion |
| PUT | `/projects/{id}/layouts/{layoutId}/zones` | Size all rectangular zones of a layout (`{zones: [{zoneId, widthMm, heightMm}]}`) |
| PUT | `/projects/{id}/placements/{placementId}/colour` | Choose an offered colour (`{skuId}`; null for the designed colour) |
| PUT | `/projects/{id}/wall-items/{wallItemId}/included` | Include or leave out an optional item (`{included}`) |
| PUT | `/projects/{id}/furniture-check` | Confirm that furniture does not block lights or trims (`{checked}`) |
| POST/DELETE | `/projects/{id}/adaptations[/{adaptationId}]` | Record or remove a site adaptation |
| POST | `/projects/{id}/actual-bom/copy-reference` | Copy the Reference BOM into the Actual BOM |
| POST | `/projects/{id}/actual-bom/preview` | Dry-run the BOM rules |
| PUT | `/projects/{id}/actual-bom` | Save the Actual BOM (only in `PREPARED`) |
| GET | `/projects/{id}/actual-bom/variance` | Variance against the Reference BOM |
| POST | `/projects/{id}/actual-bom/{validate\|approve\|protect\|reopen}` | Lifecycle transitions; `protect` needs `{approvalReference, quotationAccepted, paymentVerified}` |
| GET | `/projects/{id}/quotation-list` | Product list for the quotation as a PDF, without prices (only when approved; otherwise 409) |
| POST | `/projects/{id}/tps` | Generate a TPS (only when `PROTECTED`; otherwise 409) |
| GET | `/projects/{id}/tps/{documentId}/content` | TPS PDF |

## TPS — `/api/tps` (CONSULTANT)
| Method | Path | Description |
|---|---|---|
| GET | `/documents/{documentId}` | TPS document metadata |
| GET | `/documents/{documentId}/content` | TPS PDF |
