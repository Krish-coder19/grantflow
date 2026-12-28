/*
 * ======================================================================
 * FILE: AssignmentsPage.jsx
 * Reviewer's "Review Assignments" page (wireframe 3.4). Two tables: open assignments
 * (PENDING / ACCEPTED) with Accept / Declare conflict / Open review buttons, and history
 * (COMPLETED / DECLINED). Declining opens a pop-up asking for the reason.
 * ======================================================================
 */
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Field, Loading, Modal, PageHeader, StatusBadge, SuccessBox } from '../../components/ui.jsx';

/** A7 Figure 3.4 - Review Assignments (Reviewer.viewAssignments, review history). */
// Assignments page component; declining = the assignment whose decline pop-up is open.
export default function AssignmentsPage() {
  const { data, error, loading, reload } = useFetch('/assignments');
  const act = useAction();
  const navigate = useNavigate();
  const [declining, setDeclining] = useState(null);
  const [reason, setReason] = useState('');

  // Accepts the assignment and opens the review form.
  const accept = async (a) => {
    if (await act.run(() => api.post(`/assignments/${a.assignmentId}/accept`), 'Assignment accepted.')) navigate(`/assignments/${a.assignmentId}`);
  };

  // PENDING -> POST .../decline, ACCEPTED -> POST .../conflict (both need a reason).
  const decline = async () => {
    const url = declining.status === 'PENDING' ? 'decline' : 'conflict';
    if (await act.run(() => api.post(`/assignments/${declining.assignmentId}/${url}`, { reason }), 'Conflict declared. The administrator will reassign this application.')) {
      setDeclining(null);
      setReason('');
      reload();
    }
  };

  // Assignments still to be done.
  const open = data?.filter((a) => a.status === 'PENDING' || a.status === 'ACCEPTED') || [];
  // Finished or declined assignments (history).
  const done = data?.filter((a) => a.status === 'COMPLETED' || a.status === 'DECLINED') || [];

  return (
    <div>
      <PageHeader title="Review Assignments" subtitle="Applications assigned to you for evaluation" />
      <ErrorBox error={error || act.error} onClose={() => act.setError(null)} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      {loading ? <Loading /> : (
        <>
          <h3>Open</h3>
          {open.length === 0 ? <Empty>No open assignments.</Empty> : <Table rows={open} actions={(a) => (
            <>
              {a.status === 'PENDING' && <button className="btn btn-sm btn-primary" onClick={() => accept(a)}>Accept</button>}
              {a.status === 'ACCEPTED' && <button className="btn btn-sm btn-primary" onClick={() => navigate(`/assignments/${a.assignmentId}`)}>Open review</button>}
              <button className="btn btn-sm btn-ghost" onClick={() => setDeclining(a)}>Declare conflict</button>
            </>
          )} />}
          <h3 style={{ marginTop: 20 }}>History</h3>
          {done.length === 0 ? <Empty>No completed reviews yet.</Empty> : <Table rows={done} actions={(a) => (
            a.status === 'COMPLETED' && <button className="btn btn-sm" onClick={() => navigate(`/assignments/${a.assignmentId}`)}>View</button>
          )} />}
        </>
      )}
      {declining && (
        <Modal title={`Declare conflict – ${declining.applicationId}`} onClose={() => setDeclining(null)}>
          <div className="stack">
            <ErrorBox error={act.error} />
            <Field label="Reason" required><textarea value={reason} onChange={(e) => setReason(e.target.value)} /></Field>
            <div className="form-actions">
              <button className="btn btn-ghost" onClick={() => setDeclining(null)}>Cancel</button>
              <button className="btn btn-danger" disabled={act.busy} onClick={decline}>Decline assignment</button>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
}

// Shared table for both lists; actions(a) returns the buttons for one row.
function Table({ rows, actions }) {
  return (
    <div className="card table-wrap">
      <table className="table">
        <thead><tr><th>Application</th><th>Title</th><th>Due date</th><th>Status</th><th>Recommendation</th><th /></tr></thead>
        <tbody>
          {rows.map((a) => (
            <tr key={a.assignmentId}>
              <td className="mono">{a.applicationId}{a.round > 1 && <div className="muted small">round {a.round}</div>}</td>
              <td>{a.applicationTitle}</td>
              <td>{date(a.dueDate)}{a.overdue && <span className="badge badge-danger" style={{ marginLeft: 6 }}>OVERDUE</span>}</td>
              <td><StatusBadge status={a.status} />{a.reviewStatus === 'DRAFT' && <span className="muted small"> · draft saved</span>}</td>
              <td>{a.recommendation ? <StatusBadge status={a.recommendation} /> : '—'}</td>
              <td className="row-actions">{actions(a)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
