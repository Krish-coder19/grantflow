/*
 * ======================================================================
 * FILE: GrantCallsPage.jsx
 * Applicant's "Grant Calls" page (wireframe 3.1, UC-003 entry point): open calls with
 * deadline, max amount and eligibility; "Check eligibility" asks the backend, and
 * "Start application" creates a draft and opens the application form. Also shows small
 * counters of the applicant's applications in review / funded.
 * ======================================================================
 */
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../../api/client.js';
import { useAction, useFetch } from '../../api/hooks.js';
import { date, Empty, ErrorBox, Loading, money, PageHeader, StatusBadge } from '../../components/ui.jsx';

// Statuses counted as "in review".
const IN_REVIEW = ['SUBMITTED', 'UNDER_REVIEW', 'RESUBMITTED'];
// Statuses counted as "funded".
const FUNDED = ['FUND_ALLOCATED', 'IN_PROGRESS', 'CLOSED'];

/** A7 Figure 3.1 - Open Grant Calls (UC-003 entry point). */
// Grant calls page component; eligibility = results of eligibility checks per call.
export default function GrantCallsPage() {
  const { data: calls, error, loading } = useFetch('/calls');
  const { data: apps } = useFetch('/applications');
  const act = useAction();
  const navigate = useNavigate();
  const [eligibility, setEligibility] = useState({});

  // GET /api/calls/{id}/eligibility and remember the answer for that call.
  const check = async (c) => {
    const r = await act.run(() => api.get(`/calls/${c.callId}/eligibility`));
    if (r) setEligibility({ ...eligibility, [c.callId]: r.data });
  };

  // POST /api/applications {callId} -> new draft, then go to its edit page.
  const apply = async (c) => {
    const r = await act.run(() => api.post('/applications', { callId: c.callId }));
    if (r) navigate(`/applications/${r.data.applicationId}/edit`);
  };

  // How many of my applications are in one of the given statuses.
  const count = (list) => (apps || []).filter((a) => list.includes(a.status)).length;

  return (
    <div>
      <PageHeader title="Open Grant Calls" subtitle="Choose a call and start a seed-grant application" />
      <ErrorBox error={error || act.error} onClose={() => act.setError(null)} />
      <div className="with-aside">
        <div>
          {loading ? (
            <Loading />
          ) : !calls?.length ? (
            <Empty>There are no published grant calls right now.</Empty>
          ) : (
            calls.map((c) => {
              const e = eligibility[c.callId];
              return (
                <div className="card call-card" key={c.callId}>
                  <div className="call-head">
                    <div>
                      <h2>{c.title}</h2>
                      <span className="muted small mono">{c.callId}</span>
                    </div>
                    <div style={{ textAlign: 'right' }}>
                      <StatusBadge status={c.isOpen ? 'OPEN' : 'CLOSED'} />
                      {c.isOpen && <div className="countdown">{daysLeft(c.closeDate)}</div>}
                    </div>
                  </div>
                  {c.description && <p style={{ margin: 0 }}>{c.description}</p>}
                  <div className="call-facts">
                    <Info label="Opens" value={date(c.openDate)} />
                    <Info label="Deadline" value={date(c.closeDate)} />
                    <Info label="Maximum grant" value={money(c.maxGrantAmount)} />
                    <Info label="Maximum duration" value={`${c.maxDurationMonths} months`} />
                  </div>
                  <p className="small" style={{ margin: '0 0 6px' }}>
                    <strong>Eligibility:</strong> {c.eligibilityCriteria || c.eligibleApplicants.replace('_', ' ').toLowerCase()}
                  </p>
                  <p className="small" style={{ margin: 0 }}>
                    <strong>Evaluation criteria:</strong>{' '}
                    {c.evaluationCriteria.map((k) => `${k.name} (${Number(k.weightage)}%)`).join(' · ')}
                  </p>
                  {e && <div className={`alert ${e.open && e.eligible ? 'alert-success' : 'alert-warn'}`} style={{ marginTop: 12 }}>{e.message}</div>}
                  <div className="form-actions" style={{ marginTop: 12 }}>
                    <button className="btn" onClick={() => check(c)}>Check eligibility</button>
                    <button className="btn btn-primary" disabled={!c.isOpen || act.busy} onClick={() => apply(c)}>
                      Start application
                    </button>
                  </div>
                </div>
              );
            })
          )}
        </div>

        <aside className="aside">
          <div className="card">
            <h2>How to apply</h2>
            <ol className="steps">
              <li><span><strong>Check eligibility</strong><span className="muted small">Make sure the call is open to your category.</span></span></li>
              <li><span><strong>Fill in your proposal</strong><span className="muted small">Details, team, budget. Save as a draft any time.</span></span></li>
              <li><span><strong>Upload documents</strong><span className="muted small">The proposal is required. PDF, Word or images up to 10 MB.</span></span></li>
              <li><span><strong>Submit before the deadline</strong><span className="muted small">The checklist shows anything still missing.</span></span></li>
              <li><span><strong>Track your status</strong><span className="muted small">Updates arrive in Notifications.</span></span></li>
            </ol>
          </div>
          <div className="card">
            <h2>Your applications</h2>
            <div className="mini-stats">
              <div><b>{count(['DRAFT'])}</b><span className="muted small">Drafts</span></div>
              <div><b>{count(IN_REVIEW)}</b><span className="muted small">In review</span></div>
              <div><b>{count(['REVISION_REQUESTED'])}</b><span className="muted small">Need revision</span></div>
              <div><b>{count(FUNDED)}</b><span className="muted small">Funded</span></div>
            </div>
            <p style={{ margin: '12px 0 0' }}><Link to="/applications">View my applications →</Link></p>
          </div>
        </aside>
      </div>
    </div>
  );
}

// Text like "12 days left" / "Closes today" for a call's deadline.
function daysLeft(closeDate) {
  const end = new Date(`${closeDate}T23:59:59`);
  const days = Math.ceil((end - new Date()) / 864e5);
  if (days <= 0) return 'Closes today';
  return days === 1 ? '1 day left' : `${days} days left`;
}

// Small label/value pair used on each call card.
function Info({ label, value }) {
  return (
    <div>
      <div className="muted small">{label}</div>
      <div><strong>{value}</strong></div>
    </div>
  );
}
