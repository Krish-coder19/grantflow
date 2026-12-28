/*
 * ======================================================================
 * FILE: FundPoolsPage.jsx
 * Fund Pools page: list of pools with total / allocated / available amounts. Finance
 * officers can create and edit pools in a pop-up; admin and management can only view.
 * ======================================================================
 */
import { useState } from 'react';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { useAuth } from '../../auth/AuthContext.jsx';
import { Empty, ErrorBox, Field, Loading, Modal, money, PageHeader, SuccessBox } from '../../components/ui.jsx';

/** Fund pools per fiscal year / scheme (FundPool, A4 class 17). */
// Fund pools component; editing = null (closed), 'new', or the pool being edited.
export default function FundPoolsPage() {
  const { user } = useAuth();
  const { data, error, loading, reload } = useFetch('/fund-pools');
  const act = useAction();
  const [editing, setEditing] = useState(null);
  const [f, setF] = useState({ name: '', fiscalYear: '', totalAmount: '' });
  const canEdit = user.role === 'FINANCE';

  // Opens the pop-up form, pre-filled when editing an existing pool.
  const open = (p) => {
    setEditing(p || 'new');
    setF(p ? { name: p.name, fiscalYear: p.fiscalYear, totalAmount: p.totalAmount } : { name: '', fiscalYear: '', totalAmount: '' });
  };

  // Creates (POST) or updates (PUT) the pool, then closes the pop-up and reloads.
  const save = async (e) => {
    e.preventDefault();
    const body = { ...f, totalAmount: Number(f.totalAmount) };
    const ok = await act.run(() => (editing === 'new' ? api.post('/fund-pools', body) : api.put(`/fund-pools/${editing.poolId}`, body)), 'Fund pool saved.');
    if (ok) {
      setEditing(null);
      reload();
    }
  };

  return (
    <div>
      <PageHeader title="Fund Pools" actions={canEdit && <button className="btn btn-primary" onClick={() => open(null)}>+ New pool</button>} />
      <ErrorBox error={error} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      {loading ? <Loading /> : !data?.length ? <Empty>No fund pools.</Empty> : (
        <div className="card table-wrap">
          <table className="table">
            <thead><tr><th>Pool</th><th>Name</th><th>Fiscal year</th><th className="num">Total</th><th className="num">Allocated</th><th className="num">Available</th><th /></tr></thead>
            <tbody>
              {data.map((p) => (
                <tr key={p.poolId}>
                  <td className="mono">{p.poolId}</td><td>{p.name}</td><td>{p.fiscalYear}</td>
                  <td className="num">{money(p.totalAmount)}</td><td className="num">{money(p.allocatedAmount)}</td><td className="num"><strong>{money(p.availableBalance)}</strong></td>
                  <td className="row-actions">{canEdit && <button className="btn btn-sm" onClick={() => open(p)}>Edit</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <Modal title={editing === 'new' ? 'New fund pool' : `Edit ${editing.poolId}`} onClose={() => setEditing(null)}>
          <form className="stack" onSubmit={save}>
            <ErrorBox error={act.error} />
            <Field label="Name" required><input value={f.name} onChange={(e) => setF({ ...f, name: e.target.value })} required /></Field>
            <Field label="Fiscal year" required hint="e.g. 2026-27"><input value={f.fiscalYear} onChange={(e) => setF({ ...f, fiscalYear: e.target.value })} required /></Field>
            <Field label="Total amount (₹)" required><input type="number" min="1" value={f.totalAmount} onChange={(e) => setF({ ...f, totalAmount: e.target.value })} required /></Field>
            <div className="form-actions"><button className="btn btn-primary" disabled={act.busy}>Save</button></div>
          </form>
        </Modal>
      )}
    </div>
  );
}
