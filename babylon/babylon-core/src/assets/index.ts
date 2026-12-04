import { Scene } from '@babylonjs/core/scene';
import { Texture } from '@babylonjs/core/Materials/Textures/texture';

/** Loads a texture from a URL (e.g. a SKU image endpoint served with the user's credentials as a blob URL). */
export function loadTexture(scene: Scene, url: string): Promise<Texture> {
  return new Promise((resolve, reject) => {
    const t = new Texture(url, scene, false, true, Texture.TRILINEAR_SAMPLINGMODE,
      () => resolve(t), (message) => reject(new Error(message ?? 'Texture failed to load')));
  });
}
