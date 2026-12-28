/*
 * ======================================================================
 * FILE: AllocationDetailPage.jsx
 * One allocation for the finance officer (UC-012, UC-013): shows the tranche schedule
 * with a "Release" button per scheduled tranche, and a form to record utilization
 * (spending). Reuses AllocationView from FundsTab.jsx for the read-only part.
 * ======================================================================
 */
import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { ErrorBox, Field, Loading, PageHeader, SuccessBox } from '../../components/ui.jsx';
import { AllocationView } from '../application/FundsTab.jsx';

/** UC-012 Record Disbursement and UC-013 Record Fund Utilization (FR-027, FR-028, BR-008, BR-009). */
// Allocation detail component; id comes from the URL /finance/allocations/:id.
export default function AllocationDetailPage() {
  const { id } = useParams();
  const location = useLocation();
  const { data: f, error, setData } = useFetch(`/allocations/${id}`);
  const act = useAction();
  const [flash, setFlash] = useState(location.state?.flash || '');
  const [u, setU] = useState({ amount: '', description: '', date: new Date().toISOString().slice(0, 10) });

  if (error) return <ErrorBox error={error} />;
  if (!f) return <Loading />;
  // Tranches can be released / spending recorded only while the allocation is APPROVED or ACTIVE.
  const open = f.status === 'APPROVED' || f.status === 'ACTIVE';

  // Asks for confirmation, then POST /api/disbursements/{id}/release; shows the new state.
  const release = async (d) => {
    if (!window.confirm(`Release tranche #${d.trancheNo}?`)) return;
    const r = await act.run(() => api.post(`/disbursements/${d.disbursementId}/release`), `Tranche #${d.trancheNo} released. The applicant was notified.`);
    if (r) setData(r.data);
  };

  // Records a utilization entry (POST /api/allocations/{id}/utilizations) and clears the form.
  const utilize = async (e) => {
    e.preventDefault();
    const r = await act.run(() => api.post(`/allocations/${id}/utilizations`, { ...u, amount: Number(u.amount) }), 'Utilization recorded.');
    if (r) {
      setData(r.data);
      setU({ ...u, amount: '', description: '' });
    }
  };

  return (
    <div>
      <PageHeader title={`Allocation ${f.allocationId}`}
                  subtitle={<>{f.applicationTitle} · <Link to={`/applications/${f.applicationId}`}>{f.applicationId}</Link> · {f.applicantName}</>} />
      <SuccessBox message={flash || act.ok} onClose={() => { setFlash(''); act.setOk(''); }} />
      <ErrorBox error={act.error} onClose={() => act.setError(null)} />
      <AllocationView f={f} actions={{
        tranche: (d) => open && d.status === 'SCHEDULED' && <button className="btn btn-sm btn-primary" onClick={() => release(d)}>Release</button>,
        footer: open && (
          <form className="card" onSubmit={utilize}>
            <h2>Record utilization</h2>
            <div className="grid-4 align-end">
              <Field label="Amount (₹)" required><input type="number" min="1" value={u.amount} onChange={(e) => setU({ ...u, amount: e.target.value })} required /></Field>
              <Field label="Description" required><input value={u.description} onChange={(e) => setU({ ...u, description: e.target.value })} required /></Field>
              <Field label="Date" required><input type="date" value={u.date} max={new Date().toISOString().slice(0, 10)} onChange={(e) => setU({ ...u, date: e.target.value })} required /></Field>
              <div><button className="btn btn-primary" disabled={act.busy}>Record</button></div>
            </div>
          </form>
        ),
      }} />
    </div>
  );
}
