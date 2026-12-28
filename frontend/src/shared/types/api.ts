export type Role = 'ADMIN' | 'DESIGNER' | 'CONSULTANT';
export type BomClassification = 'PRIMARY' | 'OPTION' | 'ADD_ON';
export type SkuStatus = 'ACTIVE' | 'INACTIVE' | 'RETIRED';

export interface CurrentUser {
  username: string;
  displayName: string;
  role: Role;
}

export interface ProductSpecification {
  skuId: string;
  familyCode: string;
  categoryCode: string;
  profileCode: string;
  variantCode: string;
  name: string;
  description: string | null;
  status: SkuStatus;
  widthMm: number | null;
  heightMm: number | null;
  thicknessMm: number | null;
  coverageSqm: number | null;
  unitOfMeasure: string | null;
  finishCode: string | null;
  colourName: string | null;
  colourHex: string | null;
  material: string | null;
  installationProduct: boolean;
  permittedClassifications: BomClassification[];
  technicalSpecifications: Record<string, string>;
  /** Role in PRIMARY use; null when not assigned or not applicable. */
  primaryRole: ProductRole | null;
  /** Main SKU this one is a colour of, as linked by Admin. */
  colourOfSkuId: string | null;
  /** Null means not recorded, which is never a pass. */
  clearance: ProductClearance | null;
  /** Admin's statement about an OPTION product; null means not recorded. */
  optionLighting: OptionLighting | null;
}

export type OptionLighting = 'NOT_A_LIGHT' | 'PROFILE' | 'COVE';

export type ProductRole = 'PANEL' | 'SUPPORTING_PRODUCT';

export interface ProductClearance {
  required: boolean;
  leftMm: number | null;
  rightMm: number | null;
  aboveMm: number | null;
  belowMm: number | null;
  frontMm: number | null;
}

export interface SkuView {
  specification: ProductSpecification;
  hasImage: boolean;
  /** A published design uses the SKU as PRIMARY, so its role can no longer change. */
  roleLocked: boolean;
  createdAt: string;
  updatedAt: string;
}

export type SkuRequest = Omit<ProductSpecification, 'skuId' | 'status'>;

export interface MasterView {
  code: string;
  name: string;
  description: string | null;
  active: boolean;
}

export type MasterType = 'families' | 'categories' | 'profiles' | 'variants';

export interface ParameterDefinition {
  code: string;
  label: string;
  parameterType: string;
  dataType: string;
  unit: string | null;
  required: boolean;
  nullable: boolean;
  persistenceOwner: string;
  scope: string;
}

// ---------------------------------------------------------------- design

export interface DesignSummary {
  designId: string;
  name: string;
  wallType: string;
  status: string;
  publicationReference: string | null;
  publishedAt: string | null;
  updatedAt: string;
  layouts: number;
  zones: number;
}

export interface WallView {
  widthMm: number;
  heightMm: number;
  layoutXMm: number;
  layoutYMm: number;
}

/** Furniture or a decor light: bottom-left corner of the product from the bottom-left corner of the wall. */
export interface WallItem {
  wallItemId: number;
  skuId: string;
  xMm: number;
  yMm: number;
  required: boolean;
  notes: string | null;
}

export interface DesignWallItem extends WallItem {
  clearOfFittings: boolean;
}

export interface ZoneLimits {
  minWidthMm: number;
  maxWidthMm: number;
  minHeightMm: number;
  maxHeightMm: number;
}

export interface PlacementDetail {
  placementId: number;
  zoneId: number;
  skuId: string;
  classification: BomClassification;
  xMm: number;
  yMm: number;
  notes: string | null;
  offeredColours: string[];
}

export interface ZoneDetail {
  zoneId: number;
  label: string;
  faceIndex: number;
  areaMm2: number;
  centroidX: number;
  centroidY: number;
  polygon: [number, number][];
  adjacentFaces: number[];
  rectangular: boolean;
  drawnWidthMm: number;
  drawnHeightMm: number;
  limits: ZoneLimits | null;
  placements: PlacementDetail[];
}

export interface LayoutDetail {
  layoutId: number;
  label: string;
  widthMm: number;
  heightMm: number;
  geometryStatus: string;
  dxfFileName: string | null;
  geometryInput: Record<string, unknown> | null;
  geometryStats: Record<string, number> | null;
  geometryWarnings: string[] | null;
  geometryProcessedAt: string | null;
  wall: WallView | null;
  zones: ZoneDetail[];
  wallItems: DesignWallItem[];
}

export interface BomLine {
  lineNo: number;
  layoutId: number | null;
  zoneId: number | null;
  skuId: string;
  classification: BomClassification | null;
  quantity: number;
  unit: string;
  primaryAnchorLineNo: number | null;
  notes: string | null;
}

export interface DesignDetail {
  designId: string;
  name: string;
  description: string | null;
  wallType: string;
  status: string;
  publicationReference: string | null;
  publicationCount: number;
  publishedAt: string | null;
  updatedAt: string;
  wallPurpose: string | null;
  room: string | null;
  lightingType: string | null;
  layouts: LayoutDetail[];
  referenceBom: BomLine[];
  publicationBlockers: string[];
}

export interface DxfEntity {
  id: string;
  type: string;
  layer: string;
  supported: boolean;
  bounds: [number, number, number, number] | null;
  geometry: DxfPrimitive | null;
}

export type DxfPrimitive =
  | { x1: number; y1: number; x2: number; y2: number }
  | { cx: number; cy: number; radius: number; startDeg: number; endDeg: number }
  | { vertices: { x: number; y: number; bulge: number }[]; closed: boolean };

export interface DxfView {
  unit: string;
  unitDeclared: boolean;
  entities: DxfEntity[];
}

export interface DesignReference {
  designId: string;
  name: string;
  wallType: string;
  status: string;
  publicationReference: string;
  publishedAt: string;
  wallPurpose: string | null;
  room: string | null;
  lightingType: string | null;
  /** False for a design published before it had to state these facts; a new project cannot start from it. */
  selectable: boolean;
}

export interface PublishedDesignDetail {
  design: {
    reference: DesignReference;
    description: string | null;
    layouts: {
      layoutId: number;
      label: string;
      widthMm: number;
      heightMm: number;
      wall: WallView | null;
      wallItems: WallItem[];
      zones: {
        zoneId: number;
        label: string;
        faceIndex: number;
        areaMm2: number;
        polygon: [number, number][];
        limits: ZoneLimits | null;
        placements: { placementId: number; skuId: string; classification: string; xMm: number; yMm: number; notes: string | null; offeredColours: string[] }[];
      }[];
    }[];
  };
  referenceBom: BomLine[];
}

// ---------------------------------------------------------------- bom

export interface Violation {
  rule: string;
  level: string;
  scopeRef: string | null;
  lineRef: string | null;
  message: string;
}

export interface BomCalculationResult {
  bomLabel: string;
  totals: { skuId: string; unit: string; quantity: number; lineCount: number }[];
  violations: Violation[];
}

export interface VarianceReport {
  referenceLabel: string;
  actualLabel: string;
  lines: {
    skuId: string;
    unit: string;
    referenceQuantity: number | null;
    actualQuantity: number | null;
    delta: number;
    deltaPercent: number | null;
    status: 'MATCH' | 'INCREASED' | 'DECREASED' | 'ADDED' | 'REMOVED';
  }[];
}

// ---------------------------------------------------------------- project

export type ActualBomState = 'PREPARED' | 'VALIDATED' | 'APPROVED' | 'PROTECTED';

export interface ProjectSummary {
  configurationDesignId: string;
  name: string;
  siteName: string | null;
  sourceDesignId: string;
  sourceDesignName: string;
  sourcePublicationReference: string;
  actualBomState: ActualBomState;
  updatedAt: string;
}

export interface ProjectPlacement {
  placementId: number;
  sourceZoneId: number;
  designSkuId: string;
  skuId: string;
  classification: BomClassification;
  xMm: number | null;
  yMm: number | null;
  notes: string | null;
  /** Colour chosen for this project; null means the designed colour. */
  chosenSkuId: string | null;
  offeredColours: string[];
}

export interface ProjectWallItem extends WallItem {
  included: boolean;
}

/** What still stops approval, and who can resolve it. */
export interface CheckFinding {
  code: string;
  message: string;
  resolution: 'CONSULTANT' | 'DESIGNER' | 'ADMIN' | 'OPEN_DECISION';
}

export interface ProjectZone {
  sourceZoneId: number;
  label: string;
  areaMm2: number;
  polygon: [number, number][];
  /** Size in this project; null until the wall is entered, and for a zone that is not rectangular. */
  widthMm: number | null;
  heightMm: number | null;
  limits: ZoneLimits | null;
  placements: ProjectPlacement[];
}

export interface ProjectLayout {
  sourceLayoutId: number;
  label: string;
  designWidthMm: number;
  designHeightMm: number;
  actualWidthMm: number | null;
  actualHeightMm: number | null;
  wallWidthMm: number | null;
  wallHeightMm: number | null;
  publishedWall: WallView | null;
  zones: ProjectZone[];
  wallItems: ProjectWallItem[];
}

export interface ProjectBomLine {
  lineNo: number;
  sourceLayoutId: number | null;
  sourceZoneId: number | null;
  skuId: string;
  classification: BomClassification | null;
  quantity: number;
  unit: string;
  primaryAnchorLineNo: number | null;
  notes: string | null;
}

export interface TpsDetail {
  documentId: string;
  title: string | null;
  protectionReference: string;
  sizeBytes: number;
  sha256: string | null;
  generatedAt: string;
  requestedBy: string | null;
}

export interface ProjectDetail {
  configurationDesignId: string;
  name: string;
  siteName: string | null;
  siteAddress: string | null;
  sourceDesignId: string;
  sourceDesignName: string;
  sourcePublicationReference: string;
  sourceStillPublished: boolean;
  sourceReferenceBomAvailable: boolean;
  actualBomState: ActualBomState;
  createdBy: string | null;
  createdAt: string;
  updatedAt: string;
  validatedAt: string | null;
  approvedBy: string | null;
  approvedAt: string | null;
  /** A new one at every approval; the quotation states it. */
  approvalReference: string | null;
  acceptanceAndPaymentConfirmed: boolean | null;
  protectedBy: string | null;
  protectedAt: string | null;
  protectionReference: string | null;
  wallPurpose: string | null;
  wallType: string | null;
  furnitureChecked: boolean;
  /** Null once the Actual BOM is approved. */
  findings: CheckFinding[] | null;
  layouts: ProjectLayout[];
  adaptations: { id: number; sourceLayoutId: number | null; category: string; description: string; createdAt: string }[];
  actualBom: ProjectBomLine[];
  tpsDocuments: TpsDetail[];
  allowedActions: string[];
}

export interface TpsDocumentReference {
  documentId: string;
  title: string;
  sizeBytes: number;
  sha256: string;
  generatedAt: string;
}
