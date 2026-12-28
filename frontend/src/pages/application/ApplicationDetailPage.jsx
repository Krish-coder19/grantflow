/*
 * ======================================================================
 * FILE: ApplicationDetailPage.jsx
 * Detail page of one application (/applications/:id) for every role. The backend only
 * returns what the role may see; this page decides which tabs and buttons to show:
 * Overview (everyone), Reviews & Decision (admin/management -> AdminReviewPanel),
 * Progress (funded; owner, staff, reviewer -> ProgressTab), Funds (funded; owner, staff,
 * finance -> FundsTab). Owners can edit (draft/revision) or withdraw; the listed mentor
 * gets the endorsement card.
 * ======================================================================
 */
import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import api, { downloadUrl } from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { useAuth } from '../../auth/AuthContext.jsx';
import { date, dateTime, ErrorBox, Field, Loading, money, PageHeader, StatusBadge, SuccessBox } from '../../components/ui.jsx';
import AdminReviewPanel from './AdminReviewPanel.jsx';
import FundsTab from './FundsTab.jsx';
import ProgressTab from './ProgressTab.jsx';

// Statuses in which the mentor can still endorse.
const AWAITING_DECISION = ['SUBMITTED', 'UNDER_REVIEW', 'RESUBMITTED'];
// Statuses in which the applicant may withdraw (before a final decision, FR-024).
const WITHDRAWABLE = ['SUBMITTED', 'UNDER_REVIEW', 'REVISION_REQUESTED', 'RESUBMITTED'];
// Statuses that have Progress / Funds tabs.
const FUNDED = ['FUND_ALLOCATED', 'IN_PROGRESS', 'CLOSED'];

/** Full application view; panels depend on the viewer's role (FR-005 role-based access). */
// Detail page component; id from the URL.
export default function ApplicationDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const location = useLocation();
  const { data: app, error, reload } = useFetch(`/applications/${id}`);
  const act = useAction();
  const [tab, setTab] = useState('overview');
  const [flash, setFlash] = useState(location.state?.flash || '');

  if (error) return <ErrorBox error={error} />;
  if (!app) return <Loading />;

  const role = user.role;
  // True if the logged-in applicant owns this application.
  const owner = role === 'APPLICANT' && app.applicant.userId === user.userId;
  const staff = role === 'ADMIN' || role === 'MANAGEMENT';
  const funded = FUNDED.includes(app.status);
  // Tabs to show, built from the role and the application's status.
  const tabs = [['overview', 'Overview']];
  if (staff) tabs.push(['reviews', 'Reviews & Decision']);
  if (funded && (owner || staff || role === 'REVIEWER')) tabs.push(['progress', 'Progress']);
  if (funded && (owner || staff || role === 'FINANCE')) tabs.push(['funds', 'Funds']);

  // Confirms, then POST /api/applications/{id}/withdraw.
  const withdraw = async () => {
    if (!window.confirm('Withdraw this application? This cannot be undone.')) return;
    if (await act.run(() => api.post(`/applications/${id}/withdraw`), 'Application withdrawn.')) reload();
  };

  return (
    <div>
      <PageHeader
        title={app.title || 'Untitled application'}
        subtitle={<><span className="mono">{app.applicationId}</span> · {app.grantCall.title} · <StatusBadge status={app.status} />
          {app.reviewRound > 1 && <span className="muted small"> · review round {app.reviewRound}</span>}</>}
        actions={<>
          {owner && app.editable && <Link className="btn btn-primary" to={`/applications/${id}/edit`}>{app.status === 'REVISION_REQUESTED' ? 'Revise & resubmit' : 'Edit'}</Link>}
          {owner && WITHDRAWABLE.includes(app.status) && <button className="btn btn-danger" onClick={withdraw}>Withdraw</button>}
          {role === 'FINANCE' && app.status === 'APPROVED' && <Link className="btn btn-primary" to={`/finance/allocate?app=${id}`}>Allocate funds</Link>}
        </>}
      />
      <SuccessBox message={flash || act.ok} onClose={() => { setFlash(''); act.setOk(''); }} />
      <ErrorBox error={act.error} onClose={() => act.setError(null)} />

      {tabs.length > 1 && (
        <div className="tabs">
          {tabs.map(([k, label]) => <button key={k} className={`tab ${tab === k ? 'active' : ''}`} onClick={() => setTab(k)}>{label}</button>)}
        </div>
      )}

      {tab === 'overview' && (
        <>
          {role === 'MENTOR' && AWAITING_DECISION.includes(app.status) && <EndorseCard app={app} reload={reload} />}
          <Overview app={app} owner={owner} staff={staff} />
        </>
      )}
      {tab === 'reviews' && <AdminReviewPanel app={app} reload={reload} readOnly={role !== 'ADMIN'} />}
      {tab === 'progress' && <ProgressTab applicationId={id} reloadApp={reload} />}
      {tab === 'funds' && <FundsTab applicationId={id} />}
    </div>
  );
}

// Overview tab: proposal text, team, budget, documents, decision history, reviewer feedback.
function Overview({ app, owner, staff }) {
  const last = app.decisions?.[app.decisions.length - 1];
  return (
    <>
      {owner && last && (
        <div className={`alert ${last.outcome === 'APPROVED' ? 'alert-success' : last.outcome === 'REJECTED' ? 'alert-error' : 'alert-warn'}`}>
          <div className="alert-body">
            <strong>Decision: {last.outcome.replace('_', ' ')}</strong> on {date(last.decidedOn)}
            {last.approvedAmount && <> · approved amount {money(last.approvedAmount)}</>}
            {last.remarks && <div>{last.remarks}</div>}
          </div>
        </div>
      )}
      <div className="grid-2 align-start">
        <div className="card">
          <h2>Project</h2>
          <dl className="dl">
            <div><dt>Research area</dt><dd>{app.researchArea || '—'}</dd></div>
            <div><dt>Duration</dt><dd>{app.durationMonths ? `${app.durationMonths} months` : '—'}</dd></div>
            <div><dt>Requested amount</dt><dd>{money(app.requestedAmount)}</dd></div>
            <div><dt>Submitted on</dt><dd>{date(app.submissionDate)}</dd></div>
            <div><dt>Call deadline</dt><dd>{date(app.grantCall.closeDate)}</dd></div>
          </dl>
        </div>
        <div className="card">
          <h2>Applicant</h2>
          <dl className="dl">
            <div><dt>Name</dt><dd>{app.applicant.name}</dd></div>
            <div><dt>Category</dt><dd>{app.applicant.category.toLowerCase()}</dd></div>
            <div><dt>Department</dt><dd>{app.applicant.department || '—'}</dd></div>
            <div><dt>Designation</dt><dd>{app.applicant.designation || '—'}</dd></div>
            <div><dt>Faculty mentor</dt><dd>{app.mentor?.name || '—'}</dd></div>
          </dl>
        </div>
      </div>
      <div className="card">
        <h2>Proposal</h2>
        <h3>Abstract</h3><p className="pre">{app.abstractText || '—'}</p>
        <h3>Objectives</h3><p className="pre">{app.objectives || '—'}</p>
        <h3>Methodology</h3><p className="pre">{app.methodology || '—'}</p>
      </div>
      <div className="grid-2 align-start">
        <div className="card">
          <h2>Budget</h2>
          <table className="table">
            <thead><tr><th>Category</th><th>Description</th><th className="num">Amount</th></tr></thead>
            <tbody>
              {app.budget.items.map((i) => (
                <tr key={i.itemId}><td>{i.category}</td><td>{i.description}</td><td className="num">{money(i.amount)}</td></tr>
              ))}
              <tr><td colSpan={2}><strong>Total</strong></td><td className="num"><strong>{money(app.budget.totalAmount)}</strong></td></tr>
            </tbody>
          </table>
          {app.budget.justification && <p className="small muted">{app.budget.justification}</p>}
        </div>
        <div className="card">
          <h2>Team & documents</h2>
          <h3>Co-investigators</h3>
          {app.coInvestigators.length === 0 ? <p className="muted">None</p> : (
            <ul className="plain">
              {app.coInvestigators.map((c) => <li key={c.coInvId}>{c.name} <span className="muted small">· {c.roleInProject || 'member'} · {c.institution} · {c.email}</span></li>)}
            </ul>
          )}
          <h3>Documents</h3>
          {app.documents.length === 0 ? <p className="muted">None</p> : (
            <ul className="plain">
              {app.documents.map((d) => (
                <li key={d.documentId}>
                  <a href={downloadUrl(`/documents/${d.documentId}/download`)} target="_blank" rel="noreferrer">{d.fileName}</a>{' '}
                  <span className="muted small">· {d.docType.replaceAll('_', ' ').toLowerCase()} · {d.fileSizeKB} KB</span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
      {app.endorsement && (
        <div className="card">
          <h2>Mentor endorsement</h2>
          <p><StatusBadge status={app.endorsement.endorsed ? 'APPROVED' : 'REVISE'} /> {app.endorsement.mentorName} · {dateTime(app.endorsement.endorsedOn)}</p>
          {app.endorsement.comments && <p className="pre">{app.endorsement.comments}</p>}
        </div>
      )}
      {(owner || staff) && app.reviewFeedback?.length > 0 && (
        <div className="card">
          <h2>Review feedback</h2>
          {app.reviewFeedback.map((f, i) => (
            <div key={i} className="feedback">
              <div><strong>{f.reviewer}</strong> · round {f.round} · <StatusBadge status={f.recommendation} />
                {f.overallScore != null && <span className="muted"> · score {Number(f.overallScore)}%</span>}</div>
              <p className="pre">{f.comments}</p>
            </div>
          ))}
        </div>
      )}
      {app.decisions?.length > 0 && (staff || owner) && (
        <div className="card">
          <h2>Decision history</h2>
          <table className="table">
            <thead><tr><th>Date</th><th>Outcome</th><th className="num">Approved amount</th><th>Remarks</th><th>Decided by</th></tr></thead>
            <tbody>
              {app.decisions.map((d) => (
                <tr key={d.decisionId}><td>{date(d.decidedOn)}</td><td><StatusBadge status={d.outcome} /></td>
                  <td className="num">{money(d.approvedAmount)}</td><td>{d.remarks || '—'}</td><td>{d.decidedBy}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}

/** UC-005 Endorse Application (FR-013). */
// Mentor's card to endorse or comment (comments required when not endorsing).
function EndorseCard({ app, reload }) {
  const [comments, setComments] = useState(app.endorsement?.comments || '');
  const act = useAction();
  // POST /api/applications/{id}/endorsement with endorsed true/false and comments.
  const send = async (endorsed) => {
    if (await act.run(() => api.post(`/applications/${app.applicationId}/endorsement`, { endorsed, comments }), 'Your response was recorded.')) reload();
  };
  return (
    <div className="card stack">
      <h2>Your endorsement</h2>
      <ErrorBox error={act.error} />
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      <Field label="Comments for the reviewers and applicant"><textarea value={comments} onChange={(e) => setComments(e.target.value)} /></Field>
      <div className="form-actions">
        <button className="btn" disabled={act.busy} onClick={() => send(false)}>Comment without endorsing</button>
        <button className="btn btn-success" disabled={act.busy} onClick={() => send(true)}>Endorse proposal</button>
      </div>
    </div>
  );
}
