import { useState } from 'react';
import { Check, Eye, EyeOff, X } from 'lucide-react';
import { getPasswordChecklist } from '../utils/validation';

export function formatMoney(amount, currency = 'ETB') {
  if (amount == null) return '—';
  const num = Number(amount);
  if (Number.isNaN(num)) return `${amount} ${currency}`;
  return `${num.toLocaleString(undefined, { minimumFractionDigits: 0, maximumFractionDigits: 2 })} ${currency}`;
}

export function formatDate(iso) {
  if (!iso) return '—';
  try {
    return new Date(iso).toLocaleString();
  } catch {
    return iso;
  }
}

export function StatusBadge({ status }) {
  const val = String(status || 'UNKNOWN').toUpperCase();
  let cls = 'badge-neutral';
  if (['ACTIVE', 'APPROVED', 'PUBLISHED', 'SUCCESS', 'PASSED', 'COMPLETED', 'RESOLVED'].includes(val)) {
    cls = 'badge-success';
  } else if (['PENDING', 'PENDING_VERIFICATION', 'GRACE_PERIOD', 'SCHEDULED', 'IN_REVIEW', 'OPEN'].includes(val)) {
    cls = 'badge-warning';
  } else if (['REJECTED', 'FAILED', 'SUSPENDED', 'EXPIRED', 'CANCELLED', 'CLOSED', 'DISMISSED'].includes(val)) {
    cls = 'badge-danger';
  } else if (['UNDER_REVIEW', 'INFO_REQUESTED'].includes(val)) {
    cls = 'badge-review';
  } else if (['FOR_SALE', 'DRAFT'].includes(val)) {
    cls = 'badge-info';
  }
  return <span className={`badge ${cls}`}>{val.replace(/_/g, ' ')}</span>;
}

export function LoadingState({ message = 'Loading...' }) {
  return (
    <div className="card" style={{ textAlign: 'center', padding: '48px 24px', color: 'var(--color-text-muted)' }}>
      {message}
    </div>
  );
}

export function ErrorBanner({ error }) {
  if (!error) return null;
  const msg = typeof error === 'string' ? error : error.message || 'An error occurred';
  return (
    <div className="alert alert-error" role="alert">
      <strong>Error:</strong> {msg}
    </div>
  );
}

export function SuccessBanner({ message }) {
  if (!message) return null;
  return (
    <div className="alert alert-success" role="status">
      {message}
    </div>
  );
}

export function EmptyState({ title = 'No items found', description, action }) {
  return (
    <div className="card" style={{ textAlign: 'center', padding: '48px 24px' }}>
      <h3 style={{ marginBottom: '8px' }}>{title}</h3>
      {description && <p style={{ color: 'var(--color-text-muted)', marginBottom: '16px' }}>{description}</p>}
      {action}
    </div>
  );
}

export function Pagination({ page, totalPages, onPageChange }) {
  if (!totalPages || totalPages <= 1) return null;
  return (
    <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', gap: '12px', marginTop: '24px' }}>
      <button
        type="button"
        className="btn btn-outline btn-sm"
        disabled={page <= 0}
        onClick={() => onPageChange(page - 1)}
      >
        Previous
      </button>
      <span className="tabular-nums" style={{ fontSize: '0.9rem', color: 'var(--color-text-muted-strong)' }}>
        Page {page + 1} of {totalPages}
      </span>
      <button
        type="button"
        className="btn btn-outline btn-sm"
        disabled={page + 1 >= totalPages}
        onClick={() => onPageChange(page + 1)}
      >
        Next
      </button>
    </div>
  );
}

export function FieldError({ error }) {
  if (!error) return null;
  return (
    <div style={{ color: 'var(--color-danger-text)', fontSize: '0.82rem', marginTop: '4px', fontWeight: 500 }} role="alert">
      {error}
    </div>
  );
}

export function PasswordInput({ value, onChange, onBlur, placeholder, required, id, autoComplete }) {
  const [visible, setVisible] = useState(false);
  return (
    <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
      <input
        id={id}
        type={visible ? 'text' : 'password'}
        className="form-control"
        style={{ paddingRight: '42px' }}
        value={value}
        onChange={onChange}
        onBlur={onBlur}
        placeholder={placeholder}
        required={required}
        autoComplete={autoComplete}
      />
      <button
        type="button"
        onClick={() => setVisible((v) => !v)}
        aria-label={visible ? 'Hide password' : 'Show password'}
        style={{
          position: 'absolute',
          right: '8px',
          background: 'transparent',
          border: 'none',
          color: 'var(--color-text-muted)',
          cursor: 'pointer',
          padding: '4px',
          display: 'inline-flex',
          alignItems: 'center',
        }}
      >
        {visible ? <EyeOff size={17} /> : <Eye size={17} />}
      </button>
    </div>
  );
}

export function PasswordChecklist({ password }) {
  const items = getPasswordChecklist(password);
  return (
    <ul style={{ listStyle: 'none', padding: '8px 10px', margin: '6px 0 0', background: 'var(--color-bg)', borderRadius: 'var(--radius-sm)', border: '1px solid var(--color-border)', fontSize: '0.8rem', display: 'grid', gap: '4px' }}>
      {items.map((item) => (
        <li
          key={item.key}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '6px',
            color: item.met ? 'var(--color-success-text)' : 'var(--color-text-muted)',
            fontWeight: item.met ? 600 : 400,
          }}
        >
          {item.met ? <Check size={14} /> : <X size={14} />}
          <span>{item.label}</span>
        </li>
      ))}
    </ul>
  );
}
