import type { ProductSpecification, WallItem, WallView as Wall } from '../types/api';

interface Props {
  wall: Wall;
  layoutWidthMm: number;
  layoutHeightMm: number;
  items: WallItem[];
  products: ProductSpecification[];
}

/** Elevation of the wall in millimetres: the layout on it, and the furniture and decor lights at their real size. */
export function WallView({ wall, layoutWidthMm, layoutHeightMm, items, products }: Props) {
  const w = Number(wall.widthMm);
  const h = Number(wall.heightMm);
  const pad = Math.max(w, h) * 0.02;
  const size = new Map(products.map((p) => [p.skuId, p]));
  return (
    <svg className="zone-canvas" viewBox={`${-pad} ${-pad} ${w + 2 * pad} ${h + 2 * pad}`} style={{ height: 240 }}
      role="img" aria-label="Wall with furniture and decor lights">
      <rect x={0} y={0} width={w} height={h} className="layout-rect" />
      <rect x={Number(wall.layoutXMm)} y={h - Number(wall.layoutYMm) - Number(layoutHeightMm)} width={Number(layoutWidthMm)}
        height={Number(layoutHeightMm)} fill="none" stroke="currentColor" strokeDasharray={`${pad} ${pad / 2}`} strokeWidth={pad / 8} />
      {items.map((i) => {
        const p = size.get(i.skuId);
        if (!p?.widthMm || !p.heightMm) return null;
        const ph = Number(p.heightMm);
        return (
          <rect key={i.wallItemId} x={Number(i.xMm)} y={h - Number(i.yMm) - ph} width={Number(p.widthMm)} height={ph}
            fill={p.colourHex ?? '#8a8d91'} fillOpacity={i.required ? 1 : 0.55} stroke="currentColor" strokeWidth={pad / 8}>
            <title>{`${i.skuId} (${i.required ? 'required' : 'optional'})`}</title>
          </rect>
        );
      })}
    </svg>
  );
}
