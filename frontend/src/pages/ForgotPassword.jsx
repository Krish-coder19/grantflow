/*
 * ======================================================================
 * FILE: ForgotPassword.jsx
 * Public "Forgot password?" page. The user enters their e-mail, the contact number they
 * registered with, and a new password. It calls POST /api/auth/reset-password
 * (AuthService.resetPassword); on success it shows a message and a link back to login.
 * ======================================================================
 */
import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorOf } from '../api/client.js';
import { ErrorBox, Field } from '../components/ui.jsx';

// Forgot-password page component; f holds the form fields.
export default function ForgotPassword() {
  const [f, setF] = useState({ email: '', contactNumber: '', newPassword: '', confirm: '' });
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);
  // Returns an onChange handler that updates one field of the form state.
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  // Checks the two passwords match, then sends the reset request.
  const submit = async (e) => {
    e.preventDefault();
    setError(null);
    if (f.newPassword !== f.confirm) {
      setError('The two passwords do not match.');
      return;
    }
    setBusy(true);
    try {
      await api.post('/auth/reset-password', {
        email: f.email, contactNumber: f.contactNumber, newPassword: f.newPassword,
      });
      setDone(true);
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
        <h1>Reset password</h1>
        {done ? (
          <p className="center">Your password has been changed. <Link to="/login">Log in</Link> with the new password.</p>
        ) : (
          <form onSubmit={submit} className="stack">
            <p className="muted small">Enter your e-mail and the contact number you registered with.</p>
            <ErrorBox error={error} />
            <Field label="E-mail" required>
              <input type="email" value={f.email} onChange={set('email')} autoFocus required />
            </Field>
            <Field label="Registered contact number" required>
              <input value={f.contactNumber} onChange={set('contactNumber')} required />
            </Field>
            <Field label="New password" hint="At least 8 characters" required>
              <input type="password" value={f.newPassword} onChange={set('newPassword')} minLength={8} required />
            </Field>
            <Field label="Confirm new password" required>
              <input type="password" value={f.confirm} onChange={set('confirm')} minLength={8} required />
            </Field>
            <button className="btn btn-primary btn-block" disabled={busy}>{busy ? 'Saving…' : 'Reset password'}</button>
          </form>
        )}
        <p className="muted small center"><Link to="/login">Back to login</Link></p>
      </div>
    </div>
  );
}
