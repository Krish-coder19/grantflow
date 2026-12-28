/*
 * ======================================================================
 * FILE: ui.jsx
 * Small reusable UI building blocks and formatters used on every page:
 * ErrorBox, SuccessBox, PageHeader, Modal (pop-up dialog), StatusBadge (coloured status
 * label), Field (form label wrapper), Empty, Loading, Stat (dashboard tile) and the
 * formatters money() (Indian rupee format), date() and dateTime().
 * ======================================================================
 */
import { useEffect } from 'react';

/** Shows a backend error message plus its detail lines (e.g. the list of missing items). */
// Red alert box with the backend's message and its detail lines (e.g. missing fields).
export function ErrorBox({ error, onClose }) {
  if (!error) return null;
  return (
    <div className="alert alert-error" role="alert">
      <div className="alert-body">
        <strong>{error.message}</strong>
        {error.details?.length > 0 && (
          <ul>
            {error.details.map((d) => (
              <li key={d}>{d}</li>
            ))}
          </ul>
        )}
      </div>
      {onClose && (
        <button className="alert-close" onClick={onClose} aria-label="Dismiss">
          ×
        </button>
      )}
    </div>
  );
}

// Green alert that disappears by itself after 4 seconds.
export function SuccessBox({ message, onClose }) {
  useEffect(() => {
    if (!message || !onClose) return undefined;
    const t = setTimeout(onClose, 4000);
    return () => clearTimeout(t);
  }, [message, onClose]);
  if (!message) return null;
  return (
    <div className="alert alert-success" role="status">
      <div className="alert-body">{message}</div>
    </div>
  );
}

// Page title, optional subtitle and action buttons on the right.
export function PageHeader({ title, subtitle, actions }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  );
}

// Pop-up dialog; closes on Escape, on the X button or when clicking outside it.
export function Modal({ title, onClose, children, wide }) {
  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);
  return (
    <div className="modal-backdrop" onMouseDown={onClose}>
      <div className={`modal ${wide ? 'modal-wide' : ''}`} onMouseDown={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
        <div className="modal-head">
          <h2>{title}</h2>
          <button className="icon-btn" onClick={onClose} aria-label="Close">
            ×
          </button>
        </div>
        <div className="modal-body">{children}</div>
      </div>
    </div>
  );
}

// Which colour each status badge gets (success = green, warn = orange, danger = red...).
const STATUS_TONE = {
  DRAFT: 'neutral', PENDING: 'neutral', SCHEDULED: 'neutral',
  SUBMITTED: 'info', RESUBMITTED: 'info', UNDER_REVIEW: 'info', ACCEPTED: 'info', OPEN: 'success',
  REVISION_REQUESTED: 'warn', REVISE: 'warn', REVISION_REQUIRED: 'warn',
  APPROVED: 'success', APPROVE: 'success', COMPLETED: 'success', RELEASED: 'success', ACHIEVED: 'success',
  FUND_ALLOCATED: 'success', ACTIVE: 'success', IN_PROGRESS: 'info',
  REJECTED: 'danger', REJECT: 'danger', DECLINED: 'danger', WITHDRAWN: 'danger', CANCELLED: 'danger',
  CLOSED: 'neutral', INACTIVE: 'danger',
};

// Coloured pill showing a status, e.g. "UNDER REVIEW".
export function StatusBadge({ status }) {
  if (!status) return null;
  const tone = STATUS_TONE[status] || 'neutral';
  return <span className={`badge badge-${tone}`}>{String(status).replaceAll('_', ' ')}</span>;
}

// Form field wrapper: label, red * for required fields, the input, and an optional hint.
export function Field({ label, hint, children, required }) {
  return (
    <label className="field">
      <span className="field-label">
        {label}
        {required && <span className="req"> *</span>}
      </span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  );
}

// Grey placeholder shown when a list is empty.
export function Empty({ children }) {
  return <div className="empty">{children}</div>;
}

// "Loading..." placeholder while data is being fetched.
export function Loading() {
  return <div className="loading">Loading…</div>;
}

// Formats an amount as Indian rupees, e.g. 420000 -> "₹ 4,20,000" (— if empty).
export const money = (v) =>
  v === null || v === undefined || v === '' ? '—' : `₹ ${Number(v).toLocaleString('en-IN', { maximumFractionDigits: 2 })}`;

// Formats a date like "17 Nov 2026" (— if empty).
export const date = (v) =>
  v ? new Date(v).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';

// Formats a date-time like "17 Nov, 10:42 am" (— if empty).
export const dateTime = (v) =>
  v ? new Date(v).toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }) : '—';

// Dashboard number tile with a label and optional hint.
export function Stat({ label, value, hint }) {
  return (
    <div className="stat">
      <div className="stat-label">{label}</div>
      <div className="stat-value">{value}</div>
      {hint && <div className="muted small">{hint}</div>}
    </div>
  );
}
