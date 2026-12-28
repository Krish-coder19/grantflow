/*
 * ======================================================================
 * FILE: AllocationsPage.jsx
 * Finance "Allocations" page: table of all fund allocations with status and amounts;
 * clicking a row opens AllocationDetailPage.
 * ======================================================================
 */
import { useNavigate } from 'react-router-dom';
import { useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Loading, money, PageHeader, StatusBadge } from '../../components/ui.jsx';

/** All fund allocations (Finance view). */
// Allocations list component.
export default function AllocationsPage() {
  const { data, error, loading } = useFetch('/allocations');
  const navigate = useNavigate();
  return (
    <div>
      <PageHeader title="Allocations" subtitle="Sanctioned grants, tranches and utilization" />
      <ErrorBox error={error} />
      {loading ? <Loading /> : !data?.length ? <Empty>No allocations yet.</Empty> : (
        <div className="card table-wrap">
          <table className="table">
            <thead><tr><th>Allocation</th><th>Application</th><th>Applicant</th><th>Allocated on</th><th className="num">Allocated</th><th className="num">Released</th><th className="num">Utilized</th><th>Status</th></tr></thead>
            <tbody>
              {data.map((f) => (
                <tr key={f.allocationId} className="clickable" onClick={() => navigate(`/finance/allocations/${f.allocationId}`)}>
                  <td className="mono">{f.allocationId}</td><td>{f.applicationId}<div className="muted small">{f.applicationTitle}</div></td>
                  <td>{f.applicantName}</td><td>{date(f.allocatedOn)}</td>
                  <td className="num">{money(f.allocatedAmount)}</td><td className="num">{money(f.releasedAmount)}</td>
                  <td className="num">{money(f.utilizedAmount)}</td><td><StatusBadge status={f.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
