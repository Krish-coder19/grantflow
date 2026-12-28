/*
 * ======================================================================
 * FILE: FundsTab.jsx
 * "Funds" tab on an application (FR-030): shows the allocation, tranche schedule and
 * utilization of the grant. AllocationView is exported and reused by AllocationDetailPage.
 * ======================================================================
 */
import { useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Loading, money, Stat, StatusBadge } from '../../components/ui.jsx';

/** FR-030 - disbursement and utilization status of a grant. */
// Loads GET /api/applications/{id}/funds; HTTP 204 means "not allocated yet".
export default function FundsTab({ applicationId }) {
  const { data: f, error, loading } = useFetch(`/applications/${applicationId}/funds`);
  if (error) return <ErrorBox error={error} />;
  if (loading) return <Loading />;
  if (!f) return <Empty>Funds have not been allocated yet.</Empty>;
  return <AllocationView f={f} />;
}

// Read-only display of an allocation; actions lets the finance page add buttons.
export function AllocationView({ f, actions }) {
  return (
    <div>
      <div className="grid-4">
        <Stat label="Allocated" value={money(f.allocatedAmount)} hint={`Approved ${money(f.approvedAmount)}`} />
        <Stat label="Released" value={money(f.releasedAmount)} />
        <Stat label="Utilized" value={money(f.utilizedAmount)} />
        <Stat label="Remaining" value={money(f.remainingAmount)} />
      </div>
      <div className="card" style={{ marginTop: 16 }}>
        <h2>Allocation <span className="mono muted small">{f.allocationId}</span> <StatusBadge status={f.status} /></h2>
        <dl className="dl">
          <div><dt>Sanction order</dt><dd>{f.sanctionOrderNo || '—'}</dd></div>
          <div><dt>Fund pool</dt><dd>{f.poolName}</dd></div>
          <div><dt>Allocated on</dt><dd>{date(f.allocatedOn)} by {f.processedBy}</dd></div>
          {f.remarks && <div><dt>Remarks</dt><dd>{f.remarks}</dd></div>}
        </dl>
      </div>
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>Tranche</th><th>Scheduled</th><th className="num">Amount</th><th>Status</th><th>Released</th><th>Transaction</th>{actions && <th />}</tr></thead>
          <tbody>
            {f.disbursements.length === 0 && <tr><td colSpan={7} className="muted">No tranches scheduled yet.</td></tr>}
            {f.disbursements.map((d) => (
              <tr key={d.disbursementId}>
                <td>#{d.trancheNo}</td><td>{date(d.scheduledDate)}</td><td className="num">{money(d.amount)}</td>
                <td><StatusBadge status={d.status} /></td><td>{date(d.releasedOn)}</td>
                <td className="mono">{d.transactionRef || '—'}</td>
                {actions && <td className="row-actions">{actions.tranche?.(d)}</td>}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>Date</th><th>Utilization</th><th className="num">Amount</th><th>Recorded by</th></tr></thead>
          <tbody>
            {f.utilizations.length === 0 && <tr><td colSpan={4} className="muted">No utilization recorded yet.</td></tr>}
            {f.utilizations.map((u) => (
              <tr key={u.recordId}><td>{date(u.date)}</td><td>{u.description}</td><td className="num">{money(u.amountUtilized)}</td><td>{u.recordedBy}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
      {actions?.footer}
    </div>
  );
}
