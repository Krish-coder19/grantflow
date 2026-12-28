/*
 * ======================================================================
 * FILE: ReportsPage.jsx
 * Reports page (FR-043 to FR-046) with one tab per report: Applications, Reviewer
 * activity, Fund utilization, Project progress. The URL /reports/:tab selects the tab;
 * TABS also says which roles may see each tab. Every table can be exported as CSV.
 * ======================================================================
 */
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { downloadCsv } from '../../api/csv.js';
import { useFetch } from '../../api/hooks.js';
import { useAuth } from '../../auth/AuthContext.jsx';
import { date, ErrorBox, Loading, money, PageHeader, Stat, StatusBadge } from '../../components/ui.jsx';

// [tab id, label, allowed roles] for each report tab.
const TABS = [
  ['applications', 'Applications', ['ADMIN', 'MANAGEMENT']],
  ['reviews', 'Reviewer activity', ['ADMIN', 'MANAGEMENT']],
  ['funds', 'Fund utilization', ['ADMIN', 'MANAGEMENT', 'FINANCE']],
  ['progress', 'Project progress', ['ADMIN', 'MANAGEMENT']],
];

/** FR-043..046 reports with CSV export (BR-012: authorised users only). */
// Reports page component: shows the tabs the user's role is allowed to see.
export default function ReportsPage() {
  const { tab = 'applications' } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const tabs = TABS.filter(([, , roles]) => roles.includes(user.role));
  return (
    <div>
      <PageHeader title="Reports" subtitle="Monitoring of applications, reviews, funds and project progress" />
      {tabs.length > 1 && (
        <div className="tabs">
          {tabs.map(([k, label]) => <button key={k} className={`tab ${tab === k ? 'active' : ''}`} onClick={() => navigate(`/reports/${k}`)}>{label}</button>)}
        </div>
      )}
      {tab === 'applications' && <ApplicationsReport />}
      {tab === 'reviews' && <ReviewsReport />}
      {tab === 'funds' && <FundsReport />}
      {tab === 'progress' && <ProgressReport />}
    </div>
  );
}

// FR-043: applications with filters (status, department) and counts per status / call / department.
function ApplicationsReport() {
  const [filters, setFilters] = useState({ status: '', department: '' });
  const params = Object.fromEntries(Object.entries(filters).filter(([, v]) => v));
  const { data, error } = useFetch('/reports/applications', params);
  if (error) return <ErrorBox error={error} />;
  if (!data) return <Loading />;
  return (
    <>
      <div className="toolbar">
        <select value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
          <option value="">All statuses</option>
          {Object.keys(data.byStatus).concat(filters.status && !data.byStatus[filters.status] ? [filters.status] : [])
            .map((s) => <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>)}
        </select>
        <input placeholder="Department" value={filters.department} onChange={(e) => setFilters({ ...filters, department: e.target.value })} />
        <button className="btn" onClick={() => downloadCsv('applications-report.csv', data.rows)}>Export CSV</button>
      </div>
      <div className="grid-4">
        <Stat label="Applications" value={data.total} />
        <Stat label="Total requested" value={money(data.totalRequested)} />
      </div>
      <div className="grid-3 align-start" style={{ marginTop: 16 }}>
        <CountTable title="By status" map={data.byStatus} badge />
        <CountTable title="By grant call" map={data.byCall} />
        <CountTable title="By department" map={data.byDepartment} />
      </div>
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>ID</th><th>Title</th><th>Applicant</th><th>Department</th><th>Call</th><th className="num">Requested</th><th>Submitted</th><th>Status</th></tr></thead>
          <tbody>
            {data.rows.map((a) => (
              <tr key={a.applicationId}>
                <td className="mono"><Link to={`/applications/${a.applicationId}`}>{a.applicationId}</Link></td><td>{a.title}</td>
                <td>{a.applicantName}</td><td>{a.department || '—'}</td><td>{a.callTitle}</td>
                <td className="num">{money(a.requestedAmount)}</td><td>{date(a.submissionDate)}</td><td><StatusBadge status={a.status} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

// Small two-column table "name -> count" used in the applications report.
function CountTable({ title, map, badge }) {
  return (
    <div className="card">
      <h2>{title}</h2>
      <table className="table">
        <tbody>
          {Object.keys(map).length === 0 && <tr><td className="muted">No data</td></tr>}
          {Object.entries(map).map(([k, v]) => <tr key={k}><td>{badge ? <StatusBadge status={k} /> : k}</td><td className="num">{v}</td></tr>)}
        </tbody>
      </table>
    </div>
  );
}

// FR-044: reviewer workload and average scores.
function ReviewsReport() {
  const { data, error } = useFetch('/reports/reviews');
  if (error) return <ErrorBox error={error} />;
  if (!data) return <Loading />;
  const rows = data.map((r) => ({ ...r, recommendations: Object.entries(r.recommendations).map(([k, v]) => `${k}:${v}`).join(' ') }));
  return (
    <>
      <div className="toolbar"><button className="btn" onClick={() => downloadCsv('review-report.csv', rows)}>Export CSV</button></div>
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>Reviewer</th><th className="num">Assigned</th><th className="num">Pending</th><th className="num">Accepted</th><th className="num">Completed</th><th className="num">Declined</th><th className="num">Overdue</th><th className="num">Avg score</th><th>Recommendations</th></tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.reviewerId}>
                <td>{r.reviewerName}</td><td className="num">{r.assigned}</td><td className="num">{r.pending}</td><td className="num">{r.accepted}</td>
                <td className="num">{r.completed}</td><td className="num">{r.declined}</td><td className="num">{r.overdue}</td>
                <td className="num">{r.averageScore != null ? `${Number(r.averageScore)}%` : '—'}</td><td className="small">{r.recommendations || '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

// FR-045: money per grant (approved / allocated / released / utilized) and pool balances.
function FundsReport() {
  const { data, error } = useFetch('/reports/funds');
  if (error) return <ErrorBox error={error} />;
  if (!data) return <Loading />;
  return (
    <>
      <div className="toolbar"><button className="btn" onClick={() => downloadCsv('fund-utilization-report.csv', data.rows)}>Export CSV</button></div>
      <div className="grid-4">
        <Stat label="Allocated" value={money(data.totalAllocated)} />
        <Stat label="Released" value={money(data.totalReleased)} />
        <Stat label="Utilized" value={money(data.totalUtilized)} />
        <Stat label="Pool balance" value={money(data.pools.reduce((s, p) => s + Number(p.availableBalance), 0))} />
      </div>
      <div className="card table-wrap" style={{ marginTop: 16 }}>
        <table className="table">
          <thead><tr><th>Pool</th><th>Fiscal year</th><th className="num">Total</th><th className="num">Allocated</th><th className="num">Available</th></tr></thead>
          <tbody>{data.pools.map((p) => <tr key={p.poolId}><td>{p.name}</td><td>{p.fiscalYear}</td><td className="num">{money(p.totalAmount)}</td><td className="num">{money(p.allocatedAmount)}</td><td className="num">{money(p.availableBalance)}</td></tr>)}</tbody>
        </table>
      </div>
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>Application</th><th>Applicant</th><th>Pool</th><th>Status</th><th className="num">Approved</th><th className="num">Allocated</th><th className="num">Released</th><th className="num">Utilized</th><th className="num">Unspent released</th></tr></thead>
          <tbody>
            {data.rows.length === 0 && <tr><td colSpan={9} className="muted">No allocations yet.</td></tr>}
            {data.rows.map((r) => (
              <tr key={r.allocationId}>
                <td>{r.applicationId}<div className="muted small">{r.title}</div></td><td>{r.applicantName}</td><td>{r.poolName}</td><td><StatusBadge status={r.status} /></td>
                <td className="num">{money(r.approved)}</td><td className="num">{money(r.allocated)}</td><td className="num">{money(r.released)}</td>
                <td className="num">{money(r.utilized)}</td><td className="num">{money(r.balance)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

// FR-046: progress of each funded project (milestones, updates, final report).
function ProgressReport() {
  const { data, error } = useFetch('/reports/progress');
  if (error) return <ErrorBox error={error} />;
  if (!data) return <Loading />;
  return (
    <>
      <div className="toolbar"><button className="btn" onClick={() => downloadCsv('progress-summary.csv', data)}>Export CSV</button></div>
      <div className="card table-wrap">
        <table className="table">
          <thead><tr><th>Application</th><th>Applicant</th><th>Status</th><th className="num">Milestones</th><th className="num">Updates</th><th>Last update</th><th>Final report</th><th className="num">Released</th><th className="num">Utilized</th></tr></thead>
          <tbody>
            {data.length === 0 && <tr><td colSpan={9} className="muted">No funded projects yet.</td></tr>}
            {data.map((r) => (
              <tr key={r.applicationId}>
                <td><Link to={`/applications/${r.applicationId}`}>{r.applicationId}</Link><div className="muted small">{r.title}</div></td>
                <td>{r.applicantName}</td><td><StatusBadge status={r.status} /></td>
                <td className="num">{r.milestonesAchieved} / {r.milestonesTotal}</td><td className="num">{r.updates}</td><td>{date(r.lastUpdate)}</td>
                <td>{r.finalReport ? <StatusBadge status={r.finalReport} /> : '—'}</td>
                <td className="num">{money(r.released)}</td><td className="num">{money(r.utilized)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
