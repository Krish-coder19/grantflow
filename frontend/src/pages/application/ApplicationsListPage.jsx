/*
 * ======================================================================
 * FILE: ApplicationsListPage.jsx
 * Role-aware list of applications (/applications). The backend decides which rows each
 * role sees (own / mentored / assigned / all / funded); this page shows them with a status
 * filter. Clicking a row opens the detail page, or the edit form for the applicant's drafts.
 * ======================================================================
 */
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useFetch } from '../../api/hooks.js';
import { useAuth } from '../../auth/AuthContext.jsx';
import { date, Empty, ErrorBox, Loading, money, PageHeader, StatusBadge } from '../../components/ui.jsx';

// Options of the status filter drop-down.
const STATUSES = ['SUBMITTED', 'UNDER_REVIEW', 'REVISION_REQUESTED', 'RESUBMITTED', 'APPROVED', 'REJECTED',
  'FUND_ALLOCATED', 'IN_PROGRESS', 'CLOSED', 'WITHDRAWN'];

// Page title and subtitle for each role.
const TITLES = {
  APPLICANT: ['My Applications', 'Track the status of your seed-grant applications (FR-005, US-009)'],
  MENTOR: ['Mentored Proposals', 'Applications that list you as faculty mentor (FR-013)'],
  REVIEWER: ['Assigned Applications', 'Applications assigned to you for review'],
  ADMIN: ['Applications', 'All submitted applications'],
  MANAGEMENT: ['Applications', 'All submitted applications'],
  FINANCE: ['Funded Applications', 'Approved and funded applications'],
};

/** Role-aware list of applications. */
// List page component.
export default function ApplicationsListPage() {
  const { user } = useAuth();
  const [status, setStatus] = useState('');
  const { data, error, loading } = useFetch('/applications', status ? { status } : undefined);
  const navigate = useNavigate();
  const [title, subtitle] = TITLES[user.role];
  const staff = user.role === 'ADMIN' || user.role === 'MANAGEMENT';

  return (
    <div>
      <PageHeader
        title={title}
        subtitle={subtitle}
        actions={user.role === 'APPLICANT' && <Link className="btn btn-primary" to="/calls">+ New application</Link>}
      />
      <ErrorBox error={error} />
      {staff && (
        <div className="toolbar">
          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>)}
          </select>
        </div>
      )}
      {loading ? (
        <Loading />
      ) : !data?.length ? (
        <Empty>{user.role === 'APPLICANT' ? 'You have no applications yet. Start one from Grant Calls.' : 'No applications to show.'}</Empty>
      ) : (
        <div className="card table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th><th>Title</th>{user.role !== 'APPLICANT' && <th>Applicant</th>}<th>Grant call</th>
                <th className="num">Requested</th><th>Submitted</th><th>Status</th>
              </tr>
            </thead>
            <tbody>
              {data.map((a) => (
                <tr key={a.applicationId} className="clickable"
                    onClick={() => navigate(a.status === 'DRAFT' && user.role === 'APPLICANT'
                      ? `/applications/${a.applicationId}/edit` : `/applications/${a.applicationId}`)}>
                  <td className="mono">{a.applicationId}</td>
                  <td>{a.title || <span className="muted">Untitled draft</span>}</td>
                  {user.role !== 'APPLICANT' && <td>{a.applicantName}</td>}
                  <td>{a.callTitle}</td>
                  <td className="num">{money(a.requestedAmount)}</td>
                  <td>{date(a.submissionDate)}</td>
                  <td><StatusBadge status={a.status} />{a.reviewRound > 1 && <span className="muted small"> · round {a.reviewRound}</span>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
