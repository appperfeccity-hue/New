import { DirectionalLight } from '@babylonjs/core/Lights/directionalLight';
import { HemisphericLight } from '@babylonjs/core/Lights/hemisphericLight';
import { Scene } from '@babylonjs/core/scene';
import { Vector3 } from '@babylonjs/core/Maths/math.vector';

/** Standard soft interior rig: sky fill + a key light from upper left front. */
export function createStandardLighting(scene: Scene): { fill: HemisphericLight; key: DirectionalLight } {
  const fill = new HemisphericLight('fill', new Vector3(0, 1, -0.3), scene);
  fill.intensity = 0.75;
  const key = new DirectionalLight('key', new Vector3(0.4, -0.6, 1), scene);
  key.intensity = 0.55;
  return { fill, key };
}
