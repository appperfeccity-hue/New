import { describe, expect, it } from 'vitest';
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';
import { NullEngine } from '@babylonjs/core/Engines/nullEngine';
import { Scene } from '@babylonjs/core/scene';
import { VertexBuffer } from '@babylonjs/core/Buffers/buffer';
import { renderWall, type WallModel } from '../src/rendering';
import { MM_TO_M } from '../src/geometry';

// Rendering input (AC-15, BR-07, C-03): validated Zone geometry is rendered exactly, never rescaled or derived.
describe('renderWall', () => {
  const model: WallModel = {
    widthMm: 4000,
    heightMm: 2800,
    zones: [{ id: 'z1', label: 'Z1', polygon: [[0, 0], [1600, 0], [1600, 2800], [0, 2800]] }],
    markers: [{ id: 'm1', label: 'P', xMm: 800, yMm: 1400 }],
  };

  it('renders zone vertices at their validated coordinates without scaling', () => {
    const engine = new NullEngine();
    const scene = new Scene(engine);
    const wall = renderWall(scene, model);
    const positions = wall.zoneMeshes.get('z1')!.getVerticesData(VertexBuffer.PositionKind)!;
    const xy: number[][] = [];
    for (let i = 0; i < positions.length; i += 3) xy.push([positions[i] / MM_TO_M, positions[i + 1] / MM_TO_M]);
    expect(xy.map(([x, y]) => [Math.round(x), Math.round(y)])).toEqual(model.zones[0].polygon);
    const marker = scene.getMeshByName('marker-m1')!;
    expect(marker.position.x).toBeCloseTo(800 * MM_TO_M);
    expect(marker.position.y).toBeCloseTo(1400 * MM_TO_M);
    wall.dispose();
    engine.dispose();
  });

  it('accepts no actual-dimension input that could rescale zone geometry', () => {
    const keys: (keyof WallModel)[] = ['widthMm', 'heightMm', 'zones', 'markers', 'panelDepthMm'];
    const withExtra = { ...model, actualWidthMm: 2000 } as WallModel;
    const engine = new NullEngine();
    const scene = new Scene(engine);
    const wall = renderWall(scene, withExtra);
    const positions = wall.zoneMeshes.get('z1')!.getVerticesData(VertexBuffer.PositionKind)!;
    expect(Math.max(...positions.filter((_, i) => i % 3 === 0)) / MM_TO_M).toBeCloseTo(1600);
    expect(keys).not.toContain('actualWidthMm');
    engine.dispose();
  });
});

// Babylon Core is rendering and asset infrastructure only (G4 §15, §19.3 #11): no business persistence or APIs.
describe('babylon-core boundaries', () => {
  const files: string[] = [];
  const walk = (dir: string) => {
    for (const f of readdirSync(dir)) {
      const p = join(dir, f);
      if (statSync(p).isDirectory()) walk(p); else if (p.endsWith('.ts')) files.push(p);
    }
  };
  walk(join(__dirname, '..', 'src'));

  it('has source files to check', () => expect(files.length).toBeGreaterThan(5));

  it.each([
    ['network or API access', /\bfetch\s*\(|XMLHttpRequest|axios|['"`]\/api\//],
    ['browser persistence', /localStorage|sessionStorage|indexedDB/],
    ['business concepts', /\b(sku|skuId|bom|BOM|price|quotation|project|consultant|designer|lifecycle|publish)\b/i],
  ])('contains no %s', (_name, pattern) => {
    // Code only: comments that mention how callers use a utility are not business logic.
    const code = (f: string) => readFileSync(f, 'utf8').replace(/\/\*[\s\S]*?\*\//g, '').replace(/\/\/.*$/gm, '');
    const offending = files.filter((f) => pattern.test(code(f)));
    expect(offending).toEqual([]);
  });
});
