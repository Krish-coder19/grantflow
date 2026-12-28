/*
 * ======================================================================
 * FILE: Dashboard.jsx
 * Home page "/" - shows a different dashboard for each role:
 * ApplicantHome (my applications + open calls), MentorHome (proposals to endorse),
 * ReviewerHome (pending / accepted reviews), FinanceHome (awaiting allocation + pools),
 * StaffHome (admin & management: FR-047 numbers from GET /api/reports/dashboard; the admin
 * also gets a "Send deadline reminders now" button).
 * ======================================================================
 */
import { Link } from 'react-router-dom';
import api from '../api/client.js';
import { useAction, useFetch } from '../api/hooks.js';
import { ROLE_LABELS, useAuth } from '../auth/AuthContext.jsx';
import { date, Empty, ErrorBox, Loading, money, PageHeader, Stat, StatusBadge, SuccessBox } from '../components/ui.jsx';

/** Role home pages; the administrator / management view is the FR-047 dashboard (US-014). */
// Picks the home component for the logged-in role.
export default function Dashboard() {
  const { user } = useAuth();
  const body = {
    APPLICANT: <ApplicantHome />, MENTOR: <MentorHome />, REVIEWER: <ReviewerHome />,
    ADMIN: <StaffHome admin />, MANAGEMENT: <StaffHome />, FINANCE: <FinanceHome />,
  }[user.role];
  return (
    <div>
      <PageHeader title={`Welcome, ${user.name}`} subtitle={ROLE_LABELS[user.role]} />
      {body}
    </div>
  );
}

// Small table of applications used by several dashboards.
function AppTable({ rows, empty, showApplicant }) {
  if (!rows?.length) return <Empty>{empty}</Empty>;
  return (
    <div className="card table-wrap">
      <table className="table">
        <thead><tr><th>ID</th><th>Title</th>{showApplicant && <th>Applicant</th>}<th className="num">Requested</th><th>Status</th></tr></thead>
        <tbody>
          {rows.map((a) => (
            <tr key={a.applicationId}>
              <td className="mono"><Link to={`/applications/${a.applicationId}`}>{a.applicationId}</Link></td>
              <td>{a.title || 'Untitled draft'}</td>{showApplicant && <td>{a.applicantName}</td>}
              <td className="num">{money(a.requestedAmount)}</td><td><StatusBadge status={a.status} /></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

// Applicant dashboard: counts per stage, recent applications and open calls.
function ApplicantHome() {
  const { data: apps } = useFetch('/applications');
  const { data: calls } = useFetch('/calls');
  if (!apps || !calls) return <Loading />;
  // Number of my applications in any of the given statuses.
  const count = (...s) => apps.filter((a) => s.includes(a.status)).length;
  const open = calls.filter((c) => c.isOpen);
  return (
    <>
      <div className="grid-4">
        <Stat label="Drafts" value={count('DRAFT')} />
        <Stat label="In review" value={count('SUBMITTED', 'UNDER_REVIEW', 'RESUBMITTED')} />
        <Stat label="Need your action" value={count('REVISION_REQUESTED')} hint="Revision requested" />
        <Stat label="Funded" value={count('FUND_ALLOCATED', 'IN_PROGRESS', 'CLOSED')} />
      </div>
      <h3 style={{ marginTop: 20 }}>Open calls</h3>
      {open.length === 0 ? <Empty>No calls are open right now.</Empty> : (
        <div className="card">
          {open.map((c) => <p key={c.callId}><strong>{c.title}</strong> · deadline {date(c.closeDate)} · up to {money(c.maxGrantAmount)} · <Link to="/calls">Apply</Link></p>)}
        </div>
      )}
      <h3>My applications</h3>
      <AppTable rows={apps.slice(0, 8)} empty="You have no applications yet." />
    </>
  );
}

// Mentor dashboard: applications waiting for the mentor's endorsement.
function MentorHome() {
  const { data } = useFetch('/applications');
  if (!data) return <Loading />;
  const waiting = data.filter((a) => ['SUBMITTED', 'UNDER_REVIEW', 'RESUBMITTED'].includes(a.status));
  return (
    <>
      <div className="grid-4"><Stat label="Awaiting your endorsement / comments" value={waiting.length} /><Stat label="Mentored proposals" value={data.length} /></div>
      <h3 style={{ marginTop: 20 }}>Proposals before a decision</h3>
      <AppTable rows={waiting} empty="Nothing waiting for you." showApplicant />
    </>
  );
}

// Reviewer dashboard: assignments waiting to be accepted and reviews in progress.
function ReviewerHome() {
  const { data } = useFetch('/assignments');
  if (!data) return <Loading />;
  const pending = data.filter((a) => a.status === 'PENDING');
  const accepted = data.filter((a) => a.status === 'ACCEPTED');
  return (
    <>
      <div className="grid-4">
        <Stat label="New assignments" value={pending.length} />
        <Stat label="In progress" value={accepted.length} />
        <Stat label="Overdue" value={data.filter((a) => a.overdue).length} />
        <Stat label="Completed" value={data.filter((a) => a.status === 'COMPLETED').length} />
      </div>
      <p style={{ marginTop: 16 }}><Link className="btn btn-primary" to="/assignments">Go to my assignments</Link></p>
    </>
  );
}

// Finance dashboard: approved applications awaiting funds and the pool balances.
function FinanceHome() {
  const { data: awaiting } = useFetch('/allocations/awaiting');
  const { data: pools } = useFetch('/fund-pools');
  if (!awaiting || !pools) return <Loading />;
  return (
    <>
      <div className="grid-4">
        <Stat label="Awaiting allocation" value={awaiting.length} />
        {pools.slice(0, 3).map((p) => <Stat key={p.poolId} label={`${p.name} – available`} value={money(p.availableBalance)} />)}
      </div>
      <p style={{ marginTop: 16 }}><Link className="btn btn-primary" to="/finance/allocate">Allocate funds</Link></p>
    </>
  );
}

// Admin / management dashboard with all key figures (FR-047).
function StaffHome({ admin }) {
  const { data: d, error, reload } = useFetch('/reports/dashboard');
  const act = useAction();
  if (error) return <ErrorBox error={error} />;
  if (!d) return <Loading />;
  // Admin only: runs the deadline reminder job now and shows how many were sent.
  const runReminders = async () => {
    const r = await act.run(() => api.post('/reports/reminders/run'));
    if (r) act.setOk(`${r.data.sent} deadline reminder(s) sent.`);
    reload();
  };
  return (
    <>
      <SuccessBox message={act.ok} onClose={() => act.setOk('')} />
      <ErrorBox error={act.error} />
      <div className="grid-4">
        <Stat label="Applications" value={d.totalApplications} />
        <Stat label="Awaiting reviewer assignment" value={d.awaitingAssignment} />
        <Stat label="Under review" value={d.underReview} hint={`${d.pendingReviews} reviews pending, ${d.overdueReviews} overdue`} />
        <Stat label="Ready for decision" value={d.reviewsCompleteAwaitingDecision} />
        <Stat label="Approved / rejected" value={`${d.approved} / ${d.rejected}`} hint={d.approvalRate != null ? `${d.approvalRate}% approval rate` : undefined} />
        <Stat label="Approved amount" value={money(d.totalApprovedAmount)} />
        <Stat label="Released / utilized" value={money(d.totalReleased)} hint={`${money(d.totalUtilized)} utilized`} />
        <Stat label="Active / closed grants" value={`${d.activeGrants} / ${d.closedGrants}`} hint={`Pool balance ${money(d.poolBalance)}`} />
      </div>
      <div className="grid-2 align-start" style={{ marginTop: 16 }}>
        <div className="card">
          <h2>Applications by status</h2>
          <table className="table"><tbody>
            {Object.entries(d.byStatus).map(([k, v]) => <tr key={k}><td><StatusBadge status={k} /></td><td className="num">{v}</td></tr>)}
            {Object.keys(d.byStatus).length === 0 && <tr><td className="muted">No submitted applications yet.</td></tr>}
          </tbody></table>
        </div>
        <div>
          {admin && (
            <div className="card">
              <h2>Deadline reminders</h2>
              <p className="muted small">Reminders run automatically every morning (FR-041). You can also send them now.</p>
              <button className="btn" onClick={runReminders} disabled={act.busy}>Send reminders now</button>
            </div>
          )}
          <div className="card">
            <h2>Quick links</h2>
            <p><Link to="/applications">All applications</Link> · <Link to="/reports">Reports</Link>{admin && <> · <Link to="/admin/calls">Grant calls</Link></>}</p>
          </div>
        </div>
      </div>
      <h3>Recent submissions</h3>
      <AppTable rows={d.recentSubmissions} empty="No submissions yet." showApplicant />
    </>
  );
}
