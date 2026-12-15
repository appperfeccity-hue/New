import { Mesh } from '@babylonjs/core/Meshes/mesh';
import { MeshBuilder } from '@babylonjs/core/Meshes/meshBuilder';
import { Scene } from '@babylonjs/core/scene';
import { Vector3 } from '@babylonjs/core/Maths/math.vector';
import { VertexData } from '@babylonjs/core/Meshes/mesh.vertexData';
import { MM_TO_M, triangulate, type Point2 } from '../geometry';
import { MaterialLibrary, colourForKey } from '../materials';

export interface ZoneModel {
  id: string;
  label: string;
  polygon: Point2[];
  /** Fill colour of the zone (usually the primary SKU's colour). */
  colour?: string | null;
}

export interface MarkerModel {
  id: string;
  label: string;
  xMm: number;
  yMm: number;
  colour?: string | null;
}

export interface WallModel {
  widthMm: number;
  heightMm: number;
  zones: ZoneModel[];
  markers?: MarkerModel[];
  panelDepthMm?: number;
}

export interface RenderedWall {
  root: Mesh;
  zoneMeshes: Map<string, Mesh>;
  dispose(): void;
}

/** Builds a flat polygon mesh in the XY plane at depth z (metres). */
export function polygonMesh(name: string, ring: readonly Point2[], scene: Scene, z: number): Mesh {
  const mesh = new Mesh(name, scene);
  const positions: number[] = [];
  for (const [x, y] of ring) positions.push(x * MM_TO_M, y * MM_TO_M, z);
  const indices = triangulate(ring);
  const normals: number[] = [];
  const data = new VertexData();
  data.positions = positions;
  data.indices = indices;
  VertexData.ComputeNormals(positions, indices, normals);
  data.normals = normals;
  data.applyToMesh(mesh);
  return mesh;
}

/**
 * Renders a wall Layout: a backing wall, one panel per Zone and a marker per placement. Stateless: everything
 * is derived from the supplied model, and calling dispose() removes all created meshes. Zone geometry is rendered
 * exactly as validated by the geometry engine: it is never rescaled or otherwise derived here (BR-07, AC-15).
 */
export function renderWall(scene: Scene, model: WallModel): RenderedWall {
  const materials = new MaterialLibrary(scene);
  const w = model.widthMm;
  const h = model.heightMm;
  const root = new Mesh('wall-root', scene);

  const wall = MeshBuilder.CreateBox('wall', { width: w * MM_TO_M, height: h * MM_TO_M, depth: 0.1 }, scene);
  wall.position = new Vector3((w * MM_TO_M) / 2, (h * MM_TO_M) / 2, 0.05 + 0.001);
  wall.material = materials.finish('#d9d4cc');
  wall.parent = root;

  const depth = (model.panelDepthMm ?? 12) * MM_TO_M;
  const zoneMeshes = new Map<string, Mesh>();
  for (const zone of model.zones) {
    const mesh = polygonMesh(`zone-${zone.id}`, zone.polygon, scene, -depth);
    mesh.material = materials.finish(zone.colour ?? colourForKey(zone.label));
    mesh.parent = root;
    mesh.metadata = { zoneId: zone.id };
    zoneMeshes.set(zone.id, mesh);
    const edges = MeshBuilder.CreateLines(`zone-edge-${zone.id}`, {
      points: [...zone.polygon, zone.polygon[0]].map(([x, y]) =>
        new Vector3(x * MM_TO_M, y * MM_TO_M, -depth - 0.001)),
    }, scene);
    edges.color.set(0.2, 0.2, 0.2);
    edges.parent = root;
  }

  for (const m of model.markers ?? []) {
    const s = MeshBuilder.CreateSphere(`marker-${m.id}`, { diameter: 0.08 }, scene);
    s.position = new Vector3(m.xMm * MM_TO_M, m.yMm * MM_TO_M, -depth - 0.04);
    s.material = materials.finish(m.colour ?? '#333333');
    s.parent = root;
  }

  return {
    root,
    zoneMeshes,
    dispose() {
      root.dispose(false, true);
    },
  };
}
