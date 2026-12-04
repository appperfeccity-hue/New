import { useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../../api/client';
import type {
  ActualBomState, BomCalculationResult, ProductSpecification, ProjectDetail, ProjectLayout, SkuView, VarianceReport,
} from '../../api/types';
import { BomEditor, type BomRow } from '../../components/BomEditor';
import { Wall3D } from '../../components/Wall3DLazy';
import { ZoneCanvas } from '../../components/ZoneCanvas';
import { Badge, Card, Field, Loading, Notice, ProblemAlert, fmtDate, fmtNum, useLoad } from '../../components/ui';

const STEPS: ActualBomState[] = ['PREPARED', 'VALIDATED', 'APPROVED', 'PROTECTED'];
const CATEGORIES = ['CUTOUT', 'OBSTRUCTION', 'DIMENSION_DEVIATION', 'SURFACE_CONDITION', 'OTHER'];

/** Screen 6 — Consultant Canvas: site dimensions, finishes, adaptations and the Actual BOM lifecycle. */
export function ConsultantCanvas() {
  const { projectId } = useParams();
  const project = useLoad(() => api.get<ProjectDetail>(`/api/project/projects/${projectId}`), [projectId]);
  const skus = useLoad(() => api.get<SkuView[]>('/api/product/skus'), []);
  const [layoutIdx, setLayoutIdx] = useState(0);
  const [error, setError] = useState<unknown>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [variance, setVariance] = useState<VarianceReport | null>(null);
  const [adaptation, setAdaptation] = useState({ sourceLayoutId: '', category: 'OBSTRUCTION', description: '' });

  const p = project.data;
  const products = useMemo(() => (skus.data ?? []).map((s) => s.specification).filter((s) => s.status === 'ACTIVE'), [skus.data]);
  const colours = useMemo(() => new Map((skus.data ?? []).map((s) => [s.specification.skuId, s.specification.colourHex])), [skus.data]);

  const act = async (fn: () => Promise<ProjectDetail | void>, message?: string) => {
    setError(null);
    setNotice(null);
    try {
      const r = await fn();
      if (r) project.setData(r); else project.reload();
      if (message) setNotice(message);
    } catch (e) {
      setError(e);
    }
  };

  if (!p) return <><ProblemAlert error={project.error} /><Loading /></>;
  const base = `/api/project/projects/${p.configurationDesignId}`;
  const editable = p.actualBomState === 'PREPARED';
  const layout = p.layouts[Math.min(layoutIdx, p.layouts.length - 1)];
  const bomRows: BomRow[] = p.actualBom.map((l) => ({ ...l, layoutId: l.sourceLayoutId, zoneId: l.sourceZoneId }));
  const toCommands = (rows: BomRow[]) => rows.map(({ layoutId, zoneId, ...r }) => ({ ...r, sourceLayoutId: layoutId, sourceZoneId: zoneId }));
  const scopes = p.layouts.map((l) => ({ layoutId: l.sourceLayoutId, label: `Layout ${l.label}`,
    zones: l.zones.map((z) => ({ zoneId: z.sourceZoneId, label: z.label })) }));
  const step = STEPS.indexOf(p.actualBomState);

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h1>{p.name} <code className="muted">{p.configurationDesignId}</code></h1>
          <div className="row muted">
            <span>{p.siteName}{p.siteAddress ? `, ${p.siteAddress}` : ''}</span>
            <span>· Source <code>{p.sourcePublicationReference}</code> ({p.sourceDesignName})</span>
            {!p.sourceStillPublished && <Badge value="UNPUBLISHED" />}
          </div>
        </div>
        <div className="toolbar">
          <Link className="btn" to={`/consultant/projects/${p.configurationDesignId}/pdf`}>Project PDF</Link>
        </div>
      </div>

      <ol className="stepper">
        {STEPS.map((s, i) => <li key={s} className={i < step ? 'done' : i === step ? 'current' : ''}>{s}</li>)}
      </ol>
      <div className="toolbar">
        {p.allowedActions.includes('VALIDATE') && <button className="btn btn-primary" onClick={() => act(() => api.post(`${base}/actual-bom/validate`), 'Actual BOM validated')}>Validate</button>}
        {p.allowedActions.includes('APPROVE') && <button className="btn btn-primary" onClick={() => act(() => api.post(`${base}/actual-bom/approve`), 'Actual BOM approved')}>Approve</button>}
        {p.allowedActions.includes('PROTECT') && <button className="btn btn-primary" onClick={() => {
          if (confirm('Protect the Actual BOM? A protected project is immutable and becomes eligible for TPS generation.'))
            act(() => api.post(`${base}/actual-bom/protect`), 'Actual BOM protected');
        }}>Protect</button>}
        {p.allowedActions.includes('REOPEN') && <button className="btn" onClick={() => act(() => api.post(`${base}/actual-bom/reopen`), 'Reopened for editing')}>Reopen</button>}
        {p.allowedActions.includes('GENERATE_TPS') && <Link className="btn btn-primary" to={`/consultant/projects/${p.configurationDesignId}/pdf`}>Generate TPS</Link>}
        <span className="muted">
          {p.approvedBy && `Approved by ${p.approvedBy} ${fmtDate(p.approvedAt)}. `}
          {p.protectionReference && <>Protection <code>{p.protectionReference}</code></>}
        </span>
      </div>
      <ProblemAlert error={error ?? skus.error} onClose={() => setError(null)} />
      {notice && <Notice kind="success">{notice}</Notice>}
      {!editable && <Notice kind="info">The project is {p.actualBomState}. {p.actualBomState === 'PROTECTED'
        ? 'Protected projects cannot be changed.' : 'Reopen it to make changes.'}</Notice>}

      {p.layouts.length > 1 && (
        <div className="tabs">{p.layouts.map((l, i) => (
          <button key={l.sourceLayoutId} className={`tab ${i === layoutIdx ? 'active' : ''}`} onClick={() => setLayoutIdx(i)}>Layout {l.label}</button>
        ))}</div>
      )}
      <ProjectLayoutPanel key={layout.sourceLayoutId} base={base} layout={layout} editable={editable} colours={colours} act={act} />

      <Card title="Site adaptations">
        <table className="table compact">
          <thead><tr><th>Layout</th><th>Category</th><th>Description</th><th>Recorded</th>{editable && <th />}</tr></thead>
          <tbody>
            {p.adaptations.map((a) => (
              <tr key={a.id}>
                <td>{p.layouts.find((l) => l.sourceLayoutId === a.sourceLayoutId)?.label ?? 'All'}</td>
                <td>{a.category}</td><td>{a.description}</td><td>{fmtDate(a.createdAt)}</td>
                {editable && <td><button className="btn btn-sm btn-ghost" onClick={() => act(() => api.del(`${base}/adaptations/${a.id}`))}>Remove</button></td>}
              </tr>
            ))}
            {p.adaptations.length === 0 && <tr><td colSpan={5} className="muted">No adaptations recorded.</td></tr>}
          </tbody>
        </table>
        {editable && (
          <div className="form-row">
            <Field label="Layout">
              <select value={adaptation.sourceLayoutId} onChange={(e) => setAdaptation({ ...adaptation, sourceLayoutId: e.target.value })}>
                <option value="">All layouts</option>
                {p.layouts.map((l) => <option key={l.sourceLayoutId} value={l.sourceLayoutId}>{l.label}</option>)}
              </select>
            </Field>
            <Field label="Category">
              <select value={adaptation.category} onChange={(e) => setAdaptation({ ...adaptation, category: e.target.value })}>
                {CATEGORIES.map((c) => <option key={c}>{c}</option>)}
              </select>
            </Field>
            <Field label="Description"><input value={adaptation.description} onChange={(e) => setAdaptation({ ...adaptation, description: e.target.value })} /></Field>
            <button className="btn btn-primary" disabled={!adaptation.description.trim()} onClick={() => act(async () => {
              const r = await api.post<ProjectDetail>(`${base}/adaptations`, { ...adaptation,
                sourceLayoutId: adaptation.sourceLayoutId ? Number(adaptation.sourceLayoutId) : null });
              setAdaptation({ ...adaptation, description: '' });
              return r;
            })}>Add</button>
          </div>
        )}
      </Card>

      <Card title="Actual BOM">
        <BomEditor rows={bomRows} scopes={scopes} products={products} readOnly={!editable}
          onValidate={(rows) => api.post<BomCalculationResult>(`${base}/actual-bom/preview`, { lines: toCommands(rows) })}
          onSave={async (rows) => project.setData(await api.put<ProjectDetail>(`${base}/actual-bom`, { lines: toCommands(rows) }))}
          extraActions={<>
            {editable && <button className="btn" disabled={!p.sourceStillPublished} onClick={() => {
              if (confirm('Replace the Actual BOM with the source Reference BOM?')) act(() => api.post(`${base}/actual-bom/copy-reference`));
            }}>Copy Reference BOM</button>}
            <button className="btn" disabled={!p.sourceStillPublished} onClick={async () => {
              setError(null);
              try { setVariance(await api.get<VarianceReport>(`${base}/actual-bom/variance`)); } catch (e) { setError(e); }
            }}>Variance vs Reference</button>
          </>} />
        {variance && (
          <table className="table compact">
            <thead><tr><th>SKU</th><th>Unit</th><th>Reference</th><th>Actual</th><th>Δ</th><th>Δ %</th><th>Status</th></tr></thead>
            <tbody>{variance.lines.map((l) => (
              <tr key={l.skuId + l.unit}>
                <td>{l.skuId}</td><td>{l.unit}</td><td>{fmtNum(l.referenceQuantity, 3)}</td><td>{fmtNum(l.actualQuantity, 3)}</td>
                <td>{fmtNum(l.delta, 3)}</td><td>{l.deltaPercent == null ? '—' : `${fmtNum(l.deltaPercent, 1)}%`}</td>
                <td><Badge value={l.status} /></td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </Card>
    </div>
  );
}

interface PanelProps {
  base: string;
  layout: ProjectLayout;
  editable: boolean;
  colours: Map<string, string | null>;
  act: (fn: () => Promise<ProjectDetail | void>, message?: string) => Promise<void>;
}

function ProjectLayoutPanel({ base, layout, editable, colours, act }: PanelProps) {
  const [dims, setDims] = useState({ actualWidthMm: layout.actualWidthMm ?? layout.designWidthMm,
    actualHeightMm: layout.actualHeightMm ?? layout.designHeightMm });
  const [view, setView] = useState<'2d' | '3d'>('2d');
  const placements = layout.zones.flatMap((z) => z.placements);
  const [selectedId, setSelectedId] = useState<number | null>(placements[0]?.placementId ?? null);
  const selected = placements.find((pl) => pl.placementId === selectedId) ?? null;
  const [variants, setVariants] = useState<ProductSpecification[]>([]);
  const [edit, setEdit] = useState({ skuId: '', xMm: 0, yMm: 0, notes: '' });

  useEffect(() => {
    if (!selected) return;
    setEdit({ skuId: selected.skuId, xMm: Number(selected.xMm), yMm: Number(selected.yMm), notes: selected.notes ?? '' });
    api.get<ProductSpecification[]>(`/api/product/skus/${selected.designSkuId}/variants`).then(setVariants).catch(() => setVariants([]));
  }, [selected?.placementId, selected?.skuId]); // eslint-disable-line react-hooks/exhaustive-deps

  const fill = (zoneId: number) => {
    const pr = layout.zones.find((z) => z.sourceZoneId === zoneId)?.placements.find((x) => x.classification === 'PRIMARY');
    return pr ? colours.get(pr.skuId) ?? null : null;
  };
  const markers = placements.map((pl) => ({ id: pl.placementId, zoneId: pl.sourceZoneId, label: pl.skuId,
    x: Number(pl.xMm), y: Number(pl.yMm), colour: colours.get(pl.skuId) }));

  return (
    <div className="grid-2 wide-right">
      <div>
        <Card title={`Layout ${layout.label} — site dimensions`}>
          <p className="muted">Design: {Number(layout.designWidthMm)} × {Number(layout.designHeightMm)} mm</p>
          <div className="form-row">
            <Field label="Actual width (mm)"><input type="number" disabled={!editable} value={dims.actualWidthMm}
              onChange={(e) => setDims({ ...dims, actualWidthMm: Number(e.target.value) })} /></Field>
            <Field label="Actual height (mm)"><input type="number" disabled={!editable} value={dims.actualHeightMm}
              onChange={(e) => setDims({ ...dims, actualHeightMm: Number(e.target.value) })} /></Field>
            {editable && <button className="btn" onClick={() => act(() => api.put(`${base}/layouts/${layout.sourceLayoutId}/dimensions`, dims), 'Dimensions saved')}>Save</button>}
          </div>
        </Card>
        <Card title="Placement finishes">
          <table className="table compact">
            <thead><tr><th>Zone</th><th>Design SKU</th><th>Actual SKU</th><th>Class</th></tr></thead>
            <tbody>{layout.zones.flatMap((z) => z.placements.map((pl) => (
              <tr key={pl.placementId} className={`clickable ${pl.placementId === selectedId ? 'row-selected' : ''}`} onClick={() => setSelectedId(pl.placementId)}>
                <td>{z.label}</td><td>{pl.designSkuId}</td>
                <td><span className="swatch" style={{ background: colours.get(pl.skuId) ?? 'transparent' }} /> {pl.skuId}{pl.skuId !== pl.designSkuId && ' ✱'}</td>
                <td>{pl.classification}</td>
              </tr>
            )))}</tbody>
          </table>
          {selected && editable && (
            <div className="form-row">
              <Field label="Variant (same profile)">
                <select value={edit.skuId} onChange={(e) => setEdit({ ...edit, skuId: e.target.value })}>
                  {[selected.designSkuId, ...variants.map((v) => v.skuId)].filter((v, i, a) => a.indexOf(v) === i)
                    .map((v) => <option key={v} value={v}>{v}{variants.find((x) => x.skuId === v)?.colourName ? ` — ${variants.find((x) => x.skuId === v)!.colourName}` : ''}</option>)}
                </select>
              </Field>
              <Field label="X"><input type="number" className="w-sm" value={edit.xMm} onChange={(e) => setEdit({ ...edit, xMm: Number(e.target.value) })} /></Field>
              <Field label="Y"><input type="number" className="w-sm" value={edit.yMm} onChange={(e) => setEdit({ ...edit, yMm: Number(e.target.value) })} /></Field>
              <Field label="Notes"><input value={edit.notes} onChange={(e) => setEdit({ ...edit, notes: e.target.value })} /></Field>
              <button className="btn btn-primary" onClick={() => act(() => api.put(`${base}/placements/${selected.placementId}`, { ...edit, notes: edit.notes || null }), 'Placement updated')}>Apply</button>
            </div>
          )}
        </Card>
      </div>
      <Card title="Wall" actions={
        <div className="tabs">
          <button className={`tab ${view === '2d' ? 'active' : ''}`} onClick={() => setView('2d')}>2D</button>
          <button className={`tab ${view === '3d' ? 'active' : ''}`} onClick={() => setView('3d')}>3D</button>
        </div>
      }>
        {view === '2d' ? (
          <ZoneCanvas widthMm={Number(layout.designWidthMm)} heightMm={Number(layout.designHeightMm)}
            zones={layout.zones.map((z) => ({ id: z.sourceZoneId, label: z.label, polygon: z.polygon, fill: fill(z.sourceZoneId) }))}
            markers={markers} selectedMarkerId={selectedId} onMarkerClick={setSelectedId} />
        ) : (
          <Wall3D model={{ widthMm: Number(layout.designWidthMm), heightMm: Number(layout.designHeightMm),
            actualWidthMm: layout.actualWidthMm == null ? null : Number(layout.actualWidthMm),
            actualHeightMm: layout.actualHeightMm == null ? null : Number(layout.actualHeightMm),
            zones: layout.zones.map((z) => ({ id: String(z.sourceZoneId), label: z.label, polygon: z.polygon, colour: fill(z.sourceZoneId) })),
            markers: markers.map((m) => ({ id: String(m.id), label: m.label, xMm: m.x, yMm: m.y, colour: m.colour })) }} />
        )}
        <p className="muted">Zone geometry is the validated design snapshot; the 3D view scales it to the actual site dimensions.</p>
      </Card>
    </div>
  );
}
