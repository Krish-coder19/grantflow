/*
 * ======================================================================
 * FILE: UsersPage.jsx
 * Admin "Manage Users" page (UC-002, FR-004): list users (optional role filter), create a
 * user of any role, edit details / role / password, and activate or deactivate accounts.
 * UserForm shows extra fields depending on the chosen role.
 * ======================================================================
 */
import { useEffect, useState } from 'react';
import api, { errorOf } from '../../api/client.js';
import { ROLE_LABELS } from '../../auth/AuthContext.jsx';
import { date, Empty, ErrorBox, Field, Loading, Modal, PageHeader, StatusBadge, SuccessBox } from '../../components/ui.jsx';

// All role codes (from ROLE_LABELS).
const ROLES = Object.keys(ROLE_LABELS);

// Empty form values for a new user (fields of every role).
const blank = {
  name: '', email: '', password: '', role: 'APPLICANT', contactNumber: '', isActive: true,
  category: 'FACULTY', employeeId: '', rollNo: '', researchArea: '', department: '', designation: '',
  expertiseAreas: '', institution: '', maxActiveReviews: 5, adminId: '', office: '',
  officerId: '', section: '', facultyId: '', managementId: '',
};

/** UC-002 Manage Users and FR-004 Role Assignment. */
// Users page component; editing = null (no pop-up), 'new' or the user being edited.
export default function UsersPage() {
  const [users, setUsers] = useState(null);
  const [roleFilter, setRoleFilter] = useState('');
  const [editing, setEditing] = useState(null); // null | 'new' | user
  const [error, setError] = useState(null);
  const [ok, setOk] = useState('');

  // GET /api/users with the role filter.
  const load = () =>
    api
      .get('/users', { params: roleFilter ? { role: roleFilter } : {} })
      .then((r) => setUsers(r.data))
      .catch((e) => setError(errorOf(e)));

  // Reload whenever the role filter changes.
  useEffect(() => {
    load();
  }, [roleFilter]);

  // POST /api/users/{id}/activate or /deactivate.
  const toggleActive = async (u) => {
    setError(null);
    try {
      await api.post(`/users/${u.userId}/${u.isActive ? 'deactivate' : 'activate'}`);
      setOk(`${u.name} ${u.isActive ? 'deactivated' : 'activated'}.`);
      load();
    } catch (e) {
      setError(errorOf(e));
    }
  };

  return (
    <div>
      <PageHeader
        title="Manage Users"
        subtitle="Create accounts and assign roles"
        actions={<button className="btn btn-primary" onClick={() => setEditing('new')}>+ New user</button>}
      />
      <ErrorBox error={error} onClose={() => setError(null)} />
      <SuccessBox message={ok} onClose={() => setOk('')} />
      <div className="toolbar">
        <select value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)}>
          <option value="">All roles</option>
          {ROLES.map((r) => (
            <option key={r} value={r}>{ROLE_LABELS[r]}</option>
          ))}
        </select>
      </div>
      {!users ? (
        <Loading />
      ) : users.length === 0 ? (
        <Empty>No users found.</Empty>
      ) : (
        <div className="card table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th><th>Name</th><th>E-mail</th><th>Role</th><th>Status</th><th>Created</th><th />
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.userId}>
                  <td className="mono">{u.userId}</td>
                  <td>{u.name}</td>
                  <td>{u.email}</td>
                  <td>{ROLE_LABELS[u.role]}</td>
                  <td><StatusBadge status={u.isActive ? 'ACTIVE' : 'INACTIVE'} /></td>
                  <td>{date(u.createdAt)}</td>
                  <td className="row-actions">
                    <button className="btn btn-sm" onClick={() => setEditing(u)}>Edit</button>
                    <button className="btn btn-sm btn-ghost" onClick={() => toggleActive(u)}>
                      {u.isActive ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <UserForm
          user={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(msg) => {
            setEditing(null);
            setOk(msg);
            load();
          }}
        />
      )}
    </div>
  );
}

// Pop-up form to create or edit a user.
function UserForm({ user, onClose, onSaved }) {
  const [f, setF] = useState(() =>
    user
      ? {
          ...blank,
          ...user.profile,
          name: user.name,
          email: user.email,
          role: user.role,
          contactNumber: user.contactNumber || '',
          isActive: user.isActive,
          password: '',
          expertiseAreas: (user.profile?.expertiseAreas || []).join(', '),
        }
      : blank
  );
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  // onChange handler (checkboxes use checked, other inputs use value).
  const set = (k) => (e) => setF({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  // POST (new) or PUT (edit); expertise areas typed as "a, b, c" become a list.
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    const body = {
      ...f,
      password: f.password || null,
      maxActiveReviews: f.maxActiveReviews ? Number(f.maxActiveReviews) : null,
      expertiseAreas: String(f.expertiseAreas || '').split(',').map((s) => s.trim()).filter(Boolean),
    };
    try {
      if (user) await api.put(`/users/${user.userId}`, body);
      else await api.post('/users', body);
      onSaved(user ? 'User updated.' : 'User created.');
    } catch (err) {
      setError(errorOf(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal title={user ? `Edit ${user.name}` : 'New user'} onClose={onClose} wide>
      <form onSubmit={submit} className="stack">
        <ErrorBox error={error} />
        <div className="grid-2">
          <Field label="Name" required><input value={f.name} onChange={set('name')} required /></Field>
          <Field label="E-mail" required><input type="email" value={f.email} onChange={set('email')} required /></Field>
          <Field label="Role" required hint={user ? 'A role can only change while the user has no records under the old role.' : undefined}>
            <select value={f.role} onChange={set('role')}>
              {ROLES.map((r) => <option key={r} value={r}>{ROLE_LABELS[r]}</option>)}
            </select>
          </Field>
          <Field label={user ? 'New password' : 'Password'} required={!user} hint={user ? 'Leave empty to keep it' : 'At least 8 characters'}>
            <input type="password" value={f.password} onChange={set('password')} minLength={8} required={!user} />
          </Field>
          <Field label="Contact number"><input value={f.contactNumber} onChange={set('contactNumber')} /></Field>
          <label className="check">
            <input type="checkbox" checked={!!f.isActive} onChange={set('isActive')} /> Account active
          </label>
        </div>

        <h3>{ROLE_LABELS[f.role]} details</h3>
        <div className="grid-2">
          {f.role === 'APPLICANT' && (
            <>
              <Field label="Category">
                <select value={f.category} onChange={set('category')}>
                  <option value="FACULTY">Faculty</option>
                  <option value="STUDENT">Student</option>
                  <option value="RESEARCHER">Researcher</option>
                </select>
              </Field>
              <Field label="Employee ID"><input value={f.employeeId || ''} onChange={set('employeeId')} /></Field>
              <Field label="Roll number"><input value={f.rollNo || ''} onChange={set('rollNo')} /></Field>
              <Field label="Department"><input value={f.department || ''} onChange={set('department')} /></Field>
              <Field label="Designation"><input value={f.designation || ''} onChange={set('designation')} /></Field>
              <Field label="Research area"><input value={f.researchArea || ''} onChange={set('researchArea')} /></Field>
            </>
          )}
          {f.role === 'REVIEWER' && (
            <>
              <Field label="Expertise areas" hint="Comma separated"><input value={f.expertiseAreas} onChange={set('expertiseAreas')} /></Field>
              <Field label="Institution"><input value={f.institution || ''} onChange={set('institution')} /></Field>
              <Field label="Max active reviews"><input type="number" min="1" value={f.maxActiveReviews} onChange={set('maxActiveReviews')} /></Field>
            </>
          )}
          {f.role === 'ADMIN' && (
            <>
              <Field label="Admin ID"><input value={f.adminId || ''} onChange={set('adminId')} /></Field>
              <Field label="Office"><input value={f.office || ''} onChange={set('office')} /></Field>
            </>
          )}
          {f.role === 'FINANCE' && (
            <>
              <Field label="Officer ID"><input value={f.officerId || ''} onChange={set('officerId')} /></Field>
              <Field label="Section"><input value={f.section || ''} onChange={set('section')} /></Field>
            </>
          )}
          {f.role === 'MENTOR' && (
            <>
              <Field label="Faculty ID"><input value={f.facultyId || ''} onChange={set('facultyId')} /></Field>
              <Field label="Department"><input value={f.department || ''} onChange={set('department')} /></Field>
              <Field label="Designation"><input value={f.designation || ''} onChange={set('designation')} /></Field>
            </>
          )}
          {f.role === 'MANAGEMENT' && (
            <>
              <Field label="Management ID"><input value={f.managementId || ''} onChange={set('managementId')} /></Field>
              <Field label="Designation"><input value={f.designation || ''} onChange={set('designation')} /></Field>
            </>
          )}
        </div>
        <div className="form-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
        </div>
      </form>
    </Modal>
  );
}
