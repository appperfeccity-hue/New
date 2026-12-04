import { useEffect, useRef } from 'react';
import {
  createEngine, createOrbitCamera, createStandardLighting, renderWall, MM_TO_M, type WallModel,
} from '@wallcraft/babylon-core';

/** 3D preview of one Layout rendered with the shared @wallcraft/babylon-core library. */
export function Wall3D({ model, height = 360 }: { model: WallModel; height?: number }) {
  const canvas = useRef<HTMLCanvasElement>(null);
  const key = JSON.stringify(model);

  useEffect(() => {
    if (!canvas.current) return;
    let handle: ReturnType<typeof createEngine> | null = null;
    try {
      handle = createEngine(canvas.current);
    } catch {
      return; // WebGL unavailable: the 2D view remains authoritative.
    }
    const w = (model.actualWidthMm ?? model.widthMm) * MM_TO_M;
    const h = (model.actualHeightMm ?? model.heightMm) * MM_TO_M;
    createOrbitCamera(handle.scene, canvas.current, w, h);
    createStandardLighting(handle.scene);
    renderWall(handle.scene, model);
    return () => handle?.dispose();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key]);

  return <canvas ref={canvas} className="wall-3d" style={{ height }} />;
}
