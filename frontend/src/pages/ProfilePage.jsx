/*
 * ======================================================================
 * FILE: ProfilePage.jsx
 * "My Profile" page for every role: edit name and contact number, and optionally change
 * the password (current password required). Calls PUT /api/auth/me.
 * ======================================================================
 */
import { useState } from 'react';
import api, { errorOf } from '../api/client.js';
import { ROLE_LABELS, useAuth } from '../auth/AuthContext.jsx';
import { ErrorBox, Field, PageHeader, SuccessBox } from '../components/ui.jsx';

/** User.updateProfile() and password change. */
// Profile page component.
export default function ProfilePage() {
  const { user, setUser } = useAuth();
  const [f, setF] = useState({ name: user.name, contactNumber: user.contactNumber || '', currentPassword: '', newPassword: '' });
  const [error, setError] = useState(null);
  const [ok, setOk] = useState('');
  // onChange handler for one form field.
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  // Saves the profile; empty password fields are sent as null (= no password change).
  const save = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      const body = { ...f, newPassword: f.newPassword || null, currentPassword: f.currentPassword || null };
      const { data } = await api.put('/auth/me', body);
      setUser(data);
      setF({ ...f, currentPassword: '', newPassword: '' });
      setOk('Profile updated.');
    } catch (err) {
      setError(errorOf(err));
    }
  };

  return (
    <div>
      <PageHeader title="My Profile" subtitle={`${ROLE_LABELS[user.role]} · ${user.userId}`} />
      <div className="grid-2 align-start">
        <form className="card stack" onSubmit={save}>
          <ErrorBox error={error} />
          <SuccessBox message={ok} onClose={() => setOk('')} />
          <Field label="Name" required><input value={f.name} onChange={set('name')} required /></Field>
          <Field label="E-mail"><input value={user.email} disabled /></Field>
          <Field label="Contact number"><input value={f.contactNumber} onChange={set('contactNumber')} /></Field>
          <h3>Change password</h3>
          <Field label="Current password"><input type="password" value={f.currentPassword} onChange={set('currentPassword')} /></Field>
          <Field label="New password" hint="Leave empty to keep the current password">
            <input type="password" value={f.newPassword} onChange={set('newPassword')} minLength={8} />
          </Field>
          <div><button className="btn btn-primary">Save</button></div>
        </form>
        <div className="card">
          <h3>Role details</h3>
          <dl className="dl">
            {Object.entries(user.profile || {}).map(([k, v]) => (
              <div key={k}>
                <dt>{k.replace(/([A-Z])/g, ' $1').toLowerCase()}</dt>
                <dd>{Array.isArray(v) ? v.join(', ') : v ?? '—'}</dd>
              </div>
            ))}
          </dl>
          <p className="muted small">Role details are maintained by the grant office.</p>
        </div>
      </div>
    </div>
  );
}
