import { useState } from 'react';
import { api } from '../../../shared/api/client';
import type { DesignDetail, LayoutDetail, PlacementDetail, ProductSpecification, ZoneDetail } from '../../../shared/types/api';
import { LIGHTING_TYPES, ROOMS, WALL_PURPOSES } from '../../../shared/designFacts';
import { Card, Field, useLoad } from '../../../shared/components/ui';

type Act = (fn: () => Promise<DesignDetail | void>, message?: string) => Promise<void>;

interface Common {
  base: string;
  readOnly: boolean;
  act: Act;
}

/** Wall purpose, room and lighting of the whole design. Each choice is saved at once; all are needed to publish. */
export function DesignFactsCard({ base, design, readOnly, act }: Common & { design: DesignDetail }) {
  const facts = { wallPurpose: design.wallPurpose, room: design.room, lightingType: design.lightingType };
  const choice = (label: string, key: keyof typeof facts, options: Record<string, string>, hint?: string) => (
    <Field label={label} hint={hint}>
      <select value={facts[key] ?? ''} disabled={readOnly}
        onChange={(e) => act(() => api.put(`${base}/facts`, { ...facts, [key]: e.target.value || null }), `${label} saved`)}>
        <option value="">Not stated</option>
        {Object.entries(options).map(([v, text]) => <option key={v} value={v}>{text}</option>)}
      </select>
    </Field>
  );
  return (
    <Card title="Wall, room and lighting">
      <div className="form-grid">
        {choice('Wall purpose', 'wallPurpose', WALL_PURPOSES, 'With the wall shape, decides which customers can choose it.')}
        {choice('Room', 'room', ROOMS, 'For information.')}
        {choice('Lighting', 'lightingType', LIGHTING_TYPES, 'One type for each design.')}
      </div>
    </Card>
  );
}

/** The wall a layout was drawn for and where the layout sits on it. */
export function WallCard({ base, layout, readOnly, act }: Common & { layout: LayoutDetail }) {
  const [w, setW] = useState({
    wallWidthMm: Number(layout.wall?.widthMm ?? layout.widthMm), wallHeightMm: Number(layout.wall?.heightMm ?? layout.heightMm),
    xMm: Number(layout.wall?.layoutXMm ?? 0), yMm: Number(layout.wall?.layoutYMm ?? 0),
  });
  const input = (label: string, key: keyof typeof w) => (
    <Field label={label}><input type="number" min={0} className="w-sm" disabled={readOnly} value={w[key]}
      onChange={(e) => setW({ ...w, [key]: Number(e.target.value) })} /></Field>
  );
  return (
    <Card title={`Wall for layout ${layout.label}`}>
      {!layout.wall && <p className="muted">Not stated yet. Check the values and save them.</p>}
      <div className="form-row">
        {input('Wall width (mm)', 'wallWidthMm')}
        {input('Wall height (mm)', 'wallHeightMm')}
        {input('Layout from left (mm)', 'xMm')}
        {input('Layout from floor (mm)', 'yMm')}
        {!readOnly && <button className="btn" onClick={() =>
          act(() => api.put(`${base}/layouts/${layout.layoutId}/wall`, w), 'Wall saved')}>Save wall</button>}
      </div>
    </Card>
  );
}

/** How far a project may resize this zone. */
export function ZoneLimitsForm({ base, zone, readOnly, act }: Common & { zone: ZoneDetail }) {
  const drawn = { minWidthMm: zone.drawnWidthMm, maxWidthMm: zone.drawnWidthMm, minHeightMm: zone.drawnHeightMm, maxHeightMm: zone.drawnHeightMm };
  const [l, setL] = useState({
    minWidthMm: Number(zone.limits?.minWidthMm ?? drawn.minWidthMm), maxWidthMm: Number(zone.limits?.maxWidthMm ?? drawn.maxWidthMm),
    minHeightMm: Number(zone.limits?.minHeightMm ?? drawn.minHeightMm), maxHeightMm: Number(zone.limits?.maxHeightMm ?? drawn.maxHeightMm),
  });
  if (!zone.rectangular) return <p className="muted">This zone is not rectangular, so a project cannot resize it.</p>;
  const save = (v: typeof l) => { setL(v); return act(() => api.put(`${base}/zones/${zone.zoneId}/limits`, v), 'Zone limits saved'); };
  const input = (label: string, key: keyof typeof l) => (
    <Field label={label}><input type="number" min={0} step="any" className="w-sm" disabled={readOnly} value={l[key]}
      onChange={(e) => setL({ ...l, [key]: Number(e.target.value) })} /></Field>
  );
  return (
    <>
      <h4>Size limits <span className="muted">· drawn {zone.drawnWidthMm.toFixed(0)} × {zone.drawnHeightMm.toFixed(0)} mm
        {zone.limits ? '' : ' · not stated yet'}</span></h4>
      <div className="form-row">
        {input('Min width', 'minWidthMm')}
        {input('Max width', 'maxWidthMm')}
        {input('Min height', 'minHeightMm')}
        {input('Max height', 'maxHeightMm')}
        {!readOnly && <button className="btn" onClick={() => save(l)}>Save limits</button>}
        {!readOnly && <button className="btn" onClick={() => save(drawn)}>Keep this size fixed</button>}
      </div>
    </>
  );
}

/** Further colours of a placed wall panel that the Consultant may choose. */
export function OfferedColours({ base, placement, readOnly, act }: Common & { placement: PlacementDetail }) {
  const linked = useLoad(() => api.get<ProductSpecification[]>(`/api/product/skus/${placement.skuId}/variants`), [placement.skuId]);
  const others = (linked.data ?? []).filter((p) => p.skuId !== placement.skuId);
  // An offer that is no longer linked stays visible, so that the Designer can remove it.
  const stale = placement.offeredColours.filter((id) => linked.data && !others.some((p) => p.skuId === id));
  if (others.length === 0 && stale.length === 0) return <span className="muted">No linked colours</span>;
  const toggle = (id: string, on: boolean) => act(() => api.put(`${base}/placements/${placement.placementId}/colours`, {
    skuIds: on ? [...placement.offeredColours, id] : placement.offeredColours.filter((x) => x !== id),
  }), 'Offered colours saved');
  const box = (id: string, text: string) => (
    <label key={id} className="check">
      <input type="checkbox" disabled={readOnly} checked={placement.offeredColours.includes(id)}
        onChange={(e) => toggle(id, e.target.checked)} /> {text}
    </label>
  );
  return <>{others.map((p) => box(p.skuId, p.colourName ?? p.skuId))}{stale.map((id) => box(id, `${id} (no longer linked)`))}</>;
}
