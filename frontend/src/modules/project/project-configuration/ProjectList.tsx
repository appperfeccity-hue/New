import { Link } from 'react-router-dom';
import { api } from '../../../shared/api/client';
import type { ProjectSummary } from '../../../shared/types/api';
import { Badge, Card, ProblemAlert, fmtDate, useLoad } from '../../../shared/components/ui';

export function ProjectList() {
  const list = useLoad(() => api.get<ProjectSummary[]>('/api/project/projects'), []);
  return (
    <div className="page">
      <div className="page-head"><h1>Projects</h1><Link className="btn btn-primary" to="/consultant/library">New from design</Link></div>
      <ProblemAlert error={list.error} />
      <Card>
        <table className="table">
          <thead><tr><th>Project</th><th>Name</th><th>Site</th><th>Source design</th><th>Actual BOM</th><th>Updated</th><th /></tr></thead>
          <tbody>
            {(list.data ?? []).map((p) => (
              <tr key={p.configurationDesignId}>
                <td><Link to={`/consultant/projects/${p.configurationDesignId}`}><code>{p.configurationDesignId}</code></Link></td>
                <td>{p.name}</td><td>{p.siteName}</td>
                <td>{p.sourceDesignName} <code className="muted">{p.sourcePublicationReference}</code></td>
                <td><Badge value={p.actualBomState} /></td><td>{fmtDate(p.updatedAt)}</td>
                <td><Link to={`/consultant/projects/${p.configurationDesignId}/pdf`}>Project PDF</Link></td>
              </tr>
            ))}
            {list.data?.length === 0 && <tr><td colSpan={7} className="muted">No projects yet.</td></tr>}
          </tbody>
        </table>
      </Card>
    </div>
  );
}
