/*
 * ======================================================================
 * FILE: ProgressTab.jsx
 * "Progress" tab of a funded project (UC-014/015/016): milestones, progress updates with
 * reviewer/admin comments, the final report (with optional file upload) and the admin's
 * "Close grant" button. The backend's canReport / canComment / canClose flags decide which
 * forms are shown. Every action returns the refreshed overview, which replaces the data.
 * ======================================================================
 */
import { useRef, useState } from 'react';
import api, { downloadUrl, errorOf } from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Field, Loading, StatusBadge, SuccessBox } from '../../components/ui.jsx';

/** UC-014 / UC-015 / UC-016 - milestones, progress updates, final report and grant closure (FR-031..037). */
// Progress tab component; reloadApp refreshes the parent page (e.g. status after closing).
export default function ProgressTab({ applicationId, reloadApp }) {
  const { data: p, error, setData } = useFetch(`/applications/${applicationId}/progress`);
  const act = useAction();

  if (error) return <ErrorBox error={error} />;
  if (!p) return <Loading />;

  // Runs an action, shows its result and refreshes the parent page.
  const apply = async (fn, msg) => {
    const r = await act.run(fn, msg);
    if (r) {
      setData(r.data);
      reloadApp?.();
    }
    return r;
  };

  return (
    <div>
      <ErrorBox error={act.error} onClose={() => act.setError(null)} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      {!p.canReport && p.status !== 'CLOSED' && <p className="muted">Progress reporting is open while the grant is funded.</p>}
      {p.status === 'CLOSED' && <div className="alert alert-success">This grant is closed.</div>}

      <Milestones p={p} apply={apply} applicationId={applicationId} />
      {p.canReport && <NewUpdate p={p} apply={apply} applicationId={applicationId} />}
      <Updates p={p} apply={apply} />
      <FinalReport p={p} apply={apply} applicationId={applicationId} />

      {p.canClose && (
        <div className="card">
          <h2>Close grant</h2>
          <p className="muted">A grant can be closed only after the final report has been accepted (BR-011). Unreleased tranches are cancelled and returned to the fund pool.</p>
          <button className="btn btn-danger" disabled={act.busy}
                  onClick={() => window.confirm('Close this grant?') && apply(() => api.post(`/applications/${applicationId}/close`), 'Grant closed.')}>
            Close grant
          </button>
        </div>
      )}
    </div>
  );
}

// Milestone list with "mark achieved" buttons and a form to add a milestone.
function Milestones({ p, apply, applicationId }) {
  const [f, setF] = useState({ title: '', description: '', targetDate: '' });
  // POST /api/applications/{id}/milestones and clear the form.
  const add = async (e) => {
    e.preventDefault();
    if (await apply(() => api.post(`/applications/${applicationId}/milestones`, f), 'Milestone added.')) setF({ title: '', description: '', targetDate: '' });
  };
  return (
    <div className="card">
      <h2>Milestones</h2>
      {p.milestones.length === 0 ? <p className="muted">No milestones recorded.</p> : (
        <table className="table">
          <thead><tr><th>Milestone</th><th>Target</th><th>Status</th><th /></tr></thead>
          <tbody>
            {p.milestones.map((m) => (
              <tr key={m.milestoneId}>
                <td>{m.title}{m.description && <div className="muted small">{m.description}</div>}</td>
                <td>{date(m.targetDate)}</td>
                <td><StatusBadge status={m.status} />{m.achievedOn && <span className="muted small"> {date(m.achievedOn)}</span>}</td>
                <td className="row-actions">
                  {p.canReport && m.status === 'PENDING' && (
                    <button className="btn btn-sm" onClick={() => apply(() => api.post(`/milestones/${m.milestoneId}/achieved`), 'Milestone marked as achieved.')}>Mark achieved</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {p.canReport && (
        <form onSubmit={add} className="grid-4 align-end" style={{ marginTop: 12 }}>
          <Field label="New milestone" required><input value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} required /></Field>
          <Field label="Description"><input value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} /></Field>
          <Field label="Target date" required><input type="date" value={f.targetDate} onChange={(e) => setF({ ...f, targetDate: e.target.value })} required /></Field>
          <div><button className="btn">Add milestone</button></div>
        </form>
      )}
    </div>
  );
}

// Form to submit a progress update, optionally about a milestone.
function NewUpdate({ p, apply, applicationId }) {
  const [f, setF] = useState({ description: '', milestoneId: '', milestoneAchieved: false });
  // POST /api/applications/{id}/progress.
  const submit = async (e) => {
    e.preventDefault();
    const body = { ...f, milestoneId: f.milestoneId || null };
    if (await apply(() => api.post(`/applications/${applicationId}/progress`, body), 'Progress update submitted.')) {
      setF({ description: '', milestoneId: '', milestoneAchieved: false });
    }
  };
  return (
    <form className="card stack" onSubmit={submit}>
      <h2>Submit progress update</h2>
      <Field label="What has been done since the last update?" required>
        <textarea value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} required />
      </Field>
      <div className="grid-2 align-end">
        <Field label="Related milestone">
          <select value={f.milestoneId} onChange={(e) => setF({ ...f, milestoneId: e.target.value })}>
            <option value="">— none —</option>
            {p.milestones.map((m) => <option key={m.milestoneId} value={m.milestoneId}>{m.title}</option>)}
          </select>
        </Field>
        {f.milestoneId && (
          <label className="check"><input type="checkbox" checked={f.milestoneAchieved} onChange={(e) => setF({ ...f, milestoneAchieved: e.target.checked })} /> This milestone is achieved</label>
        )}
      </div>
      <div className="form-actions"><button className="btn btn-primary">Submit update</button></div>
    </form>
  );
}

// Progress history; admin/reviewers can add a comment to each update.
function Updates({ p, apply }) {
  const [comment, setComment] = useState({});
  return (
    <div className="card">
      <h2>Progress history</h2>
      {p.updates.length === 0 ? <Empty>No progress updates yet.</Empty> : p.updates.map((u) => (
        <div key={u.updateId} className="feedback">
          <div><strong>{date(u.submissionDate)}</strong>{u.milestoneTitle && <span className="muted"> · {u.milestoneTitle}</span>}</div>
          <p className="pre">{u.description}</p>
          {u.reviewerComments ? (
            <div className="alert alert-info"><div className="alert-body"><strong>{u.reviewedBy}</strong> ({date(u.reviewedOn)}): {u.reviewerComments}</div></div>
          ) : p.canComment && (
            <div className="toolbar">
              <input placeholder="Comment on this update…" value={comment[u.updateId] || ''} onChange={(e) => setComment({ ...comment, [u.updateId]: e.target.value })} style={{ flex: 1 }} />
              <button className="btn btn-sm" onClick={() => apply(() => api.post(`/progress/${u.updateId}/review`, { comments: comment[u.updateId] || '' }), 'Comment saved.')}>Save comment</button>
            </div>
          )}
        </div>
      ))}
    </div>
  );
}

// Final report form (owner) and accept / request revision buttons (admin).
function FinalReport({ p, apply, applicationId }) {
  const r = p.finalReport;
  const [f, setF] = useState({ summary: r?.summary || '', outcomes: r?.outcomes || '', documentId: r?.documentId || '' });
  const [review, setReview] = useState('');
  const [uploadError, setUploadError] = useState(null);
  const fileRef = useRef();
  // Owner can submit when there is no report yet or it was sent back for revision.
  const canSubmit = p.canReport && (!r || r.status === 'REVISION_REQUIRED');

  // Uploads the final report file as a FINAL_REPORT document and links it to the form.
  const upload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    fd.append('docType', 'FINAL_REPORT');
    try {
      const { data } = await api.post(`/applications/${applicationId}/documents`, fd);
      setF({ ...f, documentId: data.documentId, documentName: data.fileName });
      setUploadError(null);
    } catch (err) {
      setUploadError(errorOf(err));
    }
  };

  return (
    <div className="card stack">
      <h2>Final report</h2>
      {r && (
        <div>
          <p><StatusBadge status={r.status} /> submitted {date(r.submittedOn)}{r.reviewedBy && <> · reviewed by {r.reviewedBy} on {date(r.reviewedOn)}</>}</p>
          {r.reviewRemarks && <div className="alert alert-info">{r.reviewRemarks}</div>}
          {!canSubmit && (
            <>
              <h3>Summary</h3><p className="pre">{r.summary}</p>
              {r.outcomes && <><h3>Outcomes</h3><p className="pre">{r.outcomes}</p></>}
              {r.documentId && <p><a href={downloadUrl(`/documents/${r.documentId}/download`)} target="_blank" rel="noreferrer">{r.documentName}</a></p>}
            </>
          )}
        </div>
      )}
      {!r && !canSubmit && <p className="muted">No final report submitted yet.</p>}
      {canSubmit && (
        <>
          <ErrorBox error={uploadError} />
          <Field label="Summary of work done" required><textarea value={f.summary} onChange={(e) => setF({ ...f, summary: e.target.value })} /></Field>
          <Field label="Outcomes (publications, prototypes, …)"><textarea value={f.outcomes} onChange={(e) => setF({ ...f, outcomes: e.target.value })} /></Field>
          <Field label="Report file (optional)" hint={f.documentName || (f.documentId ? 'File attached' : '')}>
            <input ref={fileRef} type="file" onChange={upload} />
          </Field>
          <div className="form-actions">
            <button className="btn btn-primary" onClick={() => apply(() => api.post(`/applications/${applicationId}/final-report`,
              { summary: f.summary, outcomes: f.outcomes, documentId: f.documentId || null }), 'Final report submitted.')}>
              Submit final report
            </button>
          </div>
        </>
      )}
      {r?.status === 'SUBMITTED' && p.canClose && (
        <div className="stack">
          <Field label="Review remarks"><textarea value={review} onChange={(e) => setReview(e.target.value)} /></Field>
          <div className="form-actions">
            <button className="btn" onClick={() => apply(() => api.post(`/applications/${applicationId}/final-report/review`, { accepted: false, remarks: review }), 'Revision requested.')}>Request revision</button>
            <button className="btn btn-success" onClick={() => apply(() => api.post(`/applications/${applicationId}/final-report/review`, { accepted: true, remarks: review }), 'Final report accepted.')}>Accept report</button>
          </div>
        </div>
      )}
    </div>
  );
}
