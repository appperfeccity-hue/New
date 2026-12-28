import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { api, fetchBlob } from '../../../shared/api/client';
import type { BomClassification, MasterView, OptionLighting, ParameterDefinition, ProductClearance, ProductRole, SkuRequest, SkuView } from '../../../shared/types/api';
import { Badge, Card, Field, Loading, Notice, ProblemAlert, useLoad } from '../../../shared/components/ui';

const EMPTY: SkuRequest = {
  familyCode: '', categoryCode: '', profileCode: '', variantCode: '', name: '', description: null,
  widthMm: null, heightMm: null, thicknessMm: null, coverageSqm: null, unitOfMeasure: 'PCS', finishCode: null,
  colourName: null, colourHex: null, material: null, installationProduct: false, permittedClassifications: ['PRIMARY'],
  technicalSpecifications: {}, primaryRole: null, colourOfSkuId: null, clearance: null, optionLighting: null,
};

const NO_SIDES = { leftMm: null, rightMm: null, aboveMm: null, belowMm: null, frontMm: null };
const SIDES: [keyof Omit<ProductClearance, 'required'>, string][] = [
  ['leftMm', 'Left (mm)'], ['rightMm', 'Right (mm)'], ['aboveMm', 'Above (mm)'], ['belowMm', 'Below (mm)'], ['frontMm', 'Front (mm)'],
];

const CLASSES: BomClassification[] = ['PRIMARY', 'OPTION', 'ADD_ON'];

/** Screen 2 — New / Edit SKU. Identity attributes generate the SKU ID and are locked after creation (BR-87b). */
export function SkuEditor() {
  const { skuId } = useParams();
  const editing = Boolean(skuId);
  const navigate = useNavigate();
  const [form, setForm] = useState<SkuRequest>(EMPTY);
  const [status, setStatus] = useState<string | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [saved, setSaved] = useState<string | null>(null);
  const [image, setImage] = useState<string | null>(null);
  const [loaded, setLoaded] = useState(!editing);
  const [roleLocked, setRoleLocked] = useState(false);
  const all = useLoad(() => api.get<SkuView[]>('/api/product/skus'), []);

  const masters = useLoad(async () => {
    const [families, categories, profiles, variants] = await Promise.all(
      ['families', 'categories', 'profiles', 'variants'].map((t) => api.get<MasterView[]>(`/api/product/masters/${t}`)));
    return { families, categories, profiles, variants };
  }, []);
  const params = useLoad(() => api.get<ParameterDefinition[]>('/api/product/parameters'), []);

  useEffect(() => {
    if (!skuId) return;
    api.get<SkuView>(`/api/product/skus/${skuId}`).then((v) => {
      const { skuId: _id, status: st, ...rest } = v.specification;
      setForm(rest);
      setStatus(st);
      setRoleLocked(v.roleLocked);
      setLoaded(true);
      if (v.hasImage) fetchBlob(`/api/product/skus/${skuId}/image`).then((b) => setImage(URL.createObjectURL(b))).catch(() => {});
    }).catch(setError);
  }, [skuId]);

  const set = <K extends keyof SkuRequest>(k: K, v: SkuRequest[K]) => setForm((f) => ({ ...f, [k]: v }));
  // Only main SKUs can be linked to; a colour points at the product's main SKU.
  const mainSkus = (all.data ?? []).map((s) => s.specification)
    .filter((p) => p.skuId !== skuId && !p.colourOfSkuId && (p.status !== 'RETIRED' || p.skuId === form.colourOfSkuId));
  const num = (v: string) => (v === '' ? null : Number(v));
  const previewId = [form.familyCode, form.categoryCode, form.profileCode, form.variantCode].every(Boolean)
    ? `${form.familyCode}-${form.categoryCode}-${form.profileCode}-${form.variantCode}` : '—';
  const specParams = (params.data ?? []).filter((p) => p.persistenceOwner === 'product' && p.parameterType !== 'derived'
    && p.scope === 'SKU_TECHNICAL_SPECIFICATION');

  const save = async () => {
    setError(null);
    setSaved(null);
    try {
      const v = editing
        ? await api.put<SkuView>(`/api/product/skus/${skuId}`, form)
        : await api.post<SkuView>('/api/product/skus', form);
      setSaved(`Saved ${v.specification.skuId}`);
      if (!editing) navigate(`/admin/skus/${v.specification.skuId}`, { replace: true });
    } catch (e) {
      setError(e);
    }
  };

  const upload = async (file: File) => {
    const fd = new FormData();
    fd.append('file', file);
    try {
      await api.post(`/api/product/skus/${skuId}/image`, fd);
      setImage(URL.createObjectURL(file));
    } catch (e) {
      setError(e);
    }
  };

  if (!loaded || !masters.data) return <><ProblemAlert error={error ?? masters.error} /><Loading /></>;
  const m = masters.data;
  const identity = (label: string, key: 'familyCode' | 'categoryCode' | 'profileCode' | 'variantCode', list: MasterView[]) => (
    <Field label={label}>
      <select value={form[key]} disabled={editing} onChange={(e) => set(key, e.target.value)}>
        <option value="">Select…</option>
        {list.filter((x) => x.active || x.code === form[key]).map((x) => <option key={x.code} value={x.code}>{x.code} — {x.name}</option>)}
      </select>
    </Field>
  );

  return (
    <div className="page">
      <div className="page-head">
        <h1>{editing ? <>Edit SKU <code>{skuId}</code></> : 'New SKU'}</h1>
        {status && <Badge value={status} />}
      </div>
      <ProblemAlert error={error} onClose={() => setError(null)} />
      {saved && <Notice kind="success">{saved}</Notice>}
      <div className="grid-2">
        <Card title="Identity">
          {editing && <Notice kind="info">Identity-generating attributes are locked. The SKU ID is never reused.</Notice>}
          <div className="form-grid">
            {identity('Product family', 'familyCode', m.families)}
            {identity('Category', 'categoryCode', m.categories)}
            {identity('Profile', 'profileCode', m.profiles)}
            {identity('Variant', 'variantCode', m.variants)}
          </div>
          <p>SKU ID: <code className="sku-preview">{editing ? skuId : previewId}</code></p>
        </Card>
        <Card title="Image">
          {image ? <img className="sku-image" src={image} alt="" /> : <p className="muted">No image.</p>}
          {editing ? <input type="file" accept="image/*" onChange={(e) => e.target.files?.[0] && upload(e.target.files[0])} />
            : <p className="muted">Save the SKU before uploading an image.</p>}
        </Card>
      </div>
      <Card title="Attributes">
        <div className="form-grid">
          <Field label="Name"><input value={form.name} onChange={(e) => set('name', e.target.value)} /></Field>
          <Field label="Material"><input value={form.material ?? ''} onChange={(e) => set('material', e.target.value || null)} /></Field>
          <Field label="Width (mm)"><input type="number" value={form.widthMm ?? ''} onChange={(e) => set('widthMm', num(e.target.value))} /></Field>
          <Field label="Height (mm)"><input type="number" value={form.heightMm ?? ''} onChange={(e) => set('heightMm', num(e.target.value))} /></Field>
          <Field label="Thickness (mm)"><input type="number" value={form.thicknessMm ?? ''} onChange={(e) => set('thicknessMm', num(e.target.value))} /></Field>
          <Field label="Coverage (m²/unit)"><input type="number" value={form.coverageSqm ?? ''} onChange={(e) => set('coverageSqm', num(e.target.value))} /></Field>
          <Field label="Unit of measure"><input value={form.unitOfMeasure ?? ''} onChange={(e) => set('unitOfMeasure', e.target.value || null)} /></Field>
          <Field label="Finish code"><input value={form.finishCode ?? ''} onChange={(e) => set('finishCode', e.target.value || null)} /></Field>
          <Field label="Colour name"><input value={form.colourName ?? ''} onChange={(e) => set('colourName', e.target.value || null)} /></Field>
          <Field label="Colour">
            <div className="row">
              <input type="color" value={form.colourHex ?? '#cccccc'} onChange={(e) => set('colourHex', e.target.value)} />
              <input value={form.colourHex ?? ''} className="w-sm" onChange={(e) => set('colourHex', e.target.value || null)} />
            </div>
          </Field>
        </div>
        <Field label="Description">
          <textarea rows={2} value={form.description ?? ''} onChange={(e) => set('description', e.target.value || null)} />
        </Field>
      </Card>
      <Card title="BOM classification">
        <label className="check">
          <input type="checkbox" checked={form.installationProduct}
            onChange={(e) => set('installationProduct', e.target.checked)} /> Installation product (no BOM class)
        </label>
        <div className="row">
          {CLASSES.map((c) => (
            <label key={c} className="check">
              <input type="checkbox" checked={form.permittedClassifications.includes(c)} disabled={c === 'PRIMARY' && roleLocked}
                onChange={(e) => setForm((f) => ({
                  ...f,
                  permittedClassifications: e.target.checked
                    ? [...f.permittedClassifications, c] : f.permittedClassifications.filter((x) => x !== c),
                  primaryRole: c === 'PRIMARY' && !e.target.checked ? null : f.primaryRole,
                  optionLighting: c === 'OPTION' && !e.target.checked ? null : f.optionLighting,
                }))} /> {c}
            </label>
          ))}
        </div>
        {form.permittedClassifications.includes('PRIMARY') && (
          <Field label="Product Role (as PRIMARY)" hint={roleLocked ? 'Locked: a published design uses this product.'
            : 'Needed before a design can use this product. It cannot change after a design is published with it.'}>
            <select value={form.primaryRole ?? ''} disabled={roleLocked}
              onChange={(e) => set('primaryRole', (e.target.value || null) as ProductRole | null)}>
              <option value="">Not assigned</option>
              <option value="PANEL">Wall panel</option>
              <option value="SUPPORTING_PRODUCT">Supporting product (trim, connector)</option>
            </select>
          </Field>
        )}
        {form.permittedClassifications.includes('OPTION') && (
          <Field label="Lighting (as OPTION)" hint="Needed before a design with this product can be published.">
            <select value={form.optionLighting ?? ''}
              onChange={(e) => set('optionLighting', (e.target.value || null) as OptionLighting | null)}>
              <option value="">Not recorded</option>
              <option value="NOT_A_LIGHT">Not a light</option>
              <option value="PROFILE">Part of a Profile Light</option>
              <option value="COVE">Part of a Cove Light</option>
            </select>
          </Field>
        )}
      </Card>
      <Card title="Colours of the same product">
        <Field label="This is a colour of" hint="Link only the same product in another colour. Size, material and other facts must match.">
          <select value={form.colourOfSkuId ?? ''} onChange={(e) => set('colourOfSkuId', e.target.value || null)}>
            <option value="">Not linked</option>
            {mainSkus.map((p) => <option key={p.skuId} value={p.skuId}>{p.skuId} — {p.name}</option>)}
          </select>
        </Field>
      </Card>
      <Card title="Clearance">
        <Field label="Free space needed" hint="Add-ons cannot be published until this is recorded.">
          <select value={form.clearance === null ? '' : form.clearance.required ? 'YES' : 'NO'}
            onChange={(e) => set('clearance', e.target.value === '' ? null : { ...NO_SIDES, required: e.target.value === 'YES' })}>
            <option value="">Not recorded</option>
            <option value="NO">Not needed</option>
            <option value="YES">Needed</option>
          </select>
        </Field>
        {form.clearance?.required && (
          <div className="form-grid">
            {SIDES.map(([k, label]) => (
              <Field key={k} label={label}>
                <input type="number" min={0} value={form.clearance?.[k] ?? ''}
                  onChange={(e) => set('clearance', { ...form.clearance!, [k]: num(e.target.value) })} />
              </Field>
            ))}
          </div>
        )}
      </Card>
      <Card title="Technical specifications (Canonical Parameter Dictionary)">
        <div className="form-grid">
          {specParams.map((p) => (
            <Field key={p.code} label={`${p.label}${p.unit ? ` (${p.unit})` : ''}${p.required || !p.nullable ? ' *' : ''}`} hint={p.code}>
              <input value={form.technicalSpecifications[p.code] ?? ''}
                type={p.dataType === 'decimal' || p.dataType === 'integer' ? 'number' : 'text'}
                onChange={(e) => {
                  const next = { ...form.technicalSpecifications };
                  if (e.target.value === '') delete next[p.code]; else next[p.code] = e.target.value;
                  set('technicalSpecifications', next);
                }} />
            </Field>
          ))}
          {specParams.length === 0 && <p className="muted">No SKU parameters are defined in the dictionary.</p>}
        </div>
      </Card>
      <div className="toolbar">
        <button className="btn btn-primary" onClick={save}>{editing ? 'Save changes' : 'Create SKU'}</button>
        <button className="btn" onClick={() => navigate('/admin/skus')}>Back to SKU Master</button>
      </div>
    </div>
  );
}
