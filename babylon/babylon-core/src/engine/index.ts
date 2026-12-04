import { Color4 } from '@babylonjs/core/Maths/math.color';
import { Engine } from '@babylonjs/core/Engines/engine';
import { Scene } from '@babylonjs/core/scene';

export interface EngineHandle {
  engine: Engine;
  scene: Scene;
  dispose(): void;
}

/** Creates an engine + scene bound to a canvas and starts the render loop. The caller owns disposal. */
export function createEngine(canvas: HTMLCanvasElement, background = '#f4f5f7'): EngineHandle {
  const engine = new Engine(canvas, true, { preserveDrawingBuffer: true, stencil: true });
  const scene = new Scene(engine);
  scene.clearColor = Color4.FromHexString(background.length === 7 ? `${background}ff` : background);
  const onResize = () => engine.resize();
  window.addEventListener('resize', onResize);
  engine.runRenderLoop(() => scene.render());
  return {
    engine,
    scene,
    dispose() {
      window.removeEventListener('resize', onResize);
      scene.dispose();
      engine.dispose();
    },
  };
}
