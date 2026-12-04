import { ArcRotateCamera } from '@babylonjs/core/Cameras/arcRotateCamera';
import { Camera } from '@babylonjs/core/Cameras/camera';
import { Scene } from '@babylonjs/core/scene';
import { Vector3 } from '@babylonjs/core/Maths/math.vector';

/** Orbit camera looking at the wall front, framed to the given extents (metres). */
export function createOrbitCamera(scene: Scene, canvas: HTMLCanvasElement, widthM: number, heightM: number): ArcRotateCamera {
  const target = new Vector3(widthM / 2, heightM / 2, 0);
  const radius = Math.max(widthM, heightM) * 1.6 + 1;
  const camera = new ArcRotateCamera('orbit', -Math.PI / 2, Math.PI / 2.1, radius, target, scene);
  camera.lowerRadiusLimit = radius * 0.3;
  camera.upperRadiusLimit = radius * 3;
  camera.wheelDeltaPercentage = 0.01;
  camera.minZ = 0.01;
  camera.attachControl(canvas, true);
  return camera;
}

/** Orthographic elevation (front) view, as used for 2D-like inspection. */
export function setOrthographicFront(camera: ArcRotateCamera, widthM: number, heightM: number, aspect: number): void {
  camera.mode = Camera.ORTHOGRAPHIC_CAMERA;
  camera.alpha = -Math.PI / 2;
  camera.beta = Math.PI / 2;
  const half = Math.max(widthM / aspect, heightM) * 0.6;
  camera.orthoTop = half;
  camera.orthoBottom = -half;
  camera.orthoLeft = -half * aspect;
  camera.orthoRight = half * aspect;
}
