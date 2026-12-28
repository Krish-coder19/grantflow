/*
 * ======================================================================
 * FILE: RequireAuth.jsx
 * Route guard component. Shows a loading spinner while the user is being loaded,
 * redirects to /login if nobody is logged in, and shows "no permission" if the user's
 * role is not in the allowed list. (UI only - the backend enforces the real security.)
 * ======================================================================
 */
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext.jsx';
import { Loading } from './ui.jsx';

/** Route guard: needs a logged-in user, optionally one of the given roles (FR-005). */
// roles = optional list of allowed roles; children = the page to protect.
export default function RequireAuth({ roles, children }) {
  const { user, loading } = useAuth();
  const location = useLocation();
  if (loading) return <Loading />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (roles && !roles.includes(user.role)) {
    return (
      <div className="content">
        <div className="alert alert-error">You do not have permission to view this page.</div>
      </div>
    );
  }
  return children;
}
