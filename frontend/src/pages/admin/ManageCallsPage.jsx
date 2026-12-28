/*
 * ======================================================================
 * FILE: ManageCallsPage.jsx
 * Admin "Grant Calls" page (UC-019): list of calls with Edit / Open / Close buttons, the
 * evaluation criteria (rubric), and pop-up forms to create or edit calls and criteria.
 * ======================================================================
 */
import { useState } from 'react';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Field, Loading, Modal, money, PageHeader, StatusBadge, SuccessBox } from '../../components/ui.jsx';

/** UC-019 Manage Grant Calls (FR-006) and the evaluation rubric. */
// Manage calls component; editing / critEdit = which pop-up is open.
export default function ManageCallsPage() {
  const { data: calls, error, loading, reload } = useFetch('/calls');
  const { data: criteria, reload: reloadCriteria } = useFetch('/criteria');
  const act = useAction();
  const [editing, setEditing] = useState(null);
  const [critEdit, setCritEdit] = useState(null);

  // POST /api/calls/{id}/open or /close.
  const transition = async (c, action) => {
    if (await act.run(() => api.post(`/calls/${c.callId}/${action}`), `Call ${action === 'open' ? 'opened' : 'closed'}.`)) reload();
  };

  return (
    <div>
      <PageHeader title="Grant Calls" subtitle="Create, publish and close calls for proposals"
                  actions={<button className="btn btn-primary" onClick={() => setEditing('new')}>+ New grant call</button>} />
      <ErrorBox error={error || act.error} onClose={() => act.setError(null)} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      {loading ? <Loading /> : !calls?.length ? <Empty>No grant calls yet.</Empty> : (
        <div className="card table-wrap">
          <table className="table">
            <thead><tr><th>ID</th><th>Title</th><th>Opens</th><th>Deadline</th><th className="num">Max grant</th><th>Eligibility</th><th>Status</th><th /></tr></thead>
            <tbody>
              {calls.map((c) => (
                <tr key={c.callId}>
                  <td className="mono">{c.callId}</td><td>{c.title}</td><td>{date(c.openDate)}</td><td>{date(c.closeDate)}</td>
                  <td className="num">{money(c.maxGrantAmount)}</td><td>{c.eligibleApplicants.replace('_', ' ').toLowerCase()}</td>
                  <td><StatusBadge status={c.status} /></td>
                  <td className="row-actions">
                    <button className="btn btn-sm" onClick={() => setEditing(c)}>Edit</button>
                    {c.status !== 'OPEN' && <button className="btn btn-sm btn-primary" onClick={() => transition(c, 'open')}>Open</button>}
                    {c.status === 'OPEN' && <button className="btn btn-sm btn-ghost" onClick={() => transition(c, 'close')}>Close</button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <PageHeader title="Evaluation criteria" subtitle="Reusable rubric criteria (EvaluationCriterion)"
                  actions={<button className="btn" onClick={() => setCritEdit('new')}>+ New criterion</button>} />
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>ID</th><th>Name</th><th>Description</th><th className="num">Max score</th><th className="num">Weightage</th><th /></tr></thead>
          <tbody>
            {criteria?.map((c) => (
              <tr key={c.criterionId}>
                <td className="mono">{c.criterionId}</td><td>{c.name}</td><td>{c.description}</td>
                <td className="num">{c.maxScore}</td><td className="num">{Number(c.weightage)}%</td>
                <td className="row-actions"><button className="btn btn-sm" onClick={() => setCritEdit(c)}>Edit</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {editing && <CallForm call={editing === 'new' ? null : editing} criteria={criteria || []} onClose={() => setEditing(null)}
                            onSaved={() => { setEditing(null); act.setOk('Grant call saved.'); reload(); }} />}
      {critEdit && <CriterionForm c={critEdit === 'new' ? null : critEdit} onClose={() => setCritEdit(null)}
                                  onSaved={() => { setCritEdit(null); reloadCriteria(); }} />}
    </div>
  );
}

// Pop-up form to create or edit a grant call (title, dates, limits, eligibility, criteria).
function CallForm({ call, criteria, onClose, onSaved }) {
  const act = useAction();
  const [f, setF] = useState(call ? {
    title: call.title, description: call.description || '', openDate: call.openDate, closeDate: call.closeDate,
    maxGrantAmount: call.maxGrantAmount, maxDurationMonths: call.maxDurationMonths, eligibilityCriteria: call.eligibilityCriteria || '',
    eligibleApplicants: call.eligibleApplicants, criterionIds: call.evaluationCriteria.map((c) => c.criterionId),
  } : {
    title: '', description: '', openDate: '', closeDate: '', maxGrantAmount: '', maxDurationMonths: 12,
    eligibilityCriteria: '', eligibleApplicants: 'ALL', criterionIds: criteria.map((c) => c.criterionId),
  });
  // onChange handler for one field.
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  // Adds or removes a criterion from the call's selected criteria.
  const toggle = (id) => setF({ ...f, criterionIds: f.criterionIds.includes(id) ? f.criterionIds.filter((x) => x !== id) : [...f.criterionIds, id] });

  // PUT (edit) or POST (new) the call.
  const save = async (e) => {
    e.preventDefault();
    const body = { ...f, maxGrantAmount: Number(f.maxGrantAmount), maxDurationMonths: Number(f.maxDurationMonths) };
    if (await act.run(() => (call ? api.put(`/calls/${call.callId}`, body) : api.post('/calls', body)))) onSaved();
  };

  return (
    <Modal title={call ? `Edit ${call.callId}` : 'New grant call'} onClose={onClose} wide>
      <form className="stack" onSubmit={save}>
        <ErrorBox error={act.error} />
        <Field label="Grant call name" required><input value={f.title} onChange={set('title')} required /></Field>
        <Field label="Description"><textarea value={f.description} onChange={set('description')} /></Field>
        <div className="grid-2">
          <Field label="Opening date" required><input type="date" value={f.openDate} onChange={set('openDate')} required /></Field>
          <Field label="Submission deadline" required><input type="date" value={f.closeDate} onChange={set('closeDate')} required /></Field>
          <Field label="Funding limit (₹)" required><input type="number" min="1" value={f.maxGrantAmount} onChange={set('maxGrantAmount')} required /></Field>
          <Field label="Maximum duration (months)" required><input type="number" min="1" max="60" value={f.maxDurationMonths} onChange={set('maxDurationMonths')} required /></Field>
          <Field label="Who can apply" required>
            <select value={f.eligibleApplicants} onChange={set('eligibleApplicants')}>
              <option value="ALL">All applicants</option>
              <option value="FACULTY_ONLY">Faculty only</option>
              <option value="STUDENTS_ONLY">Students only</option>
            </select>
          </Field>
        </div>
        <Field label="Eligibility criteria"><textarea value={f.eligibilityCriteria} onChange={set('eligibilityCriteria')} /></Field>
        <div className="field">
          <span className="field-label">Evaluation criteria <span className="req">*</span></span>
          {criteria.map((c) => (
            <label key={c.criterionId} className="check">
              <input type="checkbox" checked={f.criterionIds.includes(c.criterionId)} onChange={() => toggle(c.criterionId)} />
              {c.name} <span className="muted small">(max {c.maxScore}, weight {Number(c.weightage)}%)</span>
            </label>
          ))}
        </div>
        <div className="form-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={act.busy}>Save</button>
        </div>
      </form>
    </Modal>
  );
}

// Pop-up form to create or edit an evaluation criterion (name, max score, weightage).
function CriterionForm({ c, onClose, onSaved }) {
  const act = useAction();
  const [f, setF] = useState(c ? { name: c.name, description: c.description || '', maxScore: c.maxScore, weightage: c.weightage }
    : { name: '', description: '', maxScore: 10, weightage: 25 });
  // onChange handler for one field.
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  // PUT (edit) or POST (new) the criterion.
  const save = async (e) => {
    e.preventDefault();
    const body = { ...f, maxScore: Number(f.maxScore), weightage: Number(f.weightage) };
    if (await act.run(() => (c ? api.put(`/criteria/${c.criterionId}`, body) : api.post('/criteria', body)))) onSaved();
  };
  return (
    <Modal title={c ? `Edit ${c.criterionId}` : 'New criterion'} onClose={onClose}>
      <form className="stack" onSubmit={save}>
        <ErrorBox error={act.error} />
        <Field label="Name" required><input value={f.name} onChange={set('name')} required /></Field>
        <Field label="Description"><input value={f.description} onChange={set('description')} /></Field>
        <div className="grid-2">
          <Field label="Maximum score" required><input type="number" min="1" max="100" value={f.maxScore} onChange={set('maxScore')} required /></Field>
          <Field label="Weightage (%)" required><input type="number" min="0.01" max="100" step="0.01" value={f.weightage} onChange={set('weightage')} required /></Field>
        </div>
        <div className="form-actions"><button className="btn btn-primary" disabled={act.busy}>Save</button></div>
      </form>
    </Modal>
  );
}
