/*
 * ======================================================================
 * FILE: AllocateFundsPage.jsx
 * Finance "Allocate Funds" page (UC-011, wireframe 3.6). Left: approved applications
 * waiting for money. Selecting one (?app=<id> in the URL) shows AllocationForm:
 *  step 1 "Validate": POST /api/allocations (checks amount vs approved amount, call limit
 *          and pool balance) -> PENDING allocation;
 *  step 2 "Approve": edit the tranche schedule (default: 2 halves, today and +180 days),
 *          whose total must equal the amount -> POST /api/allocations/{id}/approve.
 * ======================================================================
 */
import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Field, Loading, money, PageHeader, SuccessBox } from '../../components/ui.jsx';

/** A7 Figure 3.6 - Allocate Funds (UC-011, FR-026/027, BR-007/008/013). */
// Page component; selected = the application chosen in the list.
export default function AllocateFundsPage() {
  const [params, setParams] = useSearchParams();
  const { data: awaiting, error, loading, reload } = useFetch('/allocations/awaiting');
  const { data: pools, reload: reloadPools } = useFetch('/fund-pools');
  const selectedId = params.get('app');
  const selected = awaiting?.find((a) => a.applicationId === selectedId);

  return (
    <div>
      <PageHeader title="Allocate Funds" subtitle="Approved applications awaiting fund allocation" />
      <ErrorBox error={error} />
      {loading ? <Loading /> : !awaiting?.length ? <Empty>No approved applications are waiting for allocation.</Empty> : (
        <div className="card table-wrap">
          <table className="table">
            <thead><tr><th>Application</th><th>Title</th><th>Applicant</th><th>Approved on</th><th className="num">Approved amount</th><th /></tr></thead>
            <tbody>
              {awaiting.map((a) => (
                <tr key={a.applicationId} className={a.applicationId === selectedId ? 'selected' : ''}>
                  <td className="mono">{a.applicationId}</td><td>{a.title}</td><td>{a.applicantName}</td>
                  <td>{date(a.decidedOn)}</td><td className="num">{money(a.approvedAmount)}</td>
                  <td className="row-actions"><button className="btn btn-sm btn-primary" onClick={() => setParams({ app: a.applicationId })}>Allocate</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {selected && pools && (
        <AllocationForm key={selected.applicationId} item={selected} pools={pools}
                        onDone={() => { reload(); reloadPools(); setParams({}); }} />
      )}
    </div>
  );
}

// Allocation form for one approved application.
function AllocationForm({ item, pools, onDone }) {
  const navigate = useNavigate();
  const act = useAction();
  const [poolId, setPoolId] = useState(pools[0]?.poolId || '');
  const [amount, setAmount] = useState(item.approvedAmount);
  const [remarks, setRemarks] = useState('');
  const [allocation, setAllocation] = useState(null);
  const today = new Date().toISOString().slice(0, 10);
  const [tranches, setTranches] = useState([]);
  const pool = pools.find((p) => p.poolId === poolId);

  // Whenever the amount changes: reset the default 2-tranche plan and the validation.
  useEffect(() => {
    const half = Number(amount) / 2;
    const later = new Date(Date.now() + 180 * 864e5).toISOString().slice(0, 10);
    setTranches(Number(amount) > 0 ? [{ amount: half, scheduledDate: today }, { amount: Number(amount) - half, scheduledDate: later }] : []);
    setAllocation(null);
  }, [amount, poolId]);

  // Total of the tranche amounts (must equal the allocated amount).
  const sum = tranches.reduce((s, t) => s + (Number(t.amount) || 0), 0);

  // Step 1: create/update the PENDING allocation on the backend.
  const validate = async () => {
    const r = await act.run(() => api.post('/allocations', { applicationId: item.applicationId, poolId, amount: Number(amount), remarks }),
      'Allocation validated: amount is within the approved budget and the pool has sufficient balance.');
    if (r) setAllocation(r.data);
  };

  // Step 2: approve with the tranche schedule, then open the allocation detail page.
  const approve = async () => {
    const r = await act.run(() => api.post(`/allocations/${allocation.allocationId}/approve`,
      { tranches: tranches.map((t) => ({ amount: Number(t.amount), scheduledDate: t.scheduledDate })) }));
    if (r) {
      onDone();
      navigate(`/finance/allocations/${r.data.allocationId}`, { state: { flash: `Funds allocated. Sanction order ${r.data.sanctionOrderNo}.` } });
    }
  };

  return (
    <div className="card stack">
      <h2>Allocate funds – {item.applicationId}</h2>
      <ErrorBox error={act.error} onClose={() => act.setError(null)} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      <div className="grid-3">
        <Field label="Approved amount"><input value={money(item.approvedAmount)} disabled /></Field>
        <Field label="Fund pool" required hint={pool && `Available balance ${money(pool.availableBalance)}`}>
          <select value={poolId} onChange={(e) => setPoolId(e.target.value)}>
            {pools.map((p) => <option key={p.poolId} value={p.poolId}>{p.name} ({p.fiscalYear})</option>)}
          </select>
        </Field>
        <Field label="Allocation (₹)" required>
          <input type="number" min="1" value={amount} onChange={(e) => setAmount(e.target.value)} />
        </Field>
      </div>
      <Field label="Remarks"><input value={remarks} onChange={(e) => setRemarks(e.target.value)} /></Field>

      <h3>Installment schedule</h3>
      <table className="table">
        <thead><tr><th>Tranche</th><th>Amount (₹)</th><th>Scheduled date</th><th /></tr></thead>
        <tbody>
          {tranches.map((t, i) => (
            <tr key={i}>
              <td>#{i + 1}</td>
              <td><input type="number" min="1" value={t.amount} onChange={(e) => setTranches(tranches.map((x, j) => (j === i ? { ...x, amount: e.target.value } : x)))} /></td>
              <td><input type="date" value={t.scheduledDate} onChange={(e) => setTranches(tranches.map((x, j) => (j === i ? { ...x, scheduledDate: e.target.value } : x)))} /></td>
              <td><button className="btn btn-sm btn-ghost" onClick={() => setTranches(tranches.filter((_, j) => j !== i))}>Remove</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      <div className="toolbar">
        <button className="btn btn-sm" onClick={() => setTranches([...tranches, { amount: 0, scheduledDate: today }])}>+ Add tranche</button>
        <span className={sum === Number(amount) ? 'muted' : 'text-danger'}>Scheduled {money(sum)} of {money(amount)}</span>
      </div>
      <div className="form-actions">
        <button className="btn" disabled={act.busy} onClick={validate}>Validate</button>
        <button className="btn btn-primary" disabled={act.busy || !allocation || sum !== Number(amount)} onClick={approve}>Approve Allocation</button>
      </div>
    </div>
  );
}
