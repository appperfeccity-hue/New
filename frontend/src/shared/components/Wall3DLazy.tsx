import { Suspense, lazy } from 'react';
import type { WallModel } from '@wallcraft/babylon-core';

const Inner = lazy(() => import('./Wall3D').then((m) => ({ default: m.Wall3D })));

/** Code-split 3D view: Babylon.js is only downloaded when a user opens the 3D tab. */
export function Wall3D(props: { model: WallModel; height?: number }) {
  return (
    <Suspense fallback={<div className="loading">Loading 3D engine…</div>}>
      <Inner {...props} />
    </Suspense>
  );
}
