import { useState } from 'react';
import { api } from '../../../shared/api/client';
import type { DesignDetail, DesignWallItem, LayoutDetail, PlacementDetail, ProductSpecification, ZoneDetail } from '../../../shared/types/api';
import { LIGHTING_TYPES, ROOMS, WALL_PURPOSES } from '../../../shared/designFacts';
import { Card, Field, useLoad } from '../../../shared/components/ui';
import { WallView } from '../../../shared/components/WallView';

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

const EMPTY_ITEM = { skuId: '', xMm: 0, yMm: 0, required: '' as '' | 'yes' | 'no', clearOfFittings: false, notes: '' };

/** Furniture and decor lights on the wall, outside zones. The Designer owns every position. */
export function WallItemsCard({ base, layout, products, readOnly, act }: Common & { layout: LayoutDetail; products: ProductSpecification[] }) {
  const [editing, setEditing] = useState<number | null>(null);
  const [f, setF] = useState(EMPTY_ITEM);
  const addOns = products.filter((p) => p.permittedClassifications.includes('ADD_ON'));
  const close = () => { setEditing(null); setF(EMPTY_ITEM); };
  const edit = (i: DesignWallItem) => {
    setEditing(i.wallItemId);
    setF({ skuId: i.skuId, xMm: Number(i.xMm), yMm: Number(i.yMm), required: i.required ? 'yes' : 'no', clearOfFittings: i.clearOfFittings, notes: i.notes ?? '' });
  };
  // A new product or position needs a new check against lights and trims.
  const move = (patch: Partial<typeof f>) => setF({ ...f, ...patch, clearOfFittings: false });
  const save = () => act(async () => {
    const body = { ...f, required: f.required === '' ? null : f.required === 'yes', notes: f.notes || null };
    const d = editing === null
      ? await api.post<DesignDetail>(`${base}/layouts/${layout.layoutId}/wall-items`, body)
      : await api.put<DesignDetail>(`${base}/wall-items/${editing}`, body);
    close();
    return d;
  }, 'Wall item saved');
  if (!layout.wall) return <Card title="Furniture and decor lights"><p className="muted">Save the wall for this layout first.</p></Card>;
  return (
    <Card title="Furniture and decor lights">
      <WallView wall={layout.wall} layoutWidthMm={layout.widthMm} layoutHeightMm={layout.heightMm} items={layout.wallItems} products={products} />
      <table className="table compact">
        <thead><tr><th>SKU</th><th>From left</th><th>From floor</th><th>Mark</th><th>Clear of lights and trims</th><th>Notes</th>{!readOnly && <th />}</tr></thead>
        <tbody>
          {layout.wallItems.map((i) => (
            <tr key={i.wallItemId}>
              <td>{i.skuId}</td><td>{Number(i.xMm)}</td><td>{Number(i.yMm)}</td><td>{i.required ? 'Required' : 'Optional'}</td>
              <td>{i.clearOfFittings ? 'Checked' : 'Not checked'}</td><td>{i.notes}</td>
              {!readOnly && <td className="nowrap">
                <button className="btn btn-sm" onClick={() => edit(i)}>Edit</button>
                <button className="btn btn-sm btn-ghost" onClick={() => { close(); act(() => api.del(`${base}/wall-items/${i.wallItemId}`)); }}>Remove</button>
              </td>}
            </tr>
          ))}
          {layout.wallItems.length === 0 && <tr><td colSpan={7} className="muted">Nothing on the wall.</td></tr>}
        </tbody>
      </table>
      {!readOnly && (
        <div className="form-row">
          <Field label="Product">
            <select value={f.skuId} onChange={(e) => move({ skuId: e.target.value })}>
              <option value="">Select…</option>
              {addOns.map((p) => <option key={p.skuId} value={p.skuId}>{p.skuId} — {p.name}</option>)}
            </select>
          </Field>
          <Field label="From left (mm)"><input type="number" min={0} className="w-sm" value={f.xMm} onChange={(e) => move({ xMm: Number(e.target.value) })} /></Field>
          <Field label="From floor (mm)"><input type="number" min={0} className="w-sm" value={f.yMm} onChange={(e) => move({ yMm: Number(e.target.value) })} /></Field>
          <Field label="Mark">
            <select value={f.required} onChange={(e) => setF({ ...f, required: e.target.value as typeof f.required })}>
              <option value="">Choose…</option><option value="yes">Required</option><option value="no">Optional</option>
            </select>
          </Field>
          <label className="check"><input type="checkbox" checked={f.clearOfFittings}
            onChange={(e) => setF({ ...f, clearOfFittings: e.target.checked })} /> I checked that it does not block lights or trims</label>
          <Field label="Notes"><input value={f.notes} onChange={(e) => setF({ ...f, notes: e.target.value })} /></Field>
          <button className="btn btn-primary" disabled={!f.skuId || !f.required} onClick={save}>{editing === null ? 'Place on wall' : 'Save'}</button>
          {editing !== null && <button className="btn" onClick={close}>Cancel</button>}
        </div>
      )}
    </Card>
  );
}
