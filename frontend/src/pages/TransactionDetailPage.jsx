import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { saleApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { PortalLayout } from '../components/Layout';
import { EmptyState, ErrorBanner, formatDate, formatMoney, LoadingState, StatusBadge, SuccessBanner } from '../components/UI';

export default function TransactionDetailPage() {
  const { id } = useParams();
  const { isAdmin } = useAuth();
  const [breakdown, setBreakdown] = useState(null);
  const [events, setEvents] = useState([]);
  const [docs, setDocs] = useState([]);
  const [commPayments, setCommPayments] = useState([]);
  const [disputes, setDisputes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const [proposedPrice, setProposedPrice] = useState('');
  const [docFile, setDocFile] = useState(null);
  const [payMethod, setPayMethod] = useState('BANK_TRANSFER');
  const [payRef, setPayRef] = useState('');
  const [payReceipt, setPayReceipt] = useState(null);
  const [disputeReason, setDisputeReason] = useState('');
  const [disputeDesc, setDisputeDesc] = useState('');

  const load = () => {
    setLoading(true);
    Promise.all([
      saleApi.commissionBreakdown(id),
      saleApi.transactionEvents(id),
      saleApi.listDocuments(id),
      saleApi.listCommissionPayments(id),
      saleApi.listDisputes(id),
    ])
      .then(([b, ev, d, cp, disp]) => {
        setBreakdown(b?.data || null);
        if (b?.data?.finalAgreedPrice) setProposedPrice(String(b.data.finalAgreedPrice));
        setEvents(ev?.data || []);
        setDocs(d?.data || []);
        setCommPayments(cp?.data || []);
        setDisputes(disp?.data || []);
      })
      .catch(setError)
      .finally(() => setLoading(false));
  };

  useEffect(load, [id]);

  const run = async (fn, msg) => {
    setError(null);
    setSuccess('');
    try {
      await fn();
      setSuccess(msg);
      load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <div className="section-header">
        <div>
          <h1>Transaction Workspace</h1>
          <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>Reference: {id}</p>
        </div>
        <Link to="/agreements/general" target="_blank" rel="noreferrer" className="btn btn-outline btn-sm">
          View General Conditions
        </Link>
      </div>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      {loading ? <LoadingState /> : breakdown && (
        <>
          <div className="grid-4" style={{ marginBottom: '24px' }}>
            <div className="kpi-card">
              <div className="kpi-label">Final Agreed Price</div>
              <div className="kpi-value tabular-nums">{formatMoney(breakdown.finalAgreedPrice, 'ETB')}</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Buyer Commission ({(Number(breakdown.buyerCommissionRate) * 100).toFixed(1)}%)</div>
              <div className="kpi-value tabular-nums">{formatMoney(breakdown.buyerCommissionAmount, 'ETB')}</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Seller Commission ({(Number(breakdown.sellerCommissionRate) * 100).toFixed(1)}%)</div>
              <div className="kpi-value tabular-nums">{formatMoney(breakdown.sellerCommissionAmount, 'ETB')}</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Total BetNet Commission</div>
              <div className="kpi-value tabular-nums">{formatMoney(breakdown.totalBetNetCommission, 'ETB')}</div>
            </div>
          </div>

          <div className="grid-2" style={{ marginBottom: '24px' }}>
            <div className="card">
              <h3>1. Final Sale Price Negotiation</h3>
              <div className="form-group">
                <label className="form-label">Proposed / Agreed Price (ETB)</label>
                <input type="number" step="0.01" className="form-control" value={proposedPrice} onChange={(e) => setProposedPrice(e.target.value)} />
              </div>
              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => run(() => saleApi.proposePrice(id, Number(proposedPrice), false), 'Price proposal recorded.')}>Propose Price</button>
                <button type="button" className="btn btn-primary btn-sm" onClick={() => run(() => saleApi.proposePrice(id, Number(proposedPrice), true), 'Final sale price confirmed.')}>Confirm Agreed Price</button>
              </div>
            </div>

            <div className="card">
              <h3>2. Written Sale Agreement & Documents</h3>
              <p style={{ fontSize: '0.84rem', color: 'var(--color-text-muted)', marginTop: 0 }}>
                Digital agreement acceptance does not replace legally required written immovable-property contracts under Ethiopian law.
              </p>
              <div style={{ display: 'flex', gap: '8px', marginBottom: '10px', flexWrap: 'wrap' }}>
                <input type="file" className="form-control" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setDocFile(e.target.files?.[0] || null)} />
                <button type="button" className="btn btn-primary btn-sm" disabled={!docFile} onClick={() => run(() => saleApi.uploadDocument(id, 'SALE_AGREEMENT', docFile).then(() => setDocFile(null)), 'Sale agreement uploaded.')}>Upload</button>
              </div>
              {docs.map((d) => (
                <div key={d.id} style={{ display: 'flex', justifyContent: 'space-between', padding: '6px 0', borderBottom: '1px solid var(--color-border)' }}>
                  <span>{d.documentType}: {d.originalFilename}</span>
                  <a href={saleApi.documentDownloadUrl(d.id)} target="_blank" rel="noreferrer">Download</a>
                </div>
              ))}
            </div>
          </div>

          <div className="card" style={{ marginBottom: '24px' }}>
            <h3>3. BetNet Commission Payments (Separate from Property Purchase Price)</h3>
            <div className="grid-3" style={{ marginBottom: '12px' }}>
              <select className="form-control" value={payMethod} onChange={(e) => setPayMethod(e.target.value)}>
                <option value="BANK_TRANSFER">Bank Transfer</option>
                <option value="TELEBIRR">Telebirr</option>
              </select>
              <input className="form-control" placeholder="Payment Reference Number" value={payRef} onChange={(e) => setPayRef(e.target.value)} />
              <input type="file" className="form-control" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setPayReceipt(e.target.files?.[0] || null)} />
            </div>
            <button type="button" className="btn btn-gold btn-sm" disabled={!payRef} onClick={() => run(() => saleApi.submitCommissionPayment(id, { paymentMethod: payMethod, referenceNumber: payRef, file: payReceipt }).then(() => { setPayRef(''); setPayReceipt(null); }), 'Commission payment submitted for admin verification.')}>
              Submit Commission Payment Evidence
            </button>

            {commPayments.length > 0 && (
              <div className="table-wrap" style={{ marginTop: '14px' }}>
                <table>
                  <thead><tr><th>Party</th><th>Amount Due</th><th>Method</th><th>Reference</th><th>Status</th><th>Submitted</th>{isAdmin && <th>Admin</th>}</tr></thead>
                  <tbody>
                    {commPayments.map((p) => (
                      <tr key={p.id}>
                        <td>{p.partyRole}</td>
                        <td className="tabular-nums">{formatMoney(p.amountDue, 'ETB')}</td>
                        <td>{p.paymentMethod}</td>
                        <td>{p.referenceNumber}</td>
                        <td><StatusBadge status={p.status} /></td>
                        <td>{formatDate(p.submittedAt)}</td>
                        {isAdmin && (
                          <td style={{ display: 'flex', gap: '6px' }}>
                            {p.status === 'SUBMITTED' && (
                              <>
                                <button type="button" className="btn btn-primary btn-sm" onClick={() => run(() => saleApi.adminVerifyCommission(p.id, 'Verified'), 'Commission payment verified.')}>Verify</button>
                                <button type="button" className="btn btn-danger btn-sm" onClick={() => run(() => saleApi.adminRejectCommission(p.id, 'Invalid receipt'), 'Commission payment rejected.')}>Reject</button>
                              </>
                            )}
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="grid-2" style={{ marginBottom: '24px' }}>
            <div className="card">
              <h3>4. Property Handover & Completion</h3>
              <p style={{ color: 'var(--color-text-muted)', fontSize: '0.9rem' }}>
                Both buyer and seller must confirm actual property handover. An administrator finalizes completion and marks the property SOLD after verifying all conditions.
              </p>
              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                {!isAdmin && (
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => run(() => saleApi.confirmHandover(id), 'Handover confirmation recorded.')}>
                    Confirm Handover Occurred
                  </button>
                )}
                {isAdmin && (
                  <button type="button" className="btn btn-gold btn-sm" onClick={() => run(() => saleApi.adminCompleteSale(id, 'All completion conditions verified'), 'Transaction completed and property marked SOLD.')}>
                    Complete Sale & Mark SOLD
                  </button>
                )}
              </div>
            </div>

            <div className="card">
              <h3>5. Disputes & Fraud Reports</h3>
              <div className="form-group">
                <input className="form-control" placeholder="Reason (e.g. Suspected forged document, handover issue)" value={disputeReason} onChange={(e) => setDisputeReason(e.target.value)} />
              </div>
              <div className="form-group">
                <textarea className="form-control" rows={2} placeholder="Describe the issue..." value={disputeDesc} onChange={(e) => setDisputeDesc(e.target.value)} />
              </div>
              <button type="button" className="btn btn-danger btn-sm" disabled={!disputeReason || !disputeDesc} onClick={() => run(() => saleApi.openDispute(id, disputeReason, disputeDesc).then(() => { setDisputeReason(''); setDisputeDesc(''); }), 'Dispute opened and transaction placed on hold.')}>
                Open Dispute
              </button>
              {disputes.map((d) => (
                <div key={d.id} style={{ marginTop: '10px', paddingTop: '8px', borderTop: '1px solid var(--color-border)', fontSize: '0.88rem' }}>
                  <strong>{d.reason}</strong> <StatusBadge status={d.status} />
                  <div>{d.description}</div>
                </div>
              ))}
            </div>
          </div>

          <div className="card">
            <h3>Transaction Audit Timeline</h3>
            {events.length === 0 ? <EmptyState title="No events recorded yet" /> : (
              <div style={{ display: 'grid', gap: '8px' }}>
                {events.map((ev) => (
                  <div key={ev.id} style={{ padding: '8px 0', borderBottom: '1px solid var(--color-border)', fontSize: '0.9rem' }}>
                    <strong>{ev.eventType}</strong> ({ev.actorRole}) · {formatDate(ev.createdAt)}
                    <div style={{ color: 'var(--color-text-muted)' }}>{ev.details}</div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </PortalLayout>
  );
}
