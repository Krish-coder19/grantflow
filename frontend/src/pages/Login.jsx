/*
 * ======================================================================
 * FILE: Login.jsx
 * Login page (UC-001). E-mail + password form; on success the JWT is stored (AuthContext)
 * and the user is sent back to the page they wanted (location.state.from) or the dashboard.
 * The DEMO list shows one-click buttons that fill in the demo accounts (password Grant@123).
 * ======================================================================
 */
import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { errorOf } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { ErrorBox, Field } from '../components/ui.jsx';

// Demo accounts shown under the form: [label, e-mail].
const DEMO = [
  ['Applicant', 'anita.sharma@lnmiit.ac.in'],
  ['Student applicant', 'student@lnmiit.ac.in'],
  ['Faculty mentor', 'mentor@lnmiit.ac.in'],
  ['Reviewer', 'reviewer1@lnmiit.ac.in'],
  ['Administrator', 'admin@lnmiit.ac.in'],
  ['Finance', 'finance@lnmiit.ac.in'],
  ['Management', 'dean@lnmiit.ac.in'],
];

/** UC-001 Login (FR-001, FR-002). */
// Login page component.
export default function Login() {
  const { user, login } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();

  // Already logged in -> go straight to the dashboard.
  if (user) return <Navigate to="/" replace />;

  // Form submit: calls login(); on error shows the backend's message (FR-002 generic text).
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(email, password);
      navigate(location.state?.from || '/', { replace: true });
    } catch (err) {
      setError(errorOf(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <img src="/lnmiit-logo.png" alt="LNMIIT – The LNM Institute of Information Technology" className="auth-logo" />
        <div className="brand brand-lg">
          <span className="brand-mark">G</span>
          <span>GrantFlow</span>
        </div>
        <p className="muted">Seed Grant Management System</p>
        <form onSubmit={submit} className="stack">
          <ErrorBox error={error} />
          <Field label="E-mail" required>
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoFocus required />
          </Field>
          <Field label="Password" required>
            <input type="text" value={password} onChange={(e) => setPassword(e.target.value)} required />
          </Field>
          <button className="btn btn-primary btn-block" disabled={busy}>
            {busy ? 'Signing in…' : 'Log in'}
          </button>
        </form>
        <p className="muted small center">
          New applicant? <Link to="/register">Create an account</Link>
        </p>
        {/*<p className="muted small center">
          <Link to="/forgot-password">Forgot password?</Link>
        </p>*/}
        <details className="demo-box">
          <summary>Demo accounts (password: Grant@123)</summary>
          <ul>
            {DEMO.map(([label, mail]) => (
              <li key={mail}>
                <button
                  type="button"
                  className="link-btn"
                  onClick={() => {
                    setEmail(mail);
                    setPassword('Grant@123');
                  }}
                >
                  {label}
                </button>
                <span className="muted small"> {mail}</span>
              </li>
            ))}
          </ul>
        </details>
      </div>
    </div>
  );
}
