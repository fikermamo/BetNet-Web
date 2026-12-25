import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { FileText, ShieldCheck, X } from 'lucide-react';
import { agreementApi } from '../api/services';
import { ErrorBanner } from './UI';

export default function AgreementModal({ open, type = 'BUYER', propertyId = null, onAgree, onDecline }) {
  const [agreement, setAgreement] = useState(null);
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!open) return;
    setLoading(true);
    setError(null);
    agreementApi.current(type)
      .then((r) => setAgreement(r?.data || null))
      .catch(setError)
      .finally(() => setLoading(false));
  }, [open, type]);

  if (!open) return null;

  const isBuyer = String(type).toUpperCase() === 'BUYER';
  const ratePct = agreement?.commissionRate != null ? (Number(agreement.commissionRate) * 100).toFixed(0) : '2';
  const exampleFee = (5000000 * (agreement?.commissionRate != null ? Number(agreement.commissionRate) : 0.02)).toLocaleString();

  const handleAccept = async () => {
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    try {
      await agreementApi.accept(type, propertyId, null);
      if (onAgree) await onAgree();
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="agreement-modal-title"
      style={{
        position: 'fixed',
        inset: 0,
        zIndex: 100,
        background: 'rgba(7, 20, 47, 0.72)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '16px',
      }}
    >
      <div
        className="card"
        style={{
          width: '100%',
          maxWidth: '620px',
          maxHeight: '90vh',
          overflowY: 'auto',
          position: 'relative',
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '12px', marginBottom: '12px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <ShieldCheck size={22} color="var(--color-navy)" />
            <h2 id="agreement-modal-title" style={{ margin: 0, fontSize: '1.2rem' }}>
              {agreement?.title || (isBuyer ? 'BetNet Buyer Commission Agreement' : 'BetNet Seller Commission Agreement')}
            </h2>
          </div>
          <button
            type="button"
            onClick={onDecline}
            aria-label="Close agreement modal"
            style={{ background: 'transparent', border: 'none', cursor: 'pointer', color: 'var(--color-text-muted)' }}
          >
            <X size={20} />
          </button>
        </div>

        <ErrorBanner error={error} />

        {loading ? (
          <p style={{ color: 'var(--color-text-muted)' }}>Loading agreement...</p>
        ) : (
          <>
            <div style={{ background: '#FFF8EB', border: '1px solid #F3E4C2', borderRadius: '8px', padding: '12px 14px', marginBottom: '14px' }}>
              <strong style={{ color: 'var(--color-navy)' }}>
                {ratePct}% {isBuyer ? 'Buyer' : 'Seller'} Commission on Final Agreed Sale Price
              </strong>
              <p style={{ margin: '4px 0 0', fontSize: '0.88rem', color: 'var(--color-text-muted-strong)' }}>
                Example: On a final agreed sale price of <strong>5,000,000 ETB</strong>, your {ratePct}% BetNet commission is{' '}
                <strong>{exampleFee} ETB</strong>{isBuyer ? ' (separate from the amount paid to the seller)' : ' (separate from subscription fees)'}.
              </p>
            </div>

            <ul style={{ paddingLeft: '18px', margin: '0 0 16px', display: 'grid', gap: '6px', fontSize: '0.9rem', color: 'var(--color-text-muted-strong)' }}>
              {isBuyer ? (
                <>
                  <li>Provide accurate identity and contact information.</li>
                  <li>Inspect the property and review its available documents and verification status.</li>
                  <li>Follow agreed transaction and payment procedures; never submit false payment confirmations or falsely confirm handover.</li>
                </>
              ) : (
                <>
                  <li>Provide accurate property details and hold legal ownership or valid authorization to sell.</li>
                  <li>Upload authentic supporting documents and cooperate with inspection and verification.</li>
                  <li>Confirm purchase payment receipt only when actually received, and cooperate with agreed handover and legal transfer procedures.</li>
                </>
              )}
            </ul>

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px', borderTop: '1px solid var(--color-border)', paddingTop: '14px' }}>
              <Link to={`/agreements/${String(type).toLowerCase()}`} target="_blank" rel="noreferrer" className="btn btn-outline btn-sm">
                <FileText size={15} />
                <span>View Full Agreement</span>
              </Link>
              <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
                <button type="button" className="btn btn-outline" onClick={onDecline} disabled={submitting}>
                  Decline
                </button>
                <button type="button" className="btn btn-gold" onClick={handleAccept} disabled={submitting}>
                  {submitting ? 'Recording...' : 'I Agree & Continue'}
                </button>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
