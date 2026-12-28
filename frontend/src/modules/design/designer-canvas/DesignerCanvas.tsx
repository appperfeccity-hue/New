import { Fragment, useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api } from '../../../shared/api/client';
import type {
  BomCalculationResult, BomClassification, DesignDetail, DxfView, LayoutDetail, SkuView,
} from '../../../shared/types/api';
import { BomEditor, type BomRow } from '../../../shared/components/BomEditor';
import { DesignFactsCard, OfferedColours, WallCard, WallItemsCard, ZoneLimitsForm } from './DesignFacts';
import { DxfPreview } from './DxfPreview';
import { Wall3D } from '../../../shared/components/Wall3DLazy';
import { ZoneCanvas } from '../../../shared/components/ZoneCanvas';
import { Badge, Card, Field, Loading, Notice, ProblemAlert, fmtArea, fmtDate, useLoad } from '../../../shared/components/ui';

/** Screen 3 — Designer Canvas (Mini CAD): layouts, DXF, validated zones, placements, Reference BOM, publication. */
export function DesignerCanvas() {
  const { designId } = useParams();
  const navigate = useNavigate();
  const design = useLoad(() => api.get<DesignDetail>(`/api/design/designs/${designId}`), [designId]);
  const skus = useLoad(() => api.get<SkuView[]>('/api/product/skus'), []);
  const [layoutIdx, setLayoutIdx] = useState(0);
  const [error, setError] = useState<unknown>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [editing, setEditing] = useState(false);
  const [meta, setMeta] = useState({ name: '', description: '' });

  const d = design.data;
  const products = useMemo(() => (skus.data ?? []).map((s) => s.specification).filter((p) => p.status === 'ACTIVE'), [skus.data]);
  const colours = useMemo(() => new Map((skus.data ?? []).map((s) => [s.specification.skuId, s.specification.colourHex])), [skus.data]);

  const act = async (fn: () => Promise<DesignDetail | void>, message?: string) => {
    setError(null);
    setNotice(null);
    try {
      const r = await fn();
      if (r) design.setData(r); else design.reload();
      if (message) setNotice(message);
    } catch (e) {
      setError(e);
    }
  };

  if (!d) return <><ProblemAlert error={design.error} /><Loading /></>;
  const published = d.status === 'PUBLISHED';
  // Published and withdrawn designs never change; changes are made in a copy.
  const locked = d.status !== 'DRAFT';
  const layout = d.layouts[Math.min(layoutIdx, d.layouts.length - 1)];
  const base = `/api/design/designs/${d.designId}`;

  const bomRows: BomRow[] = d.referenceBom.map((l) => ({ ...l }));
  const scopes = d.layouts.map((l) => ({ layoutId: l.layoutId, label: `Layout ${l.label}`,
    zones: l.zones.map((z) => ({ zoneId: z.zoneId, label: z.label })) }));

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h1>{d.name} <code className="muted">{d.designId}</code></h1>
          <div className="row">
            <Badge value={d.status} />
            <span className="muted">{d.wallType} · updated {fmtDate(d.updatedAt)}</span>
            {d.publicationReference && <span>Publication <code>{d.publicationReference}</code></span>}
          </div>
        </div>
        <div className="toolbar">
          {!locked && <button className="btn" onClick={() => { setMeta({ name: d.name, description: d.description ?? '' }); setEditing(true); }}>Edit details</button>}
          {!published && <button className="btn btn-primary" disabled={d.publicationBlockers.length > 0}
            onClick={() => act(() => api.post(`${base}/publish`), 'Published to the Design Library')}>{locked ? 'Offer again' : 'Publish'}</button>}
          {published && <button className="btn" onClick={() => {
            if (confirm('Withdraw this design? New projects cannot select it. Existing projects keep it, and it stays locked.'))
              act(() => api.post(`${base}/unpublish`), 'Withdrawn. New projects cannot select this design.');
          }}>Withdraw</button>}
          {locked && <button className="btn" onClick={() => act(async () => {
            const copy = await api.post<DesignDetail>(`${base}/copy`);
            navigate(`/designer/designs/${copy.designId}`);
          })}>Copy as new design</button>}
          {!locked && <button className="btn btn-danger" onClick={() => {
            if (confirm(`Delete ${d.designId}?`)) act(async () => { await api.del(base); navigate('/designer/library'); });
          }}>Delete</button>}
        </div>
      </div>
      <ProblemAlert error={error ?? skus.error} onClose={() => setError(null)} />
      {notice && <Notice kind="success">{notice}</Notice>}
      {locked && <Notice kind="info">{published ? 'Published' : 'Withdrawn'} designs are read-only. Use “Copy as new design” to make changes.</Notice>}
      {!published && d.publicationBlockers.length > 0 && (
        <Notice kind="warn"><strong>{locked ? 'Cannot be offered again:' : 'Not ready to publish:'}</strong>
          <ul>{d.publicationBlockers.map((b, i) => <li key={i}>{b}</li>)}</ul></Notice>
      )}
      {editing && (
        <Card title="Design details">
          <div className="form-row">
            <Field label="Name"><input value={meta.name} onChange={(e) => setMeta({ ...meta, name: e.target.value })} /></Field>
            <Field label="Description"><input value={meta.description} onChange={(e) => setMeta({ ...meta, description: e.target.value })} /></Field>
            <button className="btn btn-primary" onClick={() => act(async () => { const r = await api.put<DesignDetail>(base, meta); setEditing(false); return r; })}>Save</button>
            <button className="btn" onClick={() => setEditing(false)}>Cancel</button>
          </div>
        </Card>
      )}

      <DesignFactsCard base={base} design={d} readOnly={locked} act={act} />

      {d.layouts.length > 1 && (
        <div className="tabs">
          {d.layouts.map((l, i) => (
            <button key={l.layoutId} className={`tab ${i === layoutIdx ? 'active' : ''}`} onClick={() => setLayoutIdx(i)}>
              Layout {l.label}</button>
          ))}
        </div>
      )}
      <LayoutPanel key={layout.layoutId} base={base} layout={layout} readOnly={locked} products={products}
        colours={colours} act={act} />

      <Card title="Reference BOM">
        <BomEditor rows={bomRows} scopes={scopes} products={products} readOnly={locked}
          onValidate={(rows) => api.post<BomCalculationResult>(`${base}/reference-bom/validate`, { lines: rows })}
          onSave={async (rows) => design.setData(await api.put<DesignDetail>(`${base}/reference-bom`, { lines: rows }))} />
      </Card>
    </div>
  );
}

interface PanelProps {
  base: string;
  layout: LayoutDetail;
  readOnly: boolean;
  products: SkuView['specification'][];
  colours: Map<string, string | null>;
  act: (fn: () => Promise<DesignDetail | void>, message?: string) => Promise<void>;
}

function LayoutPanel({ base, layout, readOnly, products, colours, act }: PanelProps) {
  const [size, setSize] = useState({ widthMm: layout.widthMm, heightMm: layout.heightMm });
  const [dxf, setDxf] = useState<DxfView | null>(null);
  const [selected, setSelected] = useState<Set<string>>(new Set((layout.geometryInput?.entityIds as string[]) ?? []));
  const [unit, setUnit] = useState<string>((layout.geometryInput?.unit as string) ?? '');
  const [origin, setOrigin] = useState({ x: Number(layout.geometryInput?.originX ?? 0), y: Number(layout.geometryInput?.originY ?? 0) });
  const [zoneId, setZoneId] = useState<number | null>(layout.zones[0]?.zoneId ?? null);
  const [placement, setPlacement] = useState<{ skuId: string; classification: BomClassification; xMm: number; yMm: number; notes: string }>(
    { skuId: '', classification: 'PRIMARY', xMm: 0, yMm: 0, notes: '' });
  const [view, setView] = useState<'2d' | '3d'>('2d');
  const [dxfError, setDxfError] = useState<unknown>(null);
  const url = `${base}/layouts/${layout.layoutId}`;
  const hasZones = layout.zones.length > 0;

  useEffect(() => {
    if (!layout.dxfFileName) return;
    api.get<DxfView>(`${url}/dxf`).then(setDxf).catch(setDxfError);
  }, [url, layout.dxfFileName]);

  const zone = layout.zones.find((z) => z.zoneId === zoneId) ?? null;
  const markers = layout.zones.flatMap((z) => z.placements.map((p) => ({
    id: p.placementId, zoneId: z.zoneId, label: p.skuId, x: Number(p.xMm), y: Number(p.yMm), colour: colours.get(p.skuId) })));
  const zoneFill = (zid: number) => {
    const z = layout.zones.find((x) => x.zoneId === zid);
    const primary = z?.placements.find((p) => p.classification === 'PRIMARY');
    return primary ? colours.get(primary.skuId) ?? null : null;
  };
  const confirmReset = () => !hasZones || confirm('This replaces the validated zones and deletes their placements. Continue?');

  return (
    <div className="grid-2 wide-right">
      <div>
        <Card title={`Layout ${layout.label} — dimensions`}>
          <div className="form-row">
            <Field label="Width (mm)"><input type="number" disabled={readOnly} value={size.widthMm}
              onChange={(e) => setSize({ ...size, widthMm: Number(e.target.value) })} /></Field>
            <Field label="Height (mm)"><input type="number" disabled={readOnly} value={size.heightMm}
              onChange={(e) => setSize({ ...size, heightMm: Number(e.target.value) })} /></Field>
            {!readOnly && <button className="btn" onClick={() => confirmReset() && act(() => api.put(url, { ...size, confirmReset: hasZones }), 'Layout resized')}>Apply</button>}
          </div>
        </Card>
        <WallCard base={base} layout={layout} readOnly={readOnly} act={act} />
        <Card title="DXF dividing geometry" actions={!readOnly && (
          <label className="btn btn-sm">Upload DXF
            <input type="file" accept=".dxf" hidden onChange={async (e) => {
              const f = e.target.files?.[0];
              if (!f) return;
              const fd = new FormData();
              fd.append('file', f);
              setDxfError(null);
              try {
                const v = await api.post<DxfView>(`${url}/dxf`, fd);
                setDxf(v);
                setSelected(new Set(v.entities.filter((x) => x.supported).map((x) => x.id)));
                setUnit(v.unitDeclared ? v.unit : '');
                act(async () => undefined);
              } catch (err) {
                setDxfError(err);
              }
              e.target.value = '';
            }} />
          </label>
        )}>
          <ProblemAlert error={dxfError} onClose={() => setDxfError(null)} />
          {layout.dxfFileName ? <p className="muted">{layout.dxfFileName} · unit {dxf?.unit}{dxf && !dxf.unitDeclared ? ' (not declared)' : ''}</p>
            : <p className="muted">No DXF uploaded. Process without a DXF to create a single zone.</p>}
          {dxf && <>
            <DxfPreview entities={dxf.entities} selected={selected} onToggle={(id) => {
              if (readOnly) return;
              const n = new Set(selected);
              if (n.has(id)) n.delete(id); else n.add(id);
              setSelected(n);
            }} />
            <p className="muted">{selected.size} of {dxf.entities.filter((x) => x.supported).length} supported entities selected · click to toggle</p>
          </>}
          {!readOnly && (
            <div className="form-row">
              <Field label="Source unit">
                <select value={unit} onChange={(e) => setUnit(e.target.value)}>
                  <option value="">From DXF</option>
                  {['MILLIMETRES', 'CENTIMETRES', 'METRES', 'INCHES', 'FEET'].map((u) => <option key={u}>{u}</option>)}
                </select>
              </Field>
              <Field label="Origin X"><input type="number" className="w-sm" value={origin.x} onChange={(e) => setOrigin({ ...origin, x: Number(e.target.value) })} /></Field>
              <Field label="Origin Y"><input type="number" className="w-sm" value={origin.y} onChange={(e) => setOrigin({ ...origin, y: Number(e.target.value) })} /></Field>
              <button className="btn btn-primary" onClick={() => confirmReset() && act(() => api.post(`${url}/geometry`, {
                entityIds: dxf ? [...selected] : [], unit: unit || null, originX: origin.x, originY: origin.y, confirmReset: hasZones,
              }), 'Geometry validated and zones released')}>Validate geometry</button>
            </div>
          )}
        </Card>
        {layout.geometryStats && (
          <Card title="Validated geometry">
            <dl className="kv">
              <dt>Status</dt><dd><Badge value={layout.geometryStatus} /></dd>
              <dt>Processed</dt><dd>{fmtDate(layout.geometryProcessedAt)}</dd>
              {Object.entries(layout.geometryStats).map(([k, v]) => <Fragment key={k}><dt>{k}</dt><dd>{String(v)}</dd></Fragment>)}
            </dl>
            {layout.geometryWarnings && layout.geometryWarnings.length > 0 && (
              <Notice kind="warn"><ul>{layout.geometryWarnings.map((w, i) => <li key={i}>{w}</li>)}</ul></Notice>)}
          </Card>
        )}
      </div>
      <div>
        <Card title="Zones & placements" actions={
          <div className="tabs">
            <button className={`tab ${view === '2d' ? 'active' : ''}`} onClick={() => setView('2d')}>2D</button>
            <button className={`tab ${view === '3d' ? 'active' : ''}`} onClick={() => setView('3d')}>3D</button>
          </div>
        }>
          {!hasZones ? <p className="muted">Validate the geometry to release zones.</p> : view === '2d' ? (
            <ZoneCanvas widthMm={Number(layout.widthMm)} heightMm={Number(layout.heightMm)} selectedZoneId={zoneId}
              zones={layout.zones.map((z) => ({ id: z.zoneId, label: z.label, polygon: z.polygon, fill: zoneFill(z.zoneId) }))}
              markers={markers}
              onZoneClick={(id, [x, y]) => { setZoneId(id); setPlacement((p) => ({ ...p, xMm: x, yMm: y })); }} />
          ) : (
            <Wall3D model={{ widthMm: Number(layout.widthMm), heightMm: Number(layout.heightMm),
              zones: layout.zones.map((z) => ({ id: String(z.zoneId), label: z.label, polygon: z.polygon, colour: zoneFill(z.zoneId) })),
              markers: markers.map((m) => ({ id: String(m.id), label: m.label, xMm: m.x, yMm: m.y, colour: m.colour })) }} />
          )}
          {zone && (
            <div className="zone-panel">
              <h3>Zone {zone.label} <span className="muted">· {fmtArea(zone.areaMm2)} · face {zone.faceIndex}</span></h3>
              <table className="table compact">
                <thead><tr><th>SKU</th><th>Class</th><th>X</th><th>Y</th><th>Offered colours</th><th>Notes</th>{!readOnly && <th />}</tr></thead>
                <tbody>
                  {zone.placements.map((p) => (
                    <tr key={p.placementId}>
                      <td><span className="swatch" style={{ background: colours.get(p.skuId) ?? 'transparent' }} /> {p.skuId}</td>
                      <td>{p.classification}</td><td>{Number(p.xMm)}</td><td>{Number(p.yMm)}</td>
                      <td>{products.find((x) => x.skuId === p.skuId)?.primaryRole === 'PANEL' && p.classification === 'PRIMARY'
                        ? <OfferedColours base={base} placement={p} readOnly={readOnly} act={act} /> : '—'}</td>
                      <td>{p.notes}</td>
                      {!readOnly && <td><button className="btn btn-sm btn-ghost"
                        onClick={() => act(() => api.del(`${base}/placements/${p.placementId}`))}>Remove</button></td>}
                    </tr>
                  ))}
                  {zone.placements.length === 0 && <tr><td colSpan={7} className="muted">No placements.</td></tr>}
                </tbody>
              </table>
              {!readOnly && (
                <div className="form-row">
                  <Field label="SKU">
                    <select value={placement.skuId} onChange={(e) => {
                      const p = products.find((x) => x.skuId === e.target.value);
                      setPlacement({ ...placement, skuId: e.target.value, classification: p?.permittedClassifications.find((c) => c !== 'ADD_ON') ?? placement.classification });
                    }}>
                      <option value="">Select…</option>
                      {products.filter((p) => !p.installationProduct && p.permittedClassifications.some((c) => c !== 'ADD_ON')).map((p) => <option key={p.skuId} value={p.skuId}>{p.skuId} — {p.name}</option>)}
                    </select>
                  </Field>
                  <Field label="Class">
                    <select value={placement.classification} onChange={(e) => setPlacement({ ...placement, classification: e.target.value as BomClassification })}>
                      {(products.find((p) => p.skuId === placement.skuId)?.permittedClassifications ?? ['PRIMARY', 'OPTION']).filter((c) => c !== 'ADD_ON')
                        .map((c) => <option key={c}>{c}</option>)}
                    </select>
                  </Field>
                  <Field label="X (mm)"><input type="number" className="w-sm" value={placement.xMm} onChange={(e) => setPlacement({ ...placement, xMm: Number(e.target.value) })} /></Field>
                  <Field label="Y (mm)"><input type="number" className="w-sm" value={placement.yMm} onChange={(e) => setPlacement({ ...placement, yMm: Number(e.target.value) })} /></Field>
                  <Field label="Notes"><input value={placement.notes} onChange={(e) => setPlacement({ ...placement, notes: e.target.value })} /></Field>
                  <button className="btn btn-primary" disabled={!placement.skuId}
                    onClick={() => act(() => api.post(`${base}/zones/${zone.zoneId}/placements`, { ...placement, notes: placement.notes || null }), 'Placement added')}>
                    Place</button>
                </div>
              )}
              <ZoneLimitsForm key={zone.zoneId} base={base} zone={zone} readOnly={readOnly} act={act} />
              {!readOnly && <p className="muted">Click inside a zone to pick it and set the position.</p>}
            </div>
          )}
        </Card>
        <WallItemsCard base={base} layout={layout} products={products} readOnly={readOnly} act={act} />
      </div>
    </div>
  );
}
