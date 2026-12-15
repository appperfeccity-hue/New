import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../../../shared/api/client';
import type { DesignReference, ProjectDetail, PublishedDesignDetail } from '../../../shared/types/api';
import { ZoneCanvas } from '../../../shared/components/ZoneCanvas';
import { Card, Field, ProblemAlert, fmtArea, fmtDate, useLoad } from '../../../shared/components/ui';

/** Screen 5 — Design Library (Consultant): published designs only; instantiate a project from one. */
export function PublishedLibrary() {
  const navigate = useNavigate();
  const list = useLoad(() => api.get<DesignReference[]>('/api/design/library/published'), []);
  const [selected, setSelected] = useState<string | null>(null);
  const detail = useLoad(() => (selected ? api.get<PublishedDesignDetail>(`/api/design/library/published/${selected}`)
    : Promise.resolve(null)), [selected]);
  const [form, setForm] = useState({ name: '', siteName: '', siteAddress: '', copyReferenceBom: true });
  const [error, setError] = useState<unknown>(null);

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
  return (
    <div className="page">
      <div className="page-head"><h1>Design Library</h1><span className="muted">Published designs</span></div>
      <ProblemAlert error={error ?? list.error ?? detail.error} onClose={() => setError(null)} />
      <div className="grid-2">
        <Card title={`${list.data?.length ?? 0} published design(s)`}>
          <table className="table">
            <thead><tr><th>Design</th><th>Name</th><th>Wall</th><th>Publication</th><th>Published</th></tr></thead>
            <tbody>
              {(list.data ?? []).map((r) => (
                <tr key={r.designId} className={`clickable ${selected === r.designId ? 'row-selected' : ''}`}
                  onClick={() => { setSelected(r.designId); setForm((f) => ({ ...f, name: f.name || r.name })); }}>
                  <td><code>{r.designId}</code></td><td>{r.name}</td><td>{r.wallType}</td>
                  <td><code>{r.publicationReference}</code></td><td>{fmtDate(r.publishedAt)}</td>
                </tr>
              ))}
              {list.data?.length === 0 && <tr><td colSpan={5} className="muted">Nothing has been published yet.</td></tr>}
            </tbody>
          </table>
        </Card>
        {d ? (
          <Card title={<>{d.design.reference.name} <code className="muted">{d.design.reference.publicationReference}</code></>}>
            {d.design.description && <p>{d.design.description}</p>}
            {d.design.layouts.map((l) => (
              <div key={l.layoutId}>
                <h3>Layout {l.label} <span className="muted">{Number(l.widthMm)} × {Number(l.heightMm)} mm · {l.zones.length} zone(s)</span></h3>
                <ZoneCanvas widthMm={Number(l.widthMm)} heightMm={Number(l.heightMm)} height={220}
                  zones={l.zones.map((z) => ({ id: z.zoneId, label: z.label, polygon: z.polygon }))}
                  markers={l.zones.flatMap((z) => z.placements.map((p) => ({ id: p.placementId, zoneId: z.zoneId, label: p.skuId, x: Number(p.xMm), y: Number(p.yMm) })))} />
                <p className="muted">{l.zones.map((z) => `${z.label}: ${fmtArea(z.areaMm2)}`).join(' · ')}</p>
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
              <Field label="Project name"><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
              <Field label="Site name"><input value={form.siteName} onChange={(e) => setForm({ ...form, siteName: e.target.value })} /></Field>
              <Field label="Site address"><input value={form.siteAddress} onChange={(e) => setForm({ ...form, siteAddress: e.target.value })} /></Field>
            </div>
            <label className="check"><input type="checkbox" checked={form.copyReferenceBom}
              onChange={(e) => setForm({ ...form, copyReferenceBom: e.target.checked })} /> Start the Actual BOM from the Reference BOM</label>
            <div className="toolbar"><button className="btn btn-primary" disabled={!form.name.trim()} onClick={create}>Create project</button></div>
          </Card>
        ) : <Card><p className="muted">Select a published design to preview it and start a project.</p></Card>}
      </div>
    </div>
  );
}
