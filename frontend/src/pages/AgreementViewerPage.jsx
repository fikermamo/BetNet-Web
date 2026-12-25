import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Printer } from 'lucide-react';
import { agreementApi } from '../api/services';
import { ErrorBanner, formatDate, LoadingState } from '../components/UI';

const TABS = [
  { key: 'buyer', label: 'Buyer Commission Agreement' },
  { key: 'seller', label: 'Seller Commission Agreement' },
  { key: 'general', label: 'General Conditions' },
  { key: 'privacy', label: 'Privacy & Data Policy' },
];

export default function AgreementViewerPage() {
  const { type = 'buyer' } = useParams();
  const normalized = type.toUpperCase();
  const [agreement, setAgreement] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    setLoading(true);
    setError(null);
    agreementApi.current(normalized)
      .then((r) => setAgreement(r?.data || null))
      .catch(setError)
      .finally(() => setLoading(false));
  }, [normalized]);

  return (
    <div className="container page-section">
      <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginBottom: '20px' }}>
        {TABS.map((tab) => (
          <Link
            key={tab.key}
            to={`/agreements/${tab.key}`}
            className={`btn btn-sm ${type.toLowerCase() === tab.key ? 'btn-primary' : 'btn-outline'}`}
          >
            {tab.label}
          </Link>
        ))}
      </div>

      <ErrorBanner error={error} />
      {loading ? <LoadingState message="Loading agreement..." /> : agreement && (
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '16px', flexWrap: 'wrap', marginBottom: '16px', borderBottom: '1px solid var(--color-border)', paddingBottom: '16px' }}>
            <div>
              <span className="badge badge-gold" style={{ marginBottom: '8px' }}>
                Version {agreement.version} · Commission {(Number(agreement.commissionRate || 0.02) * 100).toFixed(0)}%
              </span>
              <h1>{agreement.title}</h1>
              <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
                Effective Date: {formatDate(agreement.effectiveDate)} · Status: {agreement.status}
              </p>
            </div>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => window.print()}>
              <Printer size={15} />
              <span>Print / Save PDF</span>
            </button>
          </div>

          <p style={{ fontWeight: 600, color: 'var(--color-navy)' }}>{agreement.summary}</p>
          <div style={{ whiteSpace: 'pre-line', color: 'var(--color-text-muted-strong)', lineHeight: 1.7 }}>
            {agreement.content}
          </div>
        </div>
      )}
    </div>
  );
}
