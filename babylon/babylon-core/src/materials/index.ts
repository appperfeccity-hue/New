import { Color3 } from '@babylonjs/core/Maths/math.color';
import { Scene } from '@babylonjs/core/scene';
import { StandardMaterial } from '@babylonjs/core/Materials/standardMaterial';
import { parseHexColour } from './colours';

export { colourForKey, parseHexColour } from './colours';

/** Caches one material per colour within a scene. */
export class MaterialLibrary {
  private readonly cache = new Map<string, StandardMaterial>();

  constructor(private readonly scene: Scene) {}

  finish(hex: string, alpha = 1): StandardMaterial {
    const key = `${hex}|${alpha}`;
    let m = this.cache.get(key);
    if (!m) {
      const rgb = parseHexColour(hex) ?? [0.8, 0.8, 0.8];
      m = new StandardMaterial(`mat-${key}`, this.scene);
      m.diffuseColor = new Color3(rgb[0], rgb[1], rgb[2]);
      m.specularColor = new Color3(0.08, 0.08, 0.08);
      m.alpha = alpha;
      m.backFaceCulling = false;
      this.cache.set(key, m);
    }
    return m;
  }
}
