import { useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../../../shared/api/client';
import type { MasterType, MasterView, ProductSpecification, SkuStatus, SkuView } from '../../../shared/types/api';
import { Badge, Card, ProblemAlert, fmtNum, useLoad } from '../../../shared/components/ui';

/** Screen 1 — SKU Master (Product Truth, Admin). */
export function SkuMaster() {
  const navigate = useNavigate();
  const skus = useLoad(() => api.get<SkuView[]>('/api/product/skus'), []);
  const [q, setQ] = useState('');
  const [status, setStatus] = useState<'ALL' | SkuStatus>('ALL');
  const [error, setError] = useState<unknown>(null);

  const rows = useMemo(() => (skus.data ?? []).filter((s) => {
    const p = s.specification;
    const text = `${p.skuId} ${p.name} ${p.material ?? ''} ${p.colourName ?? ''}`.toLowerCase();
    return (status === 'ALL' || p.status === status) && text.includes(q.toLowerCase());
  }), [skus.data, q, status]);

  const act = async (fn: () => Promise<unknown>) => {
    setError(null);
    try {
      await fn();
      skus.reload();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <div className="page">
      <div className="page-head">
        <h1>SKU Master</h1>
        <Link className="btn btn-primary" to="/admin/skus/new">New SKU</Link>
      </div>
      <ProblemAlert error={error ?? skus.error} onClose={() => setError(null)} />
      <Card title={`${rows.length} SKU(s)`} actions={
        <>
          <input placeholder="Search SKU, name, material…" value={q} onChange={(e) => setQ(e.target.value)} />
          <select value={status} onChange={(e) => setStatus(e.target.value as typeof status)}>
            {['ALL', 'ACTIVE', 'INACTIVE', 'RETIRED'].map((s) => <option key={s}>{s}</option>)}
          </select>
        </>
      }>
        <table className="table">
          <thead>
            <tr><th /><th>SKU ID</th><th>Name</th><th>Size (W×H×T mm)</th><th>Unit</th><th>Classes</th><th>To complete</th><th>Status</th><th /></tr>
          </thead>
          <tbody>
            {rows.map(({ specification: p }) => (
              <tr key={p.skuId} className="clickable" onClick={() => navigate(`/admin/skus/${p.skuId}`)}>
                <td><span className="swatch" style={{ background: p.colourHex ?? 'transparent' }} /></td>
                <td><code>{p.skuId}</code></td>
                <td>{p.name}</td>
                <td>{fmtNum(p.widthMm)} × {fmtNum(p.heightMm)} × {fmtNum(p.thicknessMm, 1)}</td>
                <td>{p.unitOfMeasure}</td>
                <td>{p.installationProduct ? <em>Installation</em> : p.permittedClassifications.join(', ')}</td>
                <td>{missingFacts(p).join(', ') || '—'}</td>
                <td><Badge value={p.status} /></td>
                <td onClick={(e) => e.stopPropagation()} className="nowrap">
                  {p.status === 'ACTIVE' && <button className="btn btn-sm" onClick={() => act(() =>
                    api.put(`/api/product/skus/${p.skuId}/status`, { status: 'INACTIVE' }))}>Deactivate</button>}
                  {p.status === 'INACTIVE' && <button className="btn btn-sm" onClick={() => act(() =>
                    api.put(`/api/product/skus/${p.skuId}/status`, { status: 'ACTIVE' }))}>Activate</button>}
                  {p.status !== 'RETIRED' && <button className="btn btn-sm btn-danger" onClick={() => {
                    if (confirm(`Retire ${p.skuId}? The SKU ID is never reused.`)) act(() => api.del(`/api/product/skus/${p.skuId}`));
                  }}>Retire</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </Card>
      <MasterData />
    </div>
  );
}

/** Facts a design needs before it can be published with this product. */
function missingFacts(p: ProductSpecification): string[] {
  const out: string[] = [];
  if (p.permittedClassifications.includes('PRIMARY') && !p.primaryRole) out.push('Product Role');
  if (p.permittedClassifications.includes('ADD_ON') && !p.clearance) out.push('Clearance');
  if (p.permittedClassifications.includes('OPTION') && !p.optionLighting) out.push('Lighting');
  return out;
}

function MasterData() {
  const [type, setType] = useState<MasterType>('families');
  const list = useLoad(() => api.get<MasterView[]>(`/api/product/masters/${type}`), [type]);
  const [draft, setDraft] = useState({ code: '', name: '', description: '' });
  const [error, setError] = useState<unknown>(null);

  const save = async () => {
    setError(null);
    try {
      await api.post(`/api/product/masters/${type}`, { ...draft, code: draft.code.toUpperCase(), active: true });
      setDraft({ code: '', name: '', description: '' });
      list.reload();
    } catch (e) {
      setError(e);
    }
  };
  const toggle = async (m: MasterView) => {
    try {
      await api.put(`/api/product/masters/${type}/${m.code}`, { ...m, active: !m.active });
      list.reload();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <Card title="Identity masters" actions={
      <div className="tabs">
        {(['families', 'categories', 'profiles', 'variants'] as MasterType[]).map((t) => (
          <button key={t} className={`tab ${t === type ? 'active' : ''}`} onClick={() => setType(t)}>{t}</button>
        ))}
      </div>
    }>
      <ProblemAlert error={error ?? list.error} onClose={() => setError(null)} />
      <table className="table compact">
        <thead><tr><th>Code</th><th>Name</th><th>Description</th><th>Active</th></tr></thead>
        <tbody>
          {(list.data ?? []).map((m) => (
            <tr key={m.code}>
              <td><code>{m.code}</code></td><td>{m.name}</td><td>{m.description}</td>
              <td><input type="checkbox" checked={m.active} onChange={() => toggle(m)} /></td>
            </tr>
          ))}
          <tr>
            <td><input placeholder="CODE" className="w-sm" value={draft.code} onChange={(e) => setDraft({ ...draft, code: e.target.value })} /></td>
            <td><input placeholder="Name" value={draft.name} onChange={(e) => setDraft({ ...draft, name: e.target.value })} /></td>
            <td><input placeholder="Description" value={draft.description} onChange={(e) => setDraft({ ...draft, description: e.target.value })} /></td>
            <td><button className="btn btn-sm btn-primary" disabled={!draft.code || !draft.name} onClick={save}>Add</button></td>
          </tr>
        </tbody>
      </table>
    </Card>
  );
}
