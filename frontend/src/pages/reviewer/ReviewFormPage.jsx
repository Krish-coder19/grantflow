/*
 * ======================================================================
 * FILE: ReviewFormPage.jsx
 * Reviewer's evaluation form (wireframe 3.5, UC-007): one score + remark per criterion,
 * a recommendation and comments. "Save draft" (PUT) keeps it unsent; "Submit" (POST
 * .../submit) sends it - after that it is read-only. The application details are shown
 * alongside. Admin and management can open it read-only.
 * ======================================================================
 */
import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { downloadUrl, errorOf } from '../../api/client.js';
import { useFetch } from '../../api/hooks.js';
import { ErrorBox, Field, Loading, money, PageHeader, StatusBadge, SuccessBox } from '../../components/ui.jsx';

/** A7 Figure 3.5 - Application Review (UC-007 steps 2-8, FR-015..017). */
// Review form component; id = assignment id from the URL.
export default function ReviewFormPage() {
  const { id } = useParams();
  const { data: form, error, setData } = useFetch(`/assignments/${id}/review`);
  const appId = form?.assignment.applicationId;
  const { data: app } = useFetch(appId ? `/applications/${appId}` : null);
  const [scores, setScores] = useState({});
  const [recommendation, setRecommendation] = useState('');
  const [comments, setComments] = useState('');
  const [err, setErr] = useState(null);
  const [ok, setOk] = useState('');
  const [busy, setBusy] = useState(false);

  // When the form data arrives, copy any saved draft into the inputs.
  useEffect(() => {
    if (!form) return;
    const s = {};
    form.review?.scores.forEach((x) => { s[x.criterionId] = { score: x.score, remark: x.remark || '' }; });
    setScores(s);
    setRecommendation(form.review?.recommendation || '');
    setComments(form.review?.comments || '');
  }, [form]);

  if (error) return <ErrorBox error={error} />;
  if (!form) return <Loading />;

  // Inputs are enabled only for an ACCEPTED assignment whose review is not submitted.
  const editable = form.assignment.status === 'ACCEPTED' && form.review?.status !== 'SUBMITTED';
  // Builds the JSON for the backend from the inputs (empty scores are left out).
  const body = () => ({
    scores: Object.entries(scores).filter(([, v]) => v.score !== '' && v.score != null)
      .map(([criterionId, v]) => ({ criterionId, score: Number(v.score), remark: v.remark })),
    recommendation: recommendation || null,
    comments,
  });
  // Live preview of the overall score, same formula as Review.computeOverallScore():
  // sum(score/max x weight) / sum(weights) x 100.
  const preview = (() => {
    let w = 0, t = 0;
    form.criteria.forEach((c) => {
      const v = scores[c.criterionId]?.score;
      if (v !== undefined && v !== '') { w += (Number(v) / c.maxScore) * Number(c.weightage); t += Number(c.weightage); }
    });
    return t ? ((w / t) * 100).toFixed(2) : null;
  })();

  // Saves the draft (submit=false) or submits the review (submit=true).
  const send = async (submit) => {
    setBusy(true);
    setErr(null);
    try {
      const r = submit ? await api.post(`/assignments/${id}/review/submit`, body()) : await api.put(`/assignments/${id}/review`, body());
      setData(r.data);
      setOk(submit ? 'Review submitted. Thank you!' : 'Draft saved. It will not count until submitted.');
    } catch (e) {
      setErr(errorOf(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Application Review"
        subtitle={<><span className="mono">{form.assignment.applicationId}</span> · {form.assignment.applicationTitle} · <StatusBadge status={form.assignment.status} /></>}
        actions={<Link className="btn btn-ghost" to="/assignments">Back to assignments</Link>}
      />
      <ErrorBox error={err} onClose={() => setErr(null)} />
      <SuccessBox message={ok} onClose={() => setOk('')} />
      <div className="grid-2 align-start">
        <div>
          {app ? (
            <div className="card">
              <h2>Proposal</h2>
              <p className="muted small">{app.researchArea} · {app.durationMonths} months · requested {money(app.requestedAmount)}</p>
              <h3>Abstract</h3><p className="pre">{app.abstractText}</p>
              <h3>Objectives</h3><p className="pre">{app.objectives}</p>
              <h3>Methodology</h3><p className="pre">{app.methodology}</p>
              <h3>Budget</h3>
              <ul className="plain">{app.budget.items.map((i) => <li key={i.itemId}>{i.category}: {i.description} — {money(i.amount)}</li>)}</ul>
              <h3>Documents</h3>
              <ul className="plain">{app.documents.map((d) => (
                <li key={d.documentId}><a href={downloadUrl(`/documents/${d.documentId}/download`)} target="_blank" rel="noreferrer">{d.fileName}</a> <span className="muted small">{d.docType}</span></li>
              ))}</ul>
              {app.endorsement && (
                <>
                  <h3>Mentor endorsement</h3>
                  <p><StatusBadge status={app.endorsement.endorsed ? 'APPROVED' : 'REVISE'} /> {app.endorsement.mentorName}: {app.endorsement.comments || '—'}</p>
                </>
              )}
            </div>
          ) : <Loading />}
        </div>
        <div className="card stack">
          <h2>Evaluation</h2>
          {form.criteria.map((c) => (
            <div key={c.criterionId} className="criterion">
              <div className="criterion-head">
                <strong>{c.name}</strong> <span className="muted small">weight {Number(c.weightage)}% · max {c.maxScore}</span>
              </div>
              {c.description && <div className="muted small">{c.description}</div>}
              <div className="grid-2">
                <Field label={`Score (0–${c.maxScore})`}>
                  <input type="number" min="0" max={c.maxScore} step="0.5" disabled={!editable}
                         value={scores[c.criterionId]?.score ?? ''}
                         onChange={(e) => setScores({ ...scores, [c.criterionId]: { ...scores[c.criterionId], score: e.target.value } })} />
                </Field>
                <Field label="Remark">
                  <input disabled={!editable} value={scores[c.criterionId]?.remark ?? ''}
                         onChange={(e) => setScores({ ...scores, [c.criterionId]: { ...scores[c.criterionId], remark: e.target.value } })} />
                </Field>
              </div>
            </div>
          ))}
          <div className="alert alert-info">Weighted overall score: <strong>{form.review?.status === 'SUBMITTED' ? `${Number(form.review.overallScore)}%` : preview ? `${preview}%` : '—'}</strong></div>
          <Field label="Recommendation" required>
            <select value={recommendation} disabled={!editable} onChange={(e) => setRecommendation(e.target.value)}>
              <option value="">Select…</option>
              <option value="APPROVE">Approve</option>
              <option value="REVISE">Request revision</option>
              <option value="REJECT">Reject</option>
            </select>
          </Field>
          <Field label="Comments / justification" required>
            <textarea disabled={!editable} value={comments} onChange={(e) => setComments(e.target.value)} />
          </Field>
          {editable ? (
            <div className="form-actions">
              <button className="btn" disabled={busy} onClick={() => send(false)}>Save draft</button>
              <button className="btn btn-primary" disabled={busy} onClick={() => send(true)}>Submit review</button>
            </div>
          ) : (
            <p className="muted small">
              {form.review?.status === 'SUBMITTED' ? `Submitted on ${form.review.submittedOn}.` : 'Accept the assignment to start the review.'}
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
