/*
 * ======================================================================
 * FILE: AuditPage.jsx
 * Audit Log page (admin and management): table of the latest 500 audit entries from
 * GET /api/audit - who did what and when (approvals, allocations, user changes...).
 * ======================================================================
 */
import { useFetch } from '../../api/hooks.js';
import { dateTime, Empty, ErrorBox, Loading, PageHeader } from '../../components/ui.jsx';

/** NFR-007 / NFR-020 - administrative and financial actions are auditable. */
// Audit log page component.
export default function AuditPage() {
  const { data, error, loading } = useFetch('/audit');
  return (
    <div>
      <PageHeader title="Audit Log" subtitle="Approvals, rejections, allocations, disbursements and account changes" />
      <ErrorBox error={error} />
      {loading ? <Loading /> : !data?.length ? <Empty>No audited actions yet.</Empty> : (
        <div className="card table-wrap">
          <table className="table">
            <thead><tr><th>When</th><th>Action</th><th>Entity</th><th>By</th><th>Details</th></tr></thead>
            <tbody>
              {data.map((l) => (
                <tr key={l.logId}>
                  <td>{dateTime(l.timestamp)}</td><td className="mono">{l.action}</td>
                  <td>{l.entityType} <span className="mono">{l.entityId}</span></td><td className="mono">{l.performedBy}</td>
                  <td className="small">{l.details || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
