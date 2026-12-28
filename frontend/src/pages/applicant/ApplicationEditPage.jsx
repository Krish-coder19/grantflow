/*
 * ======================================================================
 * FILE: ApplicationEditPage.jsx
 * Applicant's multi-step application form (wireframes 3.2 / 3.3; UC-003, UC-004):
 * Details -> Team -> Budget -> Documents -> Review & Submit.
 * Moving between steps auto-saves the draft if something changed (dirty). The budget
 * total is shown live and warns if it is above the call's ceiling. The last step shows a
 * checklist built from the backend's validationErrors; Submit calls POST .../submit
 * (or resubmits after a revision request). Non-editable applications redirect to the
 * detail page.
 * ======================================================================
 */
import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import api, { downloadUrl, errorOf } from '../../api/client.js';
import { useFetch } from '../../api/hooks.js';
import { ErrorBox, Field, Loading, money, PageHeader, StatusBadge, SuccessBox } from '../../components/ui.jsx';

// Budget categories (same as the backend BudgetCategory enum).
const CATEGORIES = ['EQUIPMENT', 'MANPOWER', 'TRAVEL', 'CONSUMABLES', 'CONTINGENCY'];
// Document types the applicant can upload.
const DOC_TYPES = ['PROPOSAL', 'CV', 'BUDGET_JUSTIFICATION', 'ETHICS', 'OTHER'];
// Names of the form steps.
const STEPS = ['Details', 'Team', 'Budget', 'Documents', 'Review & Submit'];

// Abstract word limit (the backend checks the same limit in Application.MAX_ABSTRACT_WORDS).
const ABSTRACT_WORDS = 10;
// Number of words in a text (0 for empty).
const wordCount = (t) => (t.trim() ? t.trim().split(/\s+/).length : 0);
// Cuts the text off after ABSTRACT_WORDS words. Once the 10th word is reached, even a space
// after it is removed, so nothing more can be typed (only the 10th word itself can be finished).
const limitWords = (t) => {
  const parts = t.split(/(\s+)/); // keeps the spaces, so typing still feels normal
  let words = 0;
  for (let i = 0; i < parts.length; i++) {
    if (parts[i].trim() && ++words > ABSTRACT_WORDS) return parts.slice(0, i).join('').trimEnd();
  }
  return words >= ABSTRACT_WORDS ? t.trimEnd() : t;
};

/** A7 Figures 3.2 / 3.3 - UC-003 create / save draft and UC-004 submit (FR-007..012). */
// Form component; id from the URL /applications/:id/edit.
export default function ApplicationEditPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data: app, error: loadError, reload, setData } = useFetch(`/applications/${id}`);
  const { data: mentors } = useFetch('/users/mentors');
  const [form, setForm] = useState(null);
  const [step, setStep] = useState(0);
  const [error, setError] = useState(null);
  const [ok, setOk] = useState('');
  const [busy, setBusy] = useState(false);
  const [dirty, setDirty] = useState(false);

  // When the application loads: redirect if not editable, else fill the form state.
  useEffect(() => {
    if (!app) return;
    if (!app.editable) {
      navigate(`/applications/${id}`, { replace: true });
      return;
    }
    setForm({
      title: app.title || '', abstractText: app.abstractText || '', objectives: app.objectives || '',
      methodology: app.methodology || '', researchArea: app.researchArea || '', durationMonths: app.durationMonths || '',
      mentorId: app.mentor?.userId || '', budgetJustification: app.budget.justification || '',
      budgetItems: app.budget.items.map(({ category, description, amount, yearNo }) => ({ category, description, amount, yearNo })),
      coInvestigators: app.coInvestigators.map(({ name, email, institution, roleInProject }) => ({ name, email, institution: institution || '', roleInProject: roleInProject || '' })),
    });
  }, [app]);

  if (loadError) return <ErrorBox error={loadError} />;
  if (!app || !form) return <Loading />;

  // onChange handler for a simple field; marks the form as changed.
  const set = (k) => (e) => {
    setForm({ ...form, [k]: e.target.value });
    setDirty(true);
  };
  // Live budget total and whether it exceeds the call's max grant amount.
  const total = form.budgetItems.reduce((s, i) => s + (Number(i.amount) || 0), 0);
  const overCap = total > Number(app.grantCall.maxGrantAmount);

  // Converts the form state to the JSON expected by PUT /api/applications/{id}.
  const payload = () => ({
    ...form,
    durationMonths: form.durationMonths === '' ? null : Number(form.durationMonths),
    mentorId: form.mentorId || null,
    budgetItems: form.budgetItems.map((i) => ({ ...i, amount: Number(i.amount), yearNo: Number(i.yearNo) || 1 })),
  });

  // Saves the draft; silent = no "Draft saved" message (used by auto-save).
  const save = async (silent) => {
    setBusy(true);
    setError(null);
    try {
      const { data } = await api.put(`/applications/${id}`, payload());
      setData(data);
      setDirty(false);
      if (!silent) setOk('Draft saved.');
      return true;
    } catch (e) {
      setError(errorOf(e));
      return false;
    } finally {
      setBusy(false);
    }
  };

  // Go to another step, saving first if there are unsaved changes.
  const goto = async (i) => {
    if (dirty && !(await save(true))) return;
    setStep(i);
  };

  // Save if needed, then submit; on error reload to show the current checklist.
  const submit = async () => {
    if (dirty && !(await save(true))) return;
    setBusy(true);
    setError(null);
    try {
      await api.post(`/applications/${id}/submit`);
      navigate(`/applications/${id}`, { state: { flash: 'Application submitted. A confirmation was sent to your notifications.' } });
    } catch (e) {
      setError(errorOf(e));
      reload();
    } finally {
      setBusy(false);
    }
  };

  const resubmitting = app.status === 'REVISION_REQUESTED';

  return (
    <div>
      <PageHeader
        title={resubmitting ? 'Revise application' : 'Create / Edit Application'}
        subtitle={<><span className="mono">{app.applicationId}</span> · {app.grantCall.title} · <StatusBadge status={app.status} /></>}
        actions={<>
          <Link className="btn btn-ghost" to={`/applications/${id}`}>View</Link>
          <button className="btn" onClick={() => save(false)} disabled={busy}>Save draft</button>
        </>}
      />
      {resubmitting && app.decisions?.length > 0 && (
        <div className="alert alert-warn">
          <div className="alert-body">
            <strong>Revision requested:</strong> {app.decisions[app.decisions.length - 1].remarks}
          </div>
        </div>
      )}
      <ErrorBox error={error} onClose={() => setError(null)} />
      <SuccessBox message={ok} onClose={() => setOk('')} />

      <div className="tabs">
        {STEPS.map((s, i) => (
          <button key={s} className={`tab ${i === step ? 'active' : ''}`} onClick={() => goto(i)}>{i + 1}. {s}</button>
        ))}
      </div>

      {step === 0 && (
        <div className="card stack">
          <div className="grid-2">
            <Field label="Project title" required><input value={form.title} onChange={set('title')} maxLength={250} /></Field>
            <Field label="Research area" required><input value={form.researchArea} onChange={set('researchArea')} /></Field>
            <Field label="Duration (months)" required hint={`Maximum ${app.grantCall.maxDurationMonths} months for this call`}>
              <input type="number" min="1" max={app.grantCall.maxDurationMonths} value={form.durationMonths} onChange={set('durationMonths')} />
            </Field>
            <Field label="Faculty mentor" hint="Your mentor will be asked to endorse the proposal (FR-013)">
              <select value={form.mentorId} onChange={set('mentorId')}>
                <option value="">— No mentor —</option>
                {mentors?.map((m) => <option key={m.userId} value={m.userId}>{m.name}</option>)}
              </select>
            </Field>
          </div>
          <Field label="Abstract" required hint={`${wordCount(form.abstractText)} / ${ABSTRACT_WORDS} words`}>
            <textarea
              value={form.abstractText}
              onChange={(e) => set('abstractText')({ target: { value: limitWords(e.target.value) } })}
              // Blocks the space / Enter key once 10 words are typed, so an 11th word can't be started.
              onKeyDown={(e) => {
                if (wordCount(form.abstractText) >= ABSTRACT_WORDS && (e.key === ' ' || e.key === 'Enter')) {
                    e.preventDefault();
                    alert("not more tha 10");
                }

              }}

            />
          </Field>
          <Field label="Objectives" required><textarea value={form.objectives} onChange={set('objectives')} maxLength={4000} /></Field>
          <Field label="Methodology" required><textarea value={form.methodology} onChange={set('methodology')} maxLength={4000} /></Field>
          <Nav step={step} goto={goto} />
        </div>
      )}

      {step === 1 && (
        <TeamStep form={form} setForm={(f) => { setForm(f); setDirty(true); }} goto={goto} step={step} />
      )}

      {step === 2 && (
        <div className="card stack">
          <div className={`alert ${overCap ? 'alert-error' : 'alert-info'}`}>
            Total requested: <strong>{money(total)}</strong> · Call ceiling: {money(app.grantCall.maxGrantAmount)}
            {overCap && ' — total requested amount exceeds the grant limit.'}
          </div>
          <table className="table">
            <thead><tr><th>Category</th><th>Description</th><th className="num">Amount (₹)</th><th>Year</th><th /></tr></thead>
            <tbody>
              {form.budgetItems.map((it, i) => (
                <tr key={i}>
                  <td>
                    <select value={it.category} onChange={(e) => updItem(form, setForm, setDirty, i, 'category', e.target.value)}>
                      {CATEGORIES.map((c) => <option key={c}>{c}</option>)}
                    </select>
                  </td>
                  <td><input value={it.description} onChange={(e) => updItem(form, setForm, setDirty, i, 'description', e.target.value)} /></td>
                  <td><input type="number" min="1" value={it.amount} onChange={(e) => updItem(form, setForm, setDirty, i, 'amount', e.target.value)} /></td>
                  <td style={{ width: 80 }}><input type="number" min="1" max="5" value={it.yearNo} onChange={(e) => updItem(form, setForm, setDirty, i, 'yearNo', e.target.value)} /></td>
                  <td><button className="btn btn-sm btn-ghost" onClick={() => { setForm({ ...form, budgetItems: form.budgetItems.filter((_, j) => j !== i) }); setDirty(true); }}>Remove</button></td>
                </tr>
              ))}
            </tbody>
          </table>
          <div>
            <button className="btn" onClick={() => { setForm({ ...form, budgetItems: [...form.budgetItems, { category: 'EQUIPMENT', description: '', amount: '', yearNo: 1 }] }); setDirty(true); }}>
              + Add budget item
            </button>
          </div>
          <Field label="Budget justification"><textarea value={form.budgetJustification} onChange={set('budgetJustification')} /></Field>
          <Nav step={step} goto={goto} />
        </div>
      )}

      {step === 3 && <DocumentsStep app={app} reload={reload} setError={setError} goto={goto} step={step} />}

      {step === 4 && (
        <div className="card stack">
          <h2>Validation checklist</h2>
          <Checklist app={app} dirty={dirty} />
          <div className="form-actions">
            <button className="btn" onClick={() => goto(3)}>Back</button>
            <button className="btn btn-primary" onClick={submit} disabled={busy}>
              {busy ? 'Submitting…' : resubmitting ? 'Resubmit application' : 'Submit'}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

// Changes one field of one budget item.
function updItem(form, setForm, setDirty, i, k, v) {
  const items = form.budgetItems.map((it, j) => (j === i ? { ...it, [k]: v } : it));
  setForm({ ...form, budgetItems: items });
  setDirty(true);
}

// Back / Next buttons between steps.
function Nav({ step, goto }) {
  return (
    <div className="form-actions">
      {step > 0 && <button className="btn" onClick={() => goto(step - 1)}>Back</button>}
      <button className="btn btn-primary" onClick={() => goto(step + 1)}>Save & continue</button>
    </div>
  );
}

// Step 2: add / edit / remove co-investigators.
function TeamStep({ form, setForm, goto, step }) {
  const upd = (i, k, v) => setForm({ ...form, coInvestigators: form.coInvestigators.map((c, j) => (j === i ? { ...c, [k]: v } : c)) });
  return (
    <div className="card stack">
      <p className="muted">Add the co-investigators working with you on this project (FR-008 team details).</p>
      {form.coInvestigators.length === 0 && <p className="muted small">No co-investigators added.</p>}
      {form.coInvestigators.map((c, i) => (
        <div key={i} className="grid-4 align-start">
          <Field label="Name" required><input value={c.name} onChange={(e) => upd(i, 'name', e.target.value)} /></Field>
          <Field label="E-mail" required><input type="email" value={c.email} onChange={(e) => upd(i, 'email', e.target.value)} /></Field>
          <Field label="Institution / department"><input value={c.institution} onChange={(e) => upd(i, 'institution', e.target.value)} /></Field>
          <Field label="Role in project">
            <div style={{ display: 'flex', gap: 6 }}>
              <input value={c.roleInProject} onChange={(e) => upd(i, 'roleInProject', e.target.value)} />
              <button className="btn btn-ghost btn-sm" onClick={() => setForm({ ...form, coInvestigators: form.coInvestigators.filter((_, j) => j !== i) })}>✕</button>
            </div>
          </Field>
        </div>
      ))}
      <div>
        <button className="btn" onClick={() => setForm({ ...form, coInvestigators: [...form.coInvestigators, { name: '', email: '', institution: '', roleInProject: '' }] })}>
          + Add co-investigator
        </button>
      </div>
      <Nav step={step} goto={goto} />
    </div>
  );
}

// Step 4: upload documents (choose type first) and delete them.
function DocumentsStep({ app, reload, setError, goto, step }) {
  const [docType, setDocType] = useState('PROPOSAL');
  const [uploading, setUploading] = useState(false);
  const fileRef = useRef();

  // Uploads the chosen file as multipart form data, then reloads the application.
  const upload = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    fd.append('docType', docType);
    setUploading(true);
    setError(null);
    try {
      await api.post(`/applications/${app.applicationId}/documents`, fd);
      reload();
    } catch (err) {
      setError(errorOf(err));
    } finally {
      setUploading(false);
      fileRef.current.value = '';
    }
  };

  // DELETE /api/documents/{id}, then reloads.
  const remove = async (d) => {
    try {
      await api.delete(`/documents/${d.documentId}`);
      reload();
    } catch (err) {
      setError(errorOf(err));
    }
  };

  return (
    <div className="card stack">
      <p className="muted">Upload the proposal (required) and any supporting documents. PDF, Word, Excel or images up to 10 MB.</p>
      <div className="toolbar">
        <select value={docType} onChange={(e) => setDocType(e.target.value)}>
          {DOC_TYPES.map((d) => <option key={d} value={d}>{d.replaceAll('_', ' ')}</option>)}
        </select>
        <input ref={fileRef} type="file" onChange={upload} disabled={uploading} style={{ maxWidth: 320 }} />
        {uploading && <span className="muted">Uploading…</span>}
      </div>
      <table className="table">
        <thead><tr><th>Type</th><th>File</th><th className="num">Size</th><th /></tr></thead>
        <tbody>
          {app.documents.length === 0 && <tr><td colSpan={4} className="muted">No documents uploaded yet.</td></tr>}
          {app.documents.map((d) => (
            <tr key={d.documentId}>
              <td><StatusBadge status={d.docType} /></td>
              <td><a href={downloadUrl(`/documents/${d.documentId}/download`)} target="_blank" rel="noreferrer">{d.fileName}</a></td>
              <td className="num">{d.fileSizeKB} KB</td>
              <td className="row-actions"><button className="btn btn-sm btn-ghost" onClick={() => remove(d)}>Delete</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      <Nav step={step} goto={goto} />
    </div>
  );
}

// Step 5: shows which submission requirements are met, based on validationErrors.
function Checklist({ app, dirty }) {
  const errs = app.validationErrors || [];
  const has = (txt) => errs.some((e) => e.includes(txt));
  const items = [
    ['Mandatory fields complete', !errs.some((e) => /required|duration|Duration/.test(e))],
    ['Budget within grant cap', !has('grant limit') && !has('budget item') && !has('greater than zero')],
    ['Required documents valid', !has('proposal') && !has('format')],
    ['Submission deadline not passed', app.grantCall.isOpen || app.status === 'REVISION_REQUESTED'],
  ];
  return (
    <>
      {dirty && <div className="alert alert-info">Unsaved changes will be saved before submitting.</div>}
      <ul className="checklist">
        {items.map(([label, okay]) => (
          <li key={label} className={okay ? 'ok' : 'bad'}>{okay ? '✔' : '✖'} {label}</li>
        ))}
      </ul>
      {errs.length > 0 && (
        <div className="alert alert-warn">
          <div className="alert-body">
            <strong>Still missing:</strong>
            <ul>{errs.map((e) => <li key={e}>{e}</li>)}</ul>
          </div>
        </div>
      )}
      <p className="muted small">Requested amount: {money(app.requestedAmount)} · Deadline {app.grantCall.closeDate}</p>
    </>
  );
}
