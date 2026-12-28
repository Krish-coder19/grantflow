/*
 * ======================================================================
 * FILE: Register.jsx
 * Self-registration page. Always creates an APPLICANT account (faculty, student or
 * researcher); other roles are created by the admin. After registering the user is logged
 * in automatically and sent to the dashboard.
 * ======================================================================
 */
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { errorOf } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { ErrorBox, Field } from '../components/ui.jsx';

/** Applicant self-registration (A1 scope: user registration). Other roles are created by the administrator. */
// Registration page component; f holds all form fields.
export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [f, setF] = useState({
    name: '', email: '', password: '', contactNumber: '', category: 'FACULTY',
    employeeId: '', rollNo: '', department: '', designation: '', researchArea: '',
  });
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  // Returns an onChange handler that updates one field of the form state.
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  // Sends the form to POST /api/auth/register via AuthContext.register().
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await register(f);
      navigate('/');
    } catch (err) {
      setError(errorOf(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card auth-card-wide">
        <img src="/lnmiit-logo.png" alt="LNMIIT – The LNM Institute of Information Technology" className="auth-logo" />
        <h1>Create applicant account</h1>
        <p className="muted">Reviewers, mentors, finance and administrators get their accounts from the grant office.</p>
        <form onSubmit={submit} className="stack">
          <ErrorBox error={error} />
          <div className="grid-2">
              <Field label="Full name" required><input value={f.name} onChange={set('name')} required /></Field>
            <Field label="E-mail" required><input type="email" value={f.email} onChange={set('email')} required
                pattern=".+@lnmiit\.ac\.in" title="Use your @lnmiit.ac.in e-mail address" placeholder="name@lnmiit.ac.in" /></Field>
            <Field label="Password" hint="At least 8 characters" required>
              <input type="password" value={f.password} onChange={set('password')} minLength={8} required />
            </Field>
            <Field label="Contact number" hint="Needed to reset a forgotten password" required>
              <input value={f.contactNumber} onChange={set('contactNumber')} required />
            </Field>
            <Field label="I am a" required>
              <select value={f.category} onChange={set('category')}>
                <option value="FACULTY">Faculty member</option>
                <option value="STUDENT">Student</option>
                <option value="RESEARCHER">Researcher / Scholar</option>
              </select>
            </Field>
            {f.category === 'STUDENT' ? (
              <Field label="Roll number"><input value={f.rollNo} onChange={set('rollNo')} /></Field>
            ) : (
              <Field label="Employee ID"><input value={f.employeeId} onChange={set('employeeId')} /></Field>
            )}
            <Field label="Department"><input value={f.department} onChange={set('department')} /></Field>
            <Field label="Designation"><input value={f.designation} onChange={set('designation')} /></Field>
            <Field label="Research area"><input value={f.researchArea} onChange={set('researchArea')} /></Field>
          </div>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Creating…' : 'Create account'}</button>
        </form>
        <p className="muted small center">Already registered? <Link to="/login">Log in</Link></p>
      </div>
    </div>
  );
}
