/*
 * ======================================================================
 * FILE: App.jsx
 * The route table of the single-page app: which URL shows which page.
 * - /login, /register and /forgot-password are public.
 * - Every other route is inside <RequireAuth><Layout/></RequireAuth>: you must be logged in,
 *   and Layout draws the sidebar + top bar around the page (<Outlet/>).
 * - only(roles, page) additionally restricts a page to some roles (FR-005). This is only
 *   for the UI; the backend checks the same rules again with @PreAuthorize.
 * To add a new page: create it in pages/, import it here, add a <Route>, and add a
 * sidebar link in components/nav.js.
 * ======================================================================
 */
import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout.jsx';
import RequireAuth from './components/RequireAuth.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import ForgotPassword from './pages/ForgotPassword.jsx';
import Dashboard from './pages/Dashboard.jsx';
import NotificationsPage from './pages/NotificationsPage.jsx';
import ProfilePage from './pages/ProfilePage.jsx';
import GrantCallsPage from './pages/applicant/GrantCallsPage.jsx';
import ApplicationEditPage from './pages/applicant/ApplicationEditPage.jsx';
import ApplicationsListPage from './pages/application/ApplicationsListPage.jsx';
import ApplicationDetailPage from './pages/application/ApplicationDetailPage.jsx';
import AssignmentsPage from './pages/reviewer/AssignmentsPage.jsx';
import ReviewFormPage from './pages/reviewer/ReviewFormPage.jsx';
import UsersPage from './pages/admin/UsersPage.jsx';
import ManageCallsPage from './pages/admin/ManageCallsPage.jsx';
import AuditPage from './pages/admin/AuditPage.jsx';
import AllocateFundsPage from './pages/finance/AllocateFundsPage.jsx';
import AllocationsPage from './pages/finance/AllocationsPage.jsx';
import AllocationDetailPage from './pages/finance/AllocationDetailPage.jsx';
import FundPoolsPage from './pages/finance/FundPoolsPage.jsx';
import ReportsPage from './pages/reports/ReportsPage.jsx';

// Helper: wraps a page so only the listed roles can open it.
const only = (roles, el) => <RequireAuth roles={roles}>{el}</RequireAuth>;

// Returns all routes. Unknown URLs (path "*") redirect to the dashboard "/".
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route element={<RequireAuth><Layout /></RequireAuth>}>
        <Route index element={<Dashboard />} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route path="profile" element={<ProfilePage />} />

        <Route path="calls" element={only(['APPLICANT'], <GrantCallsPage />)} />
        <Route path="applications" element={<ApplicationsListPage />} />
        <Route path="applications/:id" element={<ApplicationDetailPage />} />
        <Route path="applications/:id/edit" element={only(['APPLICANT'], <ApplicationEditPage />)} />

        <Route path="assignments" element={only(['REVIEWER'], <AssignmentsPage />)} />
        <Route path="assignments/:id" element={only(['REVIEWER', 'ADMIN', 'MANAGEMENT'], <ReviewFormPage />)} />

        <Route path="admin/users" element={only(['ADMIN'], <UsersPage />)} />
        <Route path="admin/calls" element={only(['ADMIN'], <ManageCallsPage />)} />
        <Route path="admin/audit" element={only(['ADMIN', 'MANAGEMENT'], <AuditPage />)} />

        <Route path="finance/allocate" element={only(['FINANCE'], <AllocateFundsPage />)} />
        <Route path="finance/allocations" element={only(['FINANCE', 'ADMIN', 'MANAGEMENT'], <AllocationsPage />)} />
        <Route path="finance/allocations/:id" element={only(['FINANCE', 'ADMIN', 'MANAGEMENT'], <AllocationDetailPage />)} />
        <Route path="finance/pools" element={only(['FINANCE', 'ADMIN', 'MANAGEMENT'], <FundPoolsPage />)} />

        <Route path="reports" element={only(['ADMIN', 'MANAGEMENT'], <ReportsPage />)} />
        <Route path="reports/:tab" element={only(['ADMIN', 'MANAGEMENT', 'FINANCE'], <ReportsPage />)} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
