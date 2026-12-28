import { useEffect, useState } from 'react';
import type { BomCalculationResult, BomClassification, ProductSpecification } from '../types/api';
import { ProblemAlert, fmtNum } from './ui';

export interface BomRow {
  lineNo: number;
  layoutId: number | null;
  zoneId: number | null;
  skuId: string;
  classification: BomClassification | null;
  quantity: number;
  unit: string;
  primaryAnchorLineNo: number | null;
  notes: string | null;
}

export interface ScopeOption {
  layoutId: number;
  label: string;
  zones: { zoneId: number; label: string }[];
}

interface Props {
  rows: BomRow[];
  scopes: ScopeOption[];
  products: ProductSpecification[];
  readOnly?: boolean;
  onValidate: (rows: BomRow[]) => Promise<BomCalculationResult>;
  onSave: (rows: BomRow[]) => Promise<unknown>;
  extraActions?: React.ReactNode;
}

const CLASSES: BomClassification[] = ['PRIMARY', 'OPTION', 'ADD_ON'];

/**
 * Editable BOM table shared by the Reference BOM (Designer) and the Actual BOM (Consultant). Quantities are explicit
 * inputs; all rule checks happen on the server (BOM Calculation capability).
 */
export function BomEditor({ rows: initial, scopes, products, readOnly, onValidate, onSave, extraActions }: Props) {
  const [rows, setRows] = useState<BomRow[]>(initial);
  const [result, setResult] = useState<BomCalculationResult | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const [dirty, setDirty] = useState(false);

  useEffect(() => { setRows(initial); setDirty(false); setResult(null); }, [initial]);

  const bySku = new Map(products.map((p) => [p.skuId, p]));
  const update = (i: number, patch: Partial<BomRow>) => {
    setRows((rs) => rs.map((r, k) => (k === i ? { ...r, ...patch } : r)));
    setDirty(true);
  };
  const add = () => {
    const next = rows.reduce((m, r) => Math.max(m, r.lineNo), 0) + 1;
    setRows([...rows, { lineNo: next, layoutId: scopes[0]?.layoutId ?? null, zoneId: null, skuId: '',
      classification: 'PRIMARY', quantity: 1, unit: 'PCS', primaryAnchorLineNo: null, notes: null }]);
    setDirty(true);
  };
  const run = async (fn: () => Promise<unknown>) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };
  const lineViolations = (lineNo: number) =>
    result?.violations.filter((v) => v.lineRef === String(lineNo)) ?? [];

  return (
    <div className="bom-editor">
      <table className="table compact">
        <thead>
          <tr>
            <th>#</th><th>Layout</th><th>Zone</th><th>SKU</th><th>Class</th><th>Qty</th><th>Unit</th>
            <th>Anchor</th><th>Notes</th>{!readOnly && <th />}
          </tr>
        </thead>
        <tbody>
          {rows.map((r, i) => {
            const scope = scopes.find((s) => s.layoutId === r.layoutId);
            const spec = bySku.get(r.skuId);
            const issues = lineViolations(r.lineNo);
            return (
              <tr key={i} className={issues.length ? 'row-error' : ''} title={issues.map((v) => v.message).join('\n')}>
                <td><input type="number" className="w-xs" value={r.lineNo} disabled={readOnly}
                  onChange={(e) => update(i, { lineNo: Number(e.target.value) })} /></td>
                <td>
                  <select value={r.layoutId ?? ''} disabled={readOnly}
                    onChange={(e) => update(i, { layoutId: e.target.value ? Number(e.target.value) : null, zoneId: null })}>
                    <option value="">(whole BOM)</option>
                    {scopes.map((s) => <option key={s.layoutId} value={s.layoutId}>{s.label}</option>)}
                  </select>
                </td>
                <td>
                  <select value={r.zoneId ?? ''} disabled={readOnly || !scope}
                    onChange={(e) => update(i, { zoneId: e.target.value ? Number(e.target.value) : null })}>
                    <option value="">(layout)</option>
                    {scope?.zones.map((z) => <option key={z.zoneId} value={z.zoneId}>{z.label}</option>)}
                  </select>
                </td>
                <td>
                  <select value={r.skuId} disabled={readOnly} className="w-lg"
                    onChange={(e) => {
                      const p = bySku.get(e.target.value);
                      update(i, {
                        skuId: e.target.value,
                        unit: p?.unitOfMeasure ?? r.unit,
                        classification: p?.installationProduct ? null : (p?.permittedClassifications[0] ?? r.classification),
                      });
                    }}>
                    <option value="">Select SKU…</option>
                    {r.skuId && !spec && <option value={r.skuId}>{r.skuId} (unavailable)</option>}
                    {products.map((p) => <option key={p.skuId} value={p.skuId}>{p.skuId} — {p.name}</option>)}
                  </select>
                </td>
                <td>
                  <select value={r.classification ?? ''} disabled={readOnly}
                    onChange={(e) => update(i, { classification: (e.target.value || null) as BomClassification | null })}>
                    <option value="">(installation)</option>
                    {CLASSES.map((c) => <option key={c} value={c}>{c}</option>)}
                  </select>
                </td>
                <td><input type="number" className="w-sm" min={0} step="any" value={r.quantity} disabled={readOnly}
                  onChange={(e) => update(i, { quantity: Number(e.target.value) })} /></td>
                <td><input className="w-xs" value={r.unit} disabled={readOnly}
                  onChange={(e) => update(i, { unit: e.target.value })} /></td>
                <td>
                  <select value={r.primaryAnchorLineNo ?? ''} disabled={readOnly}
                    onChange={(e) => update(i, { primaryAnchorLineNo: e.target.value ? Number(e.target.value) : null })}>
                    <option value="">—</option>
                    {rows.filter((o) => o.classification === 'PRIMARY' && o.lineNo !== r.lineNo
                      && bySku.get(o.skuId)?.primaryRole === 'PANEL')
                      .map((o) => <option key={o.lineNo} value={o.lineNo}>#{o.lineNo} {o.skuId}</option>)}
                  </select>
                </td>
                <td><input value={r.notes ?? ''} disabled={readOnly}
                  onChange={(e) => update(i, { notes: e.target.value || null })} /></td>
                {!readOnly && (
                  <td><button className="btn btn-ghost btn-sm" onClick={() => { setRows(rows.filter((_, k) => k !== i)); setDirty(true); }}>
                    Remove</button></td>
                )}
              </tr>
            );
          })}
          {rows.length === 0 && <tr><td colSpan={10} className="muted">No lines.</td></tr>}
        </tbody>
      </table>
      {!readOnly && (
        <div className="toolbar">
          <button className="btn" onClick={add}>Add line</button>
          <button className="btn" disabled={busy} onClick={() => run(async () => setResult(await onValidate(rows)))}>Check rules</button>
          <button className="btn btn-primary" disabled={busy || !dirty}
            onClick={() => run(async () => { await onSave(rows); setDirty(false); setResult(null); })}>Save BOM</button>
          {extraActions}
          {dirty && <span className="muted">Unsaved changes</span>}
        </div>
      )}
      {readOnly && extraActions && <div className="toolbar">{extraActions}</div>}
      <ProblemAlert error={error} onClose={() => setError(null)} />
      {result && (
        <div className={`alert ${result.violations.length ? 'alert-error' : 'alert-success'}`}>
          {result.violations.length === 0 ? <strong>All BOM rules pass.</strong> : (
            <>
              <strong>{result.violations.length} rule violation(s)</strong>
              <ul>{result.violations.map((v, i) => (
                <li key={i}><code>{v.rule}</code> {v.level}{v.scopeRef ? ` ${v.scopeRef}` : ''}{v.lineRef ? ` line ${v.lineRef}` : ''}: {v.message}</li>
              ))}</ul>
            </>
          )}
          {result.totals.length > 0 && (
            <table className="table compact totals">
              <thead><tr><th>SKU</th><th>Unit</th><th>Total</th><th>Lines</th></tr></thead>
              <tbody>{result.totals.map((t) => (
                <tr key={t.skuId + t.unit}><td>{t.skuId}</td><td>{t.unit}</td><td>{fmtNum(t.quantity, 3)}</td><td>{t.lineCount}</td></tr>
              ))}</tbody>
            </table>
          )}
        </div>
      )}
    </div>
  );
}
