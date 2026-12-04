import { describe, expect, it } from 'vitest';
import { area, bounds, centroid, contains, signedArea, triangulate, type Point2 } from '../src/geometry';
import { colourForKey, parseHexColour } from '../src/materials/colours';

const square: Point2[] = [[0, 0], [10, 0], [10, 10], [0, 10]];
const lShape: Point2[] = [[0, 0], [20, 0], [20, 10], [10, 10], [10, 20], [0, 20]];
// DCEL face with a T-junction vertex on its boundary.
const tJunction: Point2[] = [[0, 0], [1600, 0], [1600, 1400], [1600, 2800], [0, 2800]];

function triArea(ring: Point2[], idx: number[]): number {
  let s = 0;
  for (let i = 0; i < idx.length; i += 3) s += area([ring[idx[i]], ring[idx[i + 1]], ring[idx[i + 2]]]);
  return s;
}

describe('polygon helpers', () => {
  it('computes area and orientation', () => {
    expect(signedArea(square)).toBe(100);
    expect(signedArea([...square].reverse())).toBe(-100);
    expect(area(lShape)).toBe(300);
  });

  it('computes centroid and bounds', () => {
    expect(centroid(square)).toEqual([5, 5]);
    expect(bounds(lShape)).toEqual({ minX: 0, minY: 0, maxX: 20, maxY: 20 });
  });

  it('tests containment including the boundary', () => {
    expect(contains(lShape, [5, 5])).toBe(true);
    expect(contains(lShape, [15, 15])).toBe(false);
    expect(contains(square, [10, 5])).toBe(true);
  });

  it.each([['square', square], ['L shape', lShape], ['T-junction', tJunction], ['clockwise', [...lShape].reverse()]])(
    'triangulates %s without losing area', (_, ring) => {
      const idx = triangulate(ring as Point2[]);
      expect(idx.length % 3).toBe(0);
      expect(triArea(ring as Point2[], idx)).toBeCloseTo(area(ring as Point2[]), 6);
    });
});

describe('colours', () => {
  it('parses hex colours', () => {
    expect(parseHexColour('#ff0000')).toEqual([1, 0, 0]);
    expect(parseHexColour('0f0')).toEqual([0, 1, 0]);
    expect(parseHexColour('red')).toBeNull();
  });

  it('derives stable colours from keys', () => {
    expect(colourForKey('Z1')).toBe(colourForKey('Z1'));
    expect(colourForKey('Z1')).toMatch(/^#[0-9a-f]{6}$/);
  });
});
