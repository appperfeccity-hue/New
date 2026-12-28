import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../../../shared/api/client';
import type { DesignDetail, DesignSummary } from '../../../shared/types/api';
import { Badge, Card, Field, ProblemAlert, fmtDate, useLoad } from '../../../shared/components/ui';

/** Screen 4 — Design Library (Designer): all Design Templates, draft and published. */
export function DesignLibrary() {
  const navigate = useNavigate();
  const list = useLoad(() => api.get<DesignSummary[]>('/api/design/designs'), []);
  const [form, setForm] = useState({ name: '', description: '', wallType: 'STRAIGHT' });
  const [error, setError] = useState<unknown>(null);
  const [filter, setFilter] = useState('ALL');

  const create = async () => {
    setError(null);
    try {
      const d = await api.post<DesignDetail>('/api/design/designs', form);
      navigate(`/designer/designs/${d.designId}`);
    } catch (e) {
      setError(e);
    }
  };
  const rows = (list.data ?? []).filter((d) => filter === 'ALL' || d.status === filter);

  return (
    <div className="page">
      <div className="page-head"><h1>Design Library</h1></div>
      <ProblemAlert error={error ?? list.error} onClose={() => setError(null)} />
      <Card title="New Design Template">
        <div className="form-row">
          <Field label="Name"><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></Field>
          <Field label="Wall type">
            <select value={form.wallType} onChange={(e) => setForm({ ...form, wallType: e.target.value })}>
              <option value="STRAIGHT">Straight wall (1 layout)</option>
              <option value="L_CORNER">L-corner (2 layouts)</option>
            </select>
          </Field>
          <Field label="Description"><input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
          <button className="btn btn-primary" disabled={!form.name.trim()} onClick={create}>Create</button>
        </div>
      </Card>
      <Card title={`${rows.length} design(s)`} actions={
        <select value={filter} onChange={(e) => setFilter(e.target.value)}>
          <option>ALL</option><option>DRAFT</option><option>PUBLISHED</option><option>UNPUBLISHED</option>
        </select>
      }>
        <table className="table">
          <thead><tr><th>Design</th><th>Name</th><th>Wall</th><th>Layouts</th><th>Zones</th><th>Status</th><th>Publication</th><th>Updated</th></tr></thead>
          <tbody>
            {rows.map((d) => (
              <tr key={d.designId}>
                <td><Link to={`/designer/designs/${d.designId}`}><code>{d.designId}</code></Link></td>
                <td>{d.name}</td><td>{d.wallType}</td><td>{d.layouts}</td><td>{d.zones}</td>
                <td><Badge value={d.status} /></td>
                <td>{d.publicationReference ?? '—'}</td>
                <td>{fmtDate(d.updatedAt)}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={8} className="muted">No designs yet.</td></tr>}
          </tbody>
        </table>
      </Card>
    </div>
  );
}
