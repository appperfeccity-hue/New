import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api, fetchBlob } from '../../../shared/api/client';
import type { ProjectDetail, TpsDocumentReference } from '../../../shared/types/api';
import { Badge, Card, Notice, ProblemAlert, fmtDate, useLoad } from '../../../shared/components/ui';

/** Screen 7 — Project PDF: generate and view the Technical Production Specification (protected projects only). */
export function ProjectPdf() {
  const { projectId } = useParams();
  const project = useLoad(() => api.get<ProjectDetail>(`/api/project/projects/${projectId}`), [projectId]);
  const [docId, setDocId] = useState<string | null>(null);
  const [pdfUrl, setPdfUrl] = useState<string | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const p = project.data;
  const base = `/api/project/projects/${projectId}`;

  useEffect(() => {
    if (!docId && p?.tpsDocuments[0]) setDocId(p.tpsDocuments[0].documentId);
  }, [p, docId]);

  useEffect(() => {
    if (!docId) return;
    let url: string | null = null;
    fetchBlob(`${base}/tps/${docId}/content`).then((b) => {
      url = URL.createObjectURL(new Blob([b], { type: 'application/pdf' }));
      setPdfUrl(url);
    }).catch(setError);
    return () => { if (url) URL.revokeObjectURL(url); };
  }, [base, docId]);

  const generate = async () => {
    setBusy(true);
    setError(null);
    try {
      const ref = await api.post<TpsDocumentReference>(`${base}/tps`);
      project.reload();
      setDocId(ref.documentId);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };

  if (!p) return <ProblemAlert error={project.error} />;
  const eligible = p.actualBomState === 'PROTECTED';
  const current = p.tpsDocuments.find((d) => d.documentId === docId);

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <h1>Project PDF <code className="muted">{p.configurationDesignId}</code></h1>
          <div className="row muted"><span>{p.name}</span><Badge value={p.actualBomState} /></div>
        </div>
        <div className="toolbar">
          <Link className="btn" to={`/consultant/projects/${p.configurationDesignId}`}>Back to canvas</Link>
          <button className="btn btn-primary" disabled={!eligible || busy} onClick={generate}>{busy ? 'Generating…' : 'Generate TPS'}</button>
        </div>
      </div>
      <ProblemAlert error={error} onClose={() => setError(null)} />
      {!eligible && <Notice kind="warn">Only a protected Actual BOM is eligible for TPS generation. Current state: {p.actualBomState}.</Notice>}
      <Notice kind="info">The TPS is a technical production specification — <strong>not a commercial quotation</strong>. It contains no prices.</Notice>
      <div className="grid-2 wide-right">
        <Card title="Generated documents">
          <table className="table compact">
            <thead><tr><th>Document</th><th>Generated</th><th>Size</th></tr></thead>
            <tbody>
              {p.tpsDocuments.map((d) => (
                <tr key={d.documentId} className={`clickable ${d.documentId === docId ? 'row-selected' : ''}`} onClick={() => setDocId(d.documentId)}>
                  <td><code>{d.documentId}</code></td><td>{fmtDate(d.generatedAt)}</td><td>{(d.sizeBytes / 1024).toFixed(1)} KB</td>
                </tr>
              ))}
              {p.tpsDocuments.length === 0 && <tr><td colSpan={3} className="muted">No TPS generated yet.</td></tr>}
            </tbody>
          </table>
          {current && (
            <dl className="kv">
              <dt>Protection</dt><dd><code>{current.protectionReference}</code></dd>
              <dt>SHA-256</dt><dd><code className="hash">{current.sha256}</code></dd>
              <dt>Requested by</dt><dd>{current.requestedBy}</dd>
            </dl>
          )}
          {pdfUrl && <a className="btn" href={pdfUrl} download={`${docId}.pdf`}>Download PDF</a>}
        </Card>
        <Card title="Preview">
          {pdfUrl ? <iframe title="TPS" className="pdf-frame" src={pdfUrl} /> : <p className="muted">Select or generate a document.</p>}
        </Card>
      </div>
    </div>
  );
}
