import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../../../shared/api/client';
import type { DesignReference, ProjectDetail, PublishedDesignDetail } from '../../../shared/types/api';
import { LIGHTING_TYPES, ROOMS, WALL_PURPOSES, WALL_TYPES } from '../../../shared/designFacts';
import { ZoneCanvas } from '../../../shared/components/ZoneCanvas';
import { Card, Field, Notice, ProblemAlert, fmtArea, fmtDate, useLoad } from '../../../shared/components/ui';

/** Screen 5 — Design Library (Consultant): published designs only; instantiate a project from one. */
export function PublishedLibrary() {
  const navigate = useNavigate();
  const list = useLoad(() => api.get<DesignReference[]>('/api/design/library/published'), []);
  const [selected, setSelected] = useState<string | null>(null);
  const detail = useLoad(() => (selected ? api.get<PublishedDesignDetail>(`/api/design/library/published/${selected}`)
    : Promise.resolve(null)), [selected]);
  const [form, setForm] = useState({ name: '', siteName: '', siteAddress: '', wallPurpose: '', wallType: '', copyReferenceBom: true });
  const [error, setError] = useState<unknown>(null);
  const [filter, setFilter] = useState({ wallPurpose: '', wallType: '', lightingType: '' });

  const create = async () => {
    setError(null);
    try {
      const p = await api.post<ProjectDetail>('/api/project/projects', { designId: selected, ...form });
      navigate(`/consultant/projects/${p.configurationDesignId}`);
    } catch (e) {
      setError(e);
    }
  };

  const d = detail.data;
  const rows = (list.data ?? []).filter((r) => (!filter.wallPurpose || r.wallPurpose === filter.wallPurpose)
    && (!filter.wallType || r.wallType === filter.wallType) && (!filter.lightingType || r.lightingType === filter.lightingType));
  const pick = (key: keyof typeof filter, all: string, options: Record<string, string>) => (
    <select value={filter[key]} aria-label={all} onChange={(e) => setFilter({ ...filter, [key]: e.target.value })}>
      <option value="">{all}</option>
      {Object.entries(options).map(([v, text]) => <option key={v} value={v}>{text}</option>)}
    </select>
  );
  return (
    <div className="page">
      <div className="page-head"><h1>Design Library</h1><span className="muted">Published designs</span></div>
      <ProblemAlert error={error ?? list.error ?? detail.error} onClose={() => setError(null)} />
      <div className="grid-2">
        <Card title={`${rows.length} published design(s)`} actions={<>
          {pick('wallPurpose', 'All walls', WALL_PURPOSES)}
          {pick('wallType', 'All shapes', WALL_TYPES)}
          {pick('lightingType', 'All lighting', LIGHTING_TYPES)}
        </>}>
          <table className="table">
            <thead><tr><th>Design</th><th>Name</th><th>Wall</th><th>Shape</th><th>Room</th><th>Lighting</th><th>Publication</th><th>Published</th></tr></thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.designId} className={`clickable ${selected === r.designId ? 'row-selected' : ''}`}
                  onClick={() => { setSelected(r.designId); setForm((f) => ({ ...f, name: f.name || r.name,
                    wallPurpose: filter.wallPurpose || f.wallPurpose, wallType: filter.wallType || f.wallType })); }}>
                  <td><code>{r.designId}</code></td><td>{r.name}</td>
                  <td>{r.wallPurpose ? WALL_PURPOSES[r.wallPurpose] : 'Not stated'}</td><td>{WALL_TYPES[r.wallType] ?? r.wallType}</td>
                  <td>{r.room ? ROOMS[r.room] : '—'}</td><td>{r.lightingType ? LIGHTING_TYPES[r.lightingType] : '—'}</td>
                  <td><code>{r.publicationReference}</code></td><td>{fmtDate(r.publishedAt)}</td>
                </tr>
              ))}
              {list.data && rows.length === 0 && <tr><td colSpan={8} className="muted">{list.data.length === 0
                ? 'Nothing has been published yet.' : 'No published design matches these filters.'}</td></tr>}
            </tbody>
          </table>
        </Card>
        {d ? (
          <Card title={<>{d.design.reference.name} <code className="muted">{d.design.reference.publicationReference}</code></>}>
            {d.design.description && <p>{d.design.description}</p>}
            {d.design.layouts.map((l) => (
              <div key={l.layoutId}>
                <h3>Layout {l.label} <span className="muted">{Number(l.widthMm)} × {Number(l.heightMm)} mm · {l.zones.length} zone(s)
                  {l.wall && ` · drawn for a wall of ${Number(l.wall.widthMm)} × ${Number(l.wall.heightMm)} mm`}</span></h3>
                <ZoneCanvas widthMm={Number(l.widthMm)} heightMm={Number(l.heightMm)} height={220}
                  zones={l.zones.map((z) => ({ id: z.zoneId, label: z.label, polygon: z.polygon }))}
                  markers={l.zones.flatMap((z) => z.placements.map((p) => ({ id: p.placementId, zoneId: z.zoneId, label: p.skuId, x: Number(p.xMm), y: Number(p.yMm) })))} />
                <p className="muted">{l.zones.map((z) => `${z.label}: ${fmtArea(z.areaMm2)}`).join(' · ')}</p>
                {l.wallItems.length > 0 && <p>On the wall: {l.wallItems.map((i) => `${i.skuId} (${i.required ? 'required' : 'optional'})`).join(', ')}</p>}
              </div>
            ))}
            <h3>Reference BOM</h3>
            <table className="table compact">
              <thead><tr><th>#</th><th>SKU</th><th>Class</th><th>Qty</th><th>Unit</th></tr></thead>
              <tbody>{d.referenceBom.map((l) => (
                <tr key={l.lineNo}><td>{l.lineNo}</td><td>{l.skuId}</td><td>{l.classification ?? 'installation'}</td><td>{Number(l.quantity)}</td><td>{l.unit}</td></tr>
              ))}</tbody>
            </table>
            <h3>Start a project</h3>
            <div className="form-grid">
              <Field label="Customer's wall" hint="The wall at the site. It must match the design.">
                <select value={form.wallPurpose} onChange={(e) => setForm({ ...form, wallPurpose: e.target.value })}>
                  <option value="">Choose…</option>
                  {Object.entries(WALL_PURPOSES).map(([v, text]) => <option key={v} value={v}>{text}</option>)}
                </select>
              </Field>
              <Field label="Shape of the customer's wall">
                <select value={form.wallType} onChange={(e) => setForm({ ...form, wallType: e.target.value })}>
                  <option value="">Choose…</option>
                  {Object.entries(WALL_TYPES).map(([v, text]) => <option key={v} value={v}>{text}</option>)}
                </select>
              </Field>
              <Field label="Project name"><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
              <Field label="Site name"><input value={form.siteName} onChange={(e) => setForm({ ...form, siteName: e.target.value })} /></Field>
              <Field label="Site address"><input value={form.siteAddress} onChange={(e) => setForm({ ...form, siteAddress: e.target.value })} /></Field>
            </div>
            <label className="check"><input type="checkbox" checked={form.copyReferenceBom}
              onChange={(e) => setForm({ ...form, copyReferenceBom: e.target.checked })} /> Start the Actual BOM from the Reference BOM</label>
            {!d.design.reference.selectable && <Notice kind="warn">This design was published before it had to state its wall,
              lighting and size limits. The Designer must copy and complete it before a new project can use it.</Notice>}
            <div className="toolbar"><button className="btn btn-primary" disabled={!form.name.trim() || !form.wallPurpose || !form.wallType
              || !d.design.reference.selectable} onClick={create}>Create project</button></div>
          </Card>
        ) : <Card><p className="muted">Select a published design to preview it and start a project.</p></Card>}
      </div>
    </div>
  );
}
