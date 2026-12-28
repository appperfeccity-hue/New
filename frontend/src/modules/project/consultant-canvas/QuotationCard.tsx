import { useState } from 'react';
import { api, fetchBlob } from '../../../shared/api/client';
import type { ProjectDetail } from '../../../shared/types/api';
import { Card, Field } from '../../../shared/components/ui';

interface Props {
  base: string;
  project: ProjectDetail;
  act: (fn: () => Promise<ProjectDetail | void>, message?: string) => Promise<void>;
}

/** The product list for the quotation, and protection once the customer has accepted it and paid. */
export function QuotationCard({ base, project: p, act }: Props) {
  const [c, setC] = useState({ approvalReference: '', quotationAccepted: false, paymentVerified: false });
  if (!p.approvalReference) return null;

  const download = async () => {
    const url = URL.createObjectURL(new Blob([await fetchBlob(`${base}/quotation-list`)], { type: 'application/pdf' }));
    const a = document.createElement('a');
    a.href = url;
    a.download = `${p.approvalReference}-quotation-list.pdf`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  };

  return (
    <Card title="Quotation">
      <p>Approval reference <code>{p.approvalReference}</code></p>
      <button className="btn" onClick={() => act(download)}>Download product list (PDF)</button>
      <p className="muted">Products, final quantities and units, without prices. State the approval reference in the quotation.</p>
      {p.allowedActions.includes('PROTECT') && (
        <>
          <h3>Protect the Actual BOM</h3>
          <Field label="Approval reference on the accepted quotation">
            <input value={c.approvalReference} onChange={(e) => setC({ ...c, approvalReference: e.target.value })} />
          </Field>
          <label className="check"><input type="checkbox" checked={c.quotationAccepted}
            onChange={(e) => setC({ ...c, quotationAccepted: e.target.checked })} /> The customer accepted this quotation</label>
          <label className="check"><input type="checkbox" checked={c.paymentVerified}
            onChange={(e) => setC({ ...c, paymentVerified: e.target.checked })} /> The payment was verified</label>
          <button className="btn btn-primary" disabled={!c.approvalReference.trim() || !c.quotationAccepted || !c.paymentVerified}
            onClick={() => {
              if (confirm('Protect the Actual BOM? A protected project can never be changed.'))
                act(() => api.post(`${base}/actual-bom/protect`, c), 'Actual BOM protected');
            }}>Protect</button>
          <p className="muted">Your name is recorded with this statement. No payment details are stored.</p>
        </>
      )}
    </Card>
  );
}
