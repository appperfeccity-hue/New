import type { DxfEntity } from '../../../shared/types/api';

interface Props {
  entities: DxfEntity[];
  selected: Set<string>;
  onToggle: (id: string) => void;
  height?: number;
}

/** Read-only DXF preview; supported entities can be selected as candidate dividing geometry. */
export function DxfPreview({ entities, selected, onToggle, height = 320 }: Props) {
  const withBounds = entities.filter((e) => e.bounds);
  if (withBounds.length === 0) return <p className="muted">The DXF contains no drawable entities.</p>;
  const minX = Math.min(...withBounds.map((e) => e.bounds![0]));
  const minY = Math.min(...withBounds.map((e) => e.bounds![1]));
  const maxX = Math.max(...withBounds.map((e) => e.bounds![2]));
  const maxY = Math.max(...withBounds.map((e) => e.bounds![3]));
  const span = Math.max(maxX - minX, maxY - minY) || 1;
  const pad = span * 0.05;
  const fy = (y: number) => maxY - y + minY;
  const stroke = span / 250;

  const path = (e: DxfEntity): string => {
    const g = e.geometry as Record<string, unknown> | null;
    if (!g) return '';
    if ('x1' in g) {
      const l = g as { x1: number; y1: number; x2: number; y2: number };
      return `M${l.x1},${fy(l.y1)} L${l.x2},${fy(l.y2)}`;
    }
    if ('radius' in g) {
      const a = g as { cx: number; cy: number; radius: number; startDeg: number; endDeg: number };
      const s = (a.startDeg * Math.PI) / 180;
      let sweep = a.endDeg - a.startDeg;
      while (sweep <= 0) sweep += 360;
      const en = s + (sweep * Math.PI) / 180;
      const p1 = [a.cx + a.radius * Math.cos(s), a.cy + a.radius * Math.sin(s)];
      const p2 = [a.cx + a.radius * Math.cos(en), a.cy + a.radius * Math.sin(en)];
      return `M${p1[0]},${fy(p1[1])} A${a.radius},${a.radius} 0 ${sweep > 180 ? 1 : 0} 0 ${p2[0]},${fy(p2[1])}`;
    }
    if ('vertices' in g) {
      const pl = g as { vertices: { x: number; y: number; bulge: number }[]; closed: boolean };
      const vs = pl.vertices;
      if (vs.length === 0) return '';
      let d = `M${vs[0].x},${fy(vs[0].y)}`;
      const n = pl.closed ? vs.length : vs.length - 1;
      for (let i = 0; i < n; i++) {
        const a = vs[i];
        const b = vs[(i + 1) % vs.length];
        if (Math.abs(a.bulge) < 1e-9) {
          d += ` L${b.x},${fy(b.y)}`;
        } else {
          const c = Math.hypot(b.x - a.x, b.y - a.y);
          const r = (c * (1 + a.bulge * a.bulge)) / (4 * Math.abs(a.bulge));
          d += ` A${r},${r} 0 ${Math.abs(a.bulge) > 1 ? 1 : 0} ${a.bulge > 0 ? 0 : 1} ${b.x},${fy(b.y)}`;
        }
      }
      return d;
    }
    return '';
  };

  return (
    <svg className="dxf-preview" style={{ height }} viewBox={`${minX - pad} ${minY - pad} ${maxX - minX + 2 * pad} ${maxY - minY + 2 * pad}`}>
      {withBounds.map((e) => (
        <g key={e.id} className={`dxf-entity ${e.supported ? 'clickable' : 'unsupported'} ${selected.has(e.id) ? 'selected' : ''}`}
          onClick={() => e.supported && onToggle(e.id)}>
          <title>{`${e.id} · ${e.type} · layer ${e.layer}${e.supported ? '' : ' (unsupported)'}`}</title>
          <path d={path(e)} fill="none" stroke="transparent" strokeWidth={stroke * 10} className="dxf-hit" />
          <path d={path(e)} fill="none" strokeWidth={selected.has(e.id) ? stroke * 3 : stroke * 1.5} />
        </g>
      ))}
    </svg>
  );
}
