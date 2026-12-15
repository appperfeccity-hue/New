import { useMemo, type ReactNode } from 'react';
import { colourForKey } from '@wallcraft/babylon-core/pure';

export interface CanvasZone {
  id: number;
  label: string;
  polygon: [number, number][];
  fill?: string | null;
}

export interface CanvasMarker {
  id: number;
  zoneId: number;
  label: string;
  x: number;
  y: number;
  colour?: string | null;
}

interface Props {
  widthMm: number;
  heightMm: number;
  zones: CanvasZone[];
  markers?: CanvasMarker[];
  selectedZoneId?: number | null;
  selectedMarkerId?: number | null;
  onZoneClick?: (zoneId: number, pointMm: [number, number]) => void;
  onMarkerClick?: (markerId: number) => void;
  overlay?: ReactNode;
  height?: number;
}

/**
 * 2D elevation of a Layout in millimetres (y up). Renders the validated Zones and Placement markers exactly as
 * returned by the backend — no geometry is computed here.
 */
export function ZoneCanvas({ widthMm, heightMm, zones, markers = [], selectedZoneId, selectedMarkerId, onZoneClick,
  onMarkerClick, overlay, height = 360 }: Props) {
  const pad = Math.max(widthMm, heightMm) * 0.04;
  const viewBox = `${-pad} ${-pad} ${widthMm + 2 * pad} ${heightMm + 2 * pad}`;
  const font = Math.max(widthMm, heightMm) / 40;
  const flip = (y: number) => heightMm - y;
  const toMm = (e: React.MouseEvent<SVGElement>): [number, number] => {
    const svg = (e.currentTarget as SVGElement).ownerSVGElement ?? (e.currentTarget as SVGSVGElement);
    const pt = svg.createSVGPoint();
    pt.x = e.clientX;
    pt.y = e.clientY;
    const p = pt.matrixTransform(svg.getScreenCTM()!.inverse());
    return [Math.round(p.x), Math.round(flip(p.y))];
  };
  const centroids = useMemo(() => new Map(zones.map((z) => {
    const n = z.polygon.length;
    const cx = z.polygon.reduce((s, p) => s + p[0], 0) / n;
    const cy = z.polygon.reduce((s, p) => s + p[1], 0) / n;
    return [z.id, [cx, cy] as [number, number]];
  })), [zones]);

  return (
    <svg className="zone-canvas" viewBox={viewBox} style={{ height }} preserveAspectRatio="xMidYMid meet">
      <rect x={0} y={0} width={widthMm} height={heightMm} className="layout-rect" />
      {zones.map((z) => (
        <g key={z.id}>
          <polygon
            points={z.polygon.map(([x, y]) => `${x},${flip(y)}`).join(' ')}
            fill={z.fill ?? colourForKey(z.label)}
            className={`zone ${selectedZoneId === z.id ? 'zone-selected' : ''} ${onZoneClick ? 'clickable' : ''}`}
            onClick={onZoneClick ? (e) => onZoneClick(z.id, toMm(e)) : undefined}
          />
          <text x={centroids.get(z.id)![0]} y={flip(centroids.get(z.id)![1])} fontSize={font} className="zone-label">
            {z.label}
          </text>
        </g>
      ))}
      {markers.map((m) => (
        <g key={m.id} className={`marker ${selectedMarkerId === m.id ? 'marker-selected' : ''}`}
          onClick={onMarkerClick ? (e) => { e.stopPropagation(); onMarkerClick(m.id); } : undefined}>
          <circle cx={m.x} cy={flip(m.y)} r={font * 0.45} fill={m.colour ?? '#333'} />
          <text x={m.x + font * 0.6} y={flip(m.y) + font * 0.3} fontSize={font * 0.7}>{m.label}</text>
        </g>
      ))}
      <text x={widthMm / 2} y={heightMm + pad * 0.8} fontSize={font * 0.8} className="dim">{widthMm} mm</text>
      <text x={-pad * 0.3} y={heightMm / 2} fontSize={font * 0.8} className="dim"
        transform={`rotate(-90 ${-pad * 0.3} ${heightMm / 2})`}>{heightMm} mm</text>
      {overlay}
    </svg>
  );
}
