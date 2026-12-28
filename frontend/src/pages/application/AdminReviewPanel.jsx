/*
 * ======================================================================
 * FILE: AdminReviewPanel.jsx
 * "Reviews & Decision" tab for the admin on an application:
 * - assign a reviewer with a due date (UC-006),
 * - consolidated view: completed / pending counts, average score, recommendations (FR-018),
 * - record a decision: approve with amount, reject or request revision with remarks.
 * Management sees it read-only (readOnly = true).
 * ======================================================================
 */
import { useState } from 'react';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { date, ErrorBox, Field, Loading, money, Stat, StatusBadge, SuccessBox } from '../../components/ui.jsx';

// Application statuses in which reviewers can still be assigned.
const ASSIGNABLE = ['SUBMITTED', 'UNDER_REVIEW', 'RESUBMITTED'];

/** UC-006 Assign Reviewers, FR-018 consolidated view and UC-008/009/010 decision (administrator). */
// Panel component; app = the application, reload = refresh the parent page.
export default function AdminReviewPanel({ app, reload, readOnly }) {
  const id = app.applicationId;
  const { data: cons, reload: reloadCons } = useFetch(`/applications/${id}/reviews/consolidated`);
  const { data: reviewers } = useFetch(readOnly ? null : '/users/reviewers');
  const act = useAction();
  const inTwoWeeks = new Date(Date.now() + 14 * 864e5).toISOString().slice(0, 10);
  const [assign, setAssign] = useState({ reviewerId: '', dueDate: inTwoWeeks });
  const [decision, setDecision] = useState({ outcome: 'APPROVED', approvedAmount: app.requestedAmount, remarks: '' });

  // Reloads both the application and the consolidated review data.
  const refresh = () => {
    reload();
    reloadCons();
  };

  // POST /api/applications/{id}/assignments with reviewer and due date.
  const doAssign = async (e) => {
    e.preventDefault();
    if (await act.run(() => api.post(`/applications/${id}/assignments`, assign), 'Reviewer assigned and notified.')) {
      setAssign({ ...assign, reviewerId: '' });
      refresh();
    }
  };

  // Asks for confirmation, then POST /api/applications/{id}/decision (amount only for approval).
  const doDecide = async (e) => {
    e.preventDefault();
    const body = { ...decision, approvedAmount: decision.outcome === 'APPROVED' ? Number(decision.approvedAmount) : null };
    const label = { APPROVED: 'approved', REJECTED: 'rejected', REVISE: 'returned for revision' }[decision.outcome];
    if (!window.confirm(`Record decision: application ${label}?`)) return;
    if (await act.run(() => api.post(`/applications/${id}/decision`, body), `Decision recorded: ${label}.`)) refresh();
  };

  if (!cons) return <Loading />;
  // Show the assign form only while the application can still get reviewers.
  const canAssign = !readOnly && ASSIGNABLE.includes(app.status);
  // Show the decision form only while the application is UNDER_REVIEW.
  const canDecide = !readOnly && app.status === 'UNDER_REVIEW';

  return (
    <div>
      <ErrorBox error={act.error} onClose={() => act.setError(null)} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />

      <div className="grid-4">
        <Stat label="Current round" value={cons.currentRound} />
        <Stat label="Completed reviews" value={cons.completed} />
        <Stat label="Pending reviews" value={cons.pending} />
        <Stat label="Average score" value={cons.averageScore != null ? `${Number(cons.averageScore)}%` : '—'} />
      </div>
      <p className="muted small" style={{ marginTop: 8 }}>
        Recommendations this round:{' '}
        {Object.keys(cons.recommendations).length === 0 ? 'none yet' :
          Object.entries(cons.recommendations).map(([k, v]) => `${k} × ${v}`).join(' · ')}
        {cons.allReviewsComplete && ' — all assigned reviews are complete.'}
      </p>

      {canAssign && (
        <form className="card" onSubmit={doAssign}>
          <h2>Assign a reviewer</h2>
          <div className="grid-3 align-end">
            <Field label="Reviewer" required>
              <select value={assign.reviewerId} onChange={(e) => setAssign({ ...assign, reviewerId: e.target.value })} required>
                <option value="">Select reviewer…</option>
                {reviewers?.map((r) => <option key={r.userId} value={r.userId}>{r.name}</option>)}
              </select>
            </Field>
            <Field label="Due date" required>
              <input type="date" value={assign.dueDate} min={new Date().toISOString().slice(0, 10)} onChange={(e) => setAssign({ ...assign, dueDate: e.target.value })} required />
            </Field>
            <div><button className="btn btn-primary" disabled={act.busy}>Assign</button></div>
          </div>
        </form>
      )}

      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>Round</th><th>Reviewer</th><th>Due</th><th>Assignment</th><th>Recommendation</th><th className="num">Score</th></tr></thead>
          <tbody>
            {cons.entries.length === 0 && <tr><td colSpan={6} className="muted">No reviewers assigned yet.</td></tr>}
            {cons.entries.map(({ assignment: a, review: r }) => (
              <tr key={a.assignmentId}>
                <td>{a.round}</td>
                <td>{a.reviewerName}</td>
                <td>{date(a.dueDate)}{a.overdue && <span className="badge badge-danger" style={{ marginLeft: 6 }}>OVERDUE</span>}</td>
                <td><StatusBadge status={a.status} />{a.declineReason && <div className="muted small">{a.declineReason}</div>}</td>
                <td>{r ? <StatusBadge status={r.recommendation} /> : '—'}</td>
                <td className="num">{r?.overallScore != null ? `${Number(r.overallScore)}%` : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {cons.entries.filter((e) => e.review).map(({ assignment: a, review: r }) => (
        <details key={a.assignmentId} className="card">
          <summary><strong>{a.reviewerName}</strong> · round {a.round} · <StatusBadge status={r.recommendation} /> · {Number(r.overallScore)}%</summary>
          <table className="table" style={{ marginTop: 10 }}>
            <thead><tr><th>Criterion</th><th className="num">Score</th><th>Remark</th></tr></thead>
            <tbody>
              {r.scores.map((s) => (
                <tr key={s.criterionId}><td>{s.criterionName} <span className="muted small">({Number(s.weightage)}%)</span></td>
                  <td className="num">{Number(s.score)} / {s.maxScore}</td><td>{s.remark || '—'}</td></tr>
              ))}
            </tbody>
          </table>
          <p className="pre">{r.comments}</p>
        </details>
      ))}

      {canDecide && (
        <form className="card stack" onSubmit={doDecide}>
          <h2>Record decision</h2>
          {cons.completed < 1 && <div className="alert alert-warn">At least one completed review is required before a decision (BR-004).</div>}
          <div className="grid-3">
            <Field label="Outcome" required>
              <select value={decision.outcome} onChange={(e) => setDecision({ ...decision, outcome: e.target.value })}>
                <option value="APPROVED">Approve</option>
                <option value="REJECTED">Reject</option>
                <option value="REVISE">Request revision</option>
              </select>
            </Field>
            {decision.outcome === 'APPROVED' && (
              <Field label="Approved amount (₹)" required hint={`Requested ${money(app.requestedAmount)}`}>
                <input type="number" min="1" value={decision.approvedAmount} onChange={(e) => setDecision({ ...decision, approvedAmount: e.target.value })} required />
              </Field>
            )}
          </div>
          <Field label={decision.outcome === 'REJECTED' ? 'Reason for rejection' : decision.outcome === 'REVISE' ? 'What must be revised' : 'Remarks'}
                 required={decision.outcome !== 'APPROVED'}>
            <textarea value={decision.remarks} onChange={(e) => setDecision({ ...decision, remarks: e.target.value })} required={decision.outcome !== 'APPROVED'} />
          </Field>
          <div className="form-actions">
            <button className={`btn ${decision.outcome === 'REJECTED' ? 'btn-danger' : 'btn-primary'}`} disabled={act.busy || cons.completed < 1}>
              Record decision
            </button>
          </div>
        </form>
      )}
    </div>
  );
}

