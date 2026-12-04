import { useEffect, useState, type ReactNode } from 'react';
import { ApiError } from '../api/client';

export function ProblemAlert({ error, onClose }: { error: unknown; onClose?: () => void }) {
  if (!error) return null;
  const e = error instanceof ApiError ? error : null;
  const message = error instanceof Error ? error.message : String(error);
  return (
    <div className="alert alert-error" role="alert">
      <div className="alert-head">
        <strong>{e?.code ?? 'Error'}</strong>
        <span>{message}</span>
        {onClose && <button className="link" onClick={onClose} aria-label="Dismiss">×</button>}
      </div>
      {e && e.violations.length > 0 && (
        <ul>{e.violations.map((v, i) => <li key={i}>{v}</li>)}</ul>
      )}
    </div>
  );
}

export function Notice({ kind = 'info', children }: { kind?: 'info' | 'success' | 'warn'; children: ReactNode }) {
  return <div className={`alert alert-${kind}`}>{children}</div>;
}

export function Badge({ value }: { value: string }) {
  return <span className={`badge badge-${value.toLowerCase()}`}>{value.replace('_', ' ')}</span>;
}

export function Card({ title, actions, children }: { title?: ReactNode; actions?: ReactNode; children: ReactNode }) {
  return (
    <section className="card">
      {(title || actions) && (
        <header className="card-head">
          {title && <h2>{title}</h2>}
          {actions && <div className="card-actions">{actions}</div>}
        </header>
      )}
      <div className="card-body">{children}</div>
    </section>
  );
}

export function Field({ label, children, hint }: { label: string; children: ReactNode; hint?: string }) {
  return (
    <label className="field">
      <span className="field-label">{label}</span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  );
}

export function Loading() {
  return <div className="loading">Loading…</div>;
}

/** Loads data with a reload handle; keeps the last error. */
export function useLoad<T>(loader: () => Promise<T>, deps: unknown[]): {
  data: T | null; error: unknown; reload: () => void; setData: (t: T) => void;
} {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [tick, setTick] = useState(0);
  useEffect(() => {
    let live = true;
    loader().then((d) => { if (live) { setData(d); setError(null); } }).catch((e) => live && setError(e));
    return () => { live = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick]);
  return { data, error, reload: () => setTick((t) => t + 1), setData };
}

export function fmtDate(iso: string | null | undefined): string {
  return iso ? new Date(iso).toLocaleString() : '—';
}

export function fmtNum(n: number | null | undefined, digits = 0): string {
  return n === null || n === undefined ? '—' : Number(n).toLocaleString(undefined, { maximumFractionDigits: digits });
}

export function fmtArea(mm2: number): string {
  return `${(Number(mm2) / 1_000_000).toFixed(3)} m²`;
}
