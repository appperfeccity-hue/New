/** Pure 2D polygon helpers (millimetres). No Babylon dependency, fully unit-testable. */
export type Point2 = readonly [number, number];

export interface Bounds {
  minX: number;
  minY: number;
  maxX: number;
  maxY: number;
}

/** Signed area (shoelace); positive for counter-clockwise rings. */
export function signedArea(ring: readonly Point2[]): number {
  let a = 0;
  for (let i = 0; i < ring.length; i++) {
    const [x1, y1] = ring[i];
    const [x2, y2] = ring[(i + 1) % ring.length];
    a += x1 * y2 - x2 * y1;
  }
  return a / 2;
}

export function area(ring: readonly Point2[]): number {
  return Math.abs(signedArea(ring));
}

export function centroid(ring: readonly Point2[]): Point2 {
  const a = signedArea(ring);
  if (a === 0) {
    const n = ring.length || 1;
    return [ring.reduce((s, p) => s + p[0], 0) / n, ring.reduce((s, p) => s + p[1], 0) / n];
  }
  let cx = 0;
  let cy = 0;
  for (let i = 0; i < ring.length; i++) {
    const [x1, y1] = ring[i];
    const [x2, y2] = ring[(i + 1) % ring.length];
    const f = x1 * y2 - x2 * y1;
    cx += (x1 + x2) * f;
    cy += (y1 + y2) * f;
  }
  return [cx / (6 * a), cy / (6 * a)];
}

export function bounds(points: readonly Point2[]): Bounds {
  let minX = Infinity;
  let minY = Infinity;
  let maxX = -Infinity;
  let maxY = -Infinity;
  for (const [x, y] of points) {
    minX = Math.min(minX, x);
    minY = Math.min(minY, y);
    maxX = Math.max(maxX, x);
    maxY = Math.max(maxY, y);
  }
  return { minX, minY, maxX, maxY };
}

/** Even-odd point-in-polygon test (boundary counts as inside). */
export function contains(ring: readonly Point2[], p: Point2): boolean {
  let inside = false;
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const [xi, yi] = ring[i];
    const [xj, yj] = ring[j];
    if (onSegment([xj, yj], [xi, yi], p)) return true;
    if (yi > p[1] !== yj > p[1] && p[0] < ((xj - xi) * (p[1] - yi)) / (yj - yi) + xi) inside = !inside;
  }
  return inside;
}

function onSegment(a: Point2, b: Point2, p: Point2): boolean {
  const cross = (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]);
  if (Math.abs(cross) > 1e-6) return false;
  return p[0] >= Math.min(a[0], b[0]) - 1e-9 && p[0] <= Math.max(a[0], b[0]) + 1e-9
    && p[1] >= Math.min(a[1], b[1]) - 1e-9 && p[1] <= Math.max(a[1], b[1]) + 1e-9;
}

/**
 * Ear-clipping triangulation of a simple polygon. Returns index triples into the input ring.
 * Collinear vertices (as produced by DCEL faces with T-junctions) are handled.
 */
export function triangulate(ring: readonly Point2[]): number[] {
  const n = ring.length;
  if (n < 3) return [];
  const idx = Array.from({ length: n }, (_, i) => i);
  if (signedArea(ring) < 0) idx.reverse();
  const out: number[] = [];
  let guard = 0;
  while (idx.length > 3 && guard++ < n * n) {
    let clipped = false;
    for (let i = 0; i < idx.length; i++) {
      const a = idx[(i + idx.length - 1) % idx.length];
      const b = idx[i];
      const c = idx[(i + 1) % idx.length];
      const cr = cross(ring[a], ring[b], ring[c]);
      if (cr < -1e-9) continue; // reflex
      if (Math.abs(cr) <= 1e-9) {
        // Collinear vertex: drop it without emitting a degenerate triangle.
        idx.splice(i, 1);
        clipped = true;
        break;
      }
      let ear = true;
      for (const k of idx) {
        if (k === a || k === b || k === c) continue;
        if (inTriangle(ring[k], ring[a], ring[b], ring[c])) {
          ear = false;
          break;
        }
      }
      if (ear) {
        out.push(a, b, c);
        idx.splice(i, 1);
        clipped = true;
        break;
      }
    }
    if (!clipped) break;
  }
  if (idx.length === 3 && Math.abs(cross(ring[idx[0]], ring[idx[1]], ring[idx[2]])) > 1e-9) {
    out.push(idx[0], idx[1], idx[2]);
  }
  return out;
}

function cross(a: Point2, b: Point2, c: Point2): number {
  return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
}

function inTriangle(p: Point2, a: Point2, b: Point2, c: Point2): boolean {
  const d1 = cross(a, b, p);
  const d2 = cross(b, c, p);
  const d3 = cross(c, a, p);
  return d1 >= 0 && d2 >= 0 && d3 >= 0 && !(p === a || p === b || p === c);
}
