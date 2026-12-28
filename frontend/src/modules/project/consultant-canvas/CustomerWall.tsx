import { useState } from 'react';
import { api } from '../../../shared/api/client';
import type { CheckFinding, ProductSpecification, ProjectDetail, ProjectLayout, ProjectPlacement } from '../../../shared/types/api';
import { WALL_PURPOSES, WALL_TYPES } from '../../../shared/designFacts';
import { Card, Field, Notice } from '../../../shared/components/ui';
import { WallView } from '../../../shared/components/WallView';

type Act = (fn: () => Promise<ProjectDetail | void>, message?: string) => Promise<void>;

interface Common {
  base: string;
  editable: boolean;
  act: Act;
}

const WHO: Record<CheckFinding['resolution'], string> = {
  CONSULTANT: 'You can resolve this', DESIGNER: 'Refer to the Designer', ADMIN: 'Admin must complete the product',
  OPEN_DECISION: 'Blocked until the rule is decided',
};

/** The check that must pass before approval, always on the values as they are now. */
export function CheckCard({ project }: { project: ProjectDetail }) {
  if (!project.findings) return null;
  return (
    <Card title="Check before approval">
      {project.findings.length === 0 ? <Notice kind="success">The project passes. The Actual BOM can be validated.</Notice> : (
        <table className="table compact">
          <thead><tr><th>To resolve</th><th>Who</th></tr></thead>
          <tbody>{project.findings.map((f, i) => <tr key={i}><td>{f.message}</td><td>{WHO[f.resolution]}</td></tr>)}</tbody>
        </table>
      )}
    </Card>
  );
}

/** Asked only of projects created before the customer's wall had to be stated. */
export function StateWallCard({ base, project, editable, act }: Common & { project: ProjectDetail }) {
  const [w, setW] = useState({ wallPurpose: '', wallType: '' });
  if (project.wallPurpose && project.wallType) {
    return <p className="muted">Customer's wall: {WALL_PURPOSES[project.wallPurpose] ?? project.wallPurpose} · {WALL_TYPES[project.wallType] ?? project.wallType}</p>;
  }
  if (!editable) return null;
  const pick = (label: string, key: keyof typeof w, options: Record<string, string>) => (
    <Field label={label}>
      <select value={w[key]} onChange={(e) => setW({ ...w, [key]: e.target.value })}>
        <option value="">Choose…</option>
        {Object.entries(options).map(([v, text]) => <option key={v} value={v}>{text}</option>)}
      </select>
    </Field>
  );
  return (
    <Card title="Customer's wall">
      <div className="form-row">
        {pick('Wall', 'wallPurpose', WALL_PURPOSES)}
        {pick('Shape', 'wallType', WALL_TYPES)}
        <button className="btn btn-primary" disabled={!w.wallPurpose || !w.wallType}
          onClick={() => act(() => api.put(`${base}/customer-wall`, w), 'Wall saved')}>Save</button>
      </div>
    </Card>
  );
}

/** Wall size typed by the Consultant; the layout size follows and is only shown. */
export function WallSizeCard({ base, layout, editable, act }: Common & { layout: ProjectLayout }) {
  const [w, setW] = useState({ wallWidthMm: layout.wallWidthMm ?? '', wallHeightMm: layout.wallHeightMm ?? '' } as { wallWidthMm: number | ''; wallHeightMm: number | '' });
  const input = (label: string, key: keyof typeof w) => (
    <Field label={label}><input type="number" min={0} disabled={!editable} value={w[key]}
      onChange={(e) => setW({ ...w, [key]: e.target.value === '' ? '' : Number(e.target.value) })} /></Field>
  );
  return (
    <Card title={`Customer's wall for layout ${layout.label}`}>
      {layout.publishedWall && <p className="muted">Designed for a wall of {Number(layout.publishedWall.widthMm)} × {Number(layout.publishedWall.heightMm)} mm</p>}
      <div className="form-row">
        {input('Wall width (mm)', 'wallWidthMm')}
        {input('Wall height (mm)', 'wallHeightMm')}
        {editable && <button className="btn btn-primary" disabled={!w.wallWidthMm || !w.wallHeightMm} onClick={() => {
          if (layout.wallWidthMm == null || confirm('This sets the zones of this layout back to the published proportion. Continue?'))
            act(() => api.put(`${base}/layouts/${layout.sourceLayoutId}/wall`, w), 'Wall saved');
        }}>Save wall</button>}
      </div>
      {layout.wallWidthMm != null && <p>Layout on this wall: {Number(layout.actualWidthMm)} × {Number(layout.actualHeightMm)} mm
        <span className="muted"> · follows the wall in proportion</span></p>}
    </Card>
  );
}

/** Zone sizes of this project, all saved together so that they can fill the layout. */
export function ZoneSizesCard({ base, layout, editable, act }: Common & { layout: ProjectLayout }) {
  const resizable = layout.zones.filter((z) => z.limits && z.widthMm != null);
  const [s, setS] = useState(() => resizable.map((z) => ({ zoneId: z.sourceZoneId, widthMm: Number(z.widthMm), heightMm: Number(z.heightMm) })));
  if (layout.wallWidthMm == null) return null;
  if (resizable.length === 0) return <Card title="Zone sizes"><p className="muted">These zones cannot be resized.</p></Card>;
  const set = (zoneId: number, patch: { widthMm?: number; heightMm?: number }) =>
    setS(s.map((x) => (x.zoneId === zoneId ? { ...x, ...patch } : x)));
  return (
    <Card title="Zone sizes">
      <table className="table compact">
        <thead><tr><th>Zone</th><th>Width (mm)</th><th>Permitted</th><th>Height (mm)</th><th>Permitted</th></tr></thead>
        <tbody>{resizable.map((z) => {
          const v = s.find((x) => x.zoneId === z.sourceZoneId)!;
          return (
            <tr key={z.sourceZoneId}>
              <td>{z.label}</td>
              <td><input type="number" step="any" min={0} className="w-sm" disabled={!editable} value={v.widthMm} onChange={(e) => set(v.zoneId, { widthMm: Number(e.target.value) })} /></td>
              <td>{Number(z.limits!.minWidthMm)} to {Number(z.limits!.maxWidthMm)}</td>
              <td><input type="number" step="any" min={0} className="w-sm" disabled={!editable} value={v.heightMm} onChange={(e) => set(v.zoneId, { heightMm: Number(e.target.value) })} /></td>
              <td>{Number(z.limits!.minHeightMm)} to {Number(z.limits!.maxHeightMm)}</td>
            </tr>
          );
        })}</tbody>
      </table>
      {editable && <button className="btn" onClick={() =>
        act(() => api.put(`${base}/layouts/${layout.sourceLayoutId}/zones`, { zones: s }), 'Zone sizes saved')}>Save zone sizes</button>}
      <p className="muted">The zones must fill the layout. The app reports a gap or overlap and never changes a size for you.</p>
    </Card>
  );
}

/** Colours the design offers for one wall panel. */
export function ColourChoice({ base, placement, products, editable, act }: Common & { placement: ProjectPlacement; products: ProductSpecification[] }) {
  const name = (sku: string) => products.find((p) => p.skuId === sku)?.colourName ?? sku;
  if (placement.offeredColours.length === 0) return <>{placement.classification === 'PRIMARY' ? name(placement.skuId) : '—'}</>;
  return (
    <select value={placement.chosenSkuId ?? ''} disabled={!editable} aria-label={`Colour of ${placement.skuId}`}
      onClick={(e) => e.stopPropagation()}
      onChange={(e) => act(() => api.put(`${base}/placements/${placement.placementId}/colour`, { skuId: e.target.value || null }), 'Colour saved')}>
      <option value="">{name(placement.skuId)} (designed)</option>
      {placement.offeredColours.map((sku) => <option key={sku} value={sku}>{name(sku)}</option>)}
    </select>
  );
}

/** Furniture and decor lights: optional items can be left out, nothing can be moved. */
export function FurnitureCard({ base, project, layout, products, editable, act }: Common & { project: ProjectDetail; layout: ProjectLayout; products: ProductSpecification[] }) {
  if (layout.wallItems.length === 0) return null;
  const wall = layout.wallWidthMm != null && layout.wallHeightMm != null && layout.publishedWall ? {
    widthMm: Number(layout.wallWidthMm), heightMm: Number(layout.wallHeightMm),
    layoutXMm: Number(layout.publishedWall.layoutXMm) * Number(layout.wallWidthMm) / Number(layout.publishedWall.widthMm),
    layoutYMm: Number(layout.publishedWall.layoutYMm) * Number(layout.wallHeightMm) / Number(layout.publishedWall.heightMm),
  } : null;
  return (
    <Card title={`Furniture and decor lights on the wall of layout ${layout.label}`}>
      {wall && <WallView wall={wall} layoutWidthMm={Number(layout.actualWidthMm)} layoutHeightMm={Number(layout.actualHeightMm)}
        items={layout.wallItems.filter((i) => i.included)} products={products} />}
      <table className="table compact">
        <thead><tr><th>In this project</th><th>SKU</th><th>From left (mm)</th><th>From floor (mm)</th><th>Mark</th><th>Notes</th></tr></thead>
        <tbody>{layout.wallItems.map((i) => (
          <tr key={i.wallItemId}>
            <td><input type="checkbox" aria-label={`Include ${i.skuId}`} checked={i.included} disabled={!editable || i.required}
              onChange={(e) => act(() => api.put(`${base}/wall-items/${i.wallItemId}/included`, { included: e.target.checked }))} /></td>
            <td>{i.skuId}</td><td>{Number(i.xMm)}</td><td>{Number(i.yMm)}</td><td>{i.required ? 'Required' : 'Optional'}</td><td>{i.notes}</td>
          </tr>
        ))}</tbody>
      </table>
      <label className="check"><input type="checkbox" checked={project.furnitureChecked} disabled={!editable}
        onChange={(e) => act(() => api.put(`${base}/furniture-check`, { checked: e.target.checked }))} /> I checked that the furniture does not
        block the installation, access or use of lights and trims at these sizes</label>
      <p className="muted">Placed by the Designer. Items keep their distance from the left edge and the floor. When you leave one out, correct the Actual BOM too.</p>
    </Card>
  );
}
