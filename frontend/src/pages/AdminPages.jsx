import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { adminApi, contactApi, inspectionApi, saleApi, sellerVerificationApi } from '../api/services';
import { PortalLayout } from '../components/Layout';
import { EmptyState, ErrorBanner, formatDate, formatMoney, LoadingState, StatusBadge, SuccessBanner } from '../components/UI';

export function AdminDashboardPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    adminApi.dashboard().then((r) => setData(r?.data || null)).catch(setError);
  }, []);

  return (
    <PortalLayout>
      <h1>Administrator Dashboard</h1>
      <ErrorBanner error={error} />
      {!data ? <LoadingState /> : (
        <div className="grid-4">
          <div className="kpi-card"><div className="kpi-label">Total Users</div><div className="kpi-value tabular-nums">{data.totalUsers}</div></div>
          <div className="kpi-card"><div className="kpi-label">Pending Seller Reviews</div><div className="kpi-value tabular-nums">{data.pendingSellerVerifications}</div></div>
          <div className="kpi-card"><div className="kpi-label">Pending Property Reviews</div><div className="kpi-value tabular-nums">{data.pendingPropertyVerifications}</div></div>
          <div className="kpi-card"><div className="kpi-label">Confirmed Revenue</div><div className="kpi-value tabular-nums">{formatMoney(data.confirmedRevenue, 'ETB')}</div></div>
          <div className="kpi-card"><div className="kpi-label">Published Properties</div><div className="kpi-value tabular-nums">{data.publishedProperties}</div></div>
          <div className="kpi-card"><div className="kpi-label">Active Subscriptions</div><div className="kpi-value tabular-nums">{data.activeSubscriptions}</div></div>
          <div className="kpi-card"><div className="kpi-label">Open Reports</div><div className="kpi-value tabular-nums">{data.openReports}</div></div>
          <div className="kpi-card"><div className="kpi-label">Pending Payments</div><div className="kpi-value tabular-nums">{data.pendingPayments ?? 0}</div></div>
        </div>
      )}
    </PortalLayout>
  );
}

export function AdminUsersPage() {
  const [items, setItems] = useState([]);
  const [search, setSearch] = useState('');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    adminApi.users({ search, page: 0, size: 40 }).then((r) => setItems(r?.data?.items || [])).catch(setError);
  };
  useEffect(load, []);

  const toggleStatus = async (u) => {
    const next = u.accountStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    try {
      await adminApi.updateUserStatus(u.id, next);
      setSuccess(`Updated ${u.fullName} to ${next}.`);
      load();
    } catch (err) { setError(err); }
  };

  const addRole = async (u, roleName) => {
    try { await adminApi.assignRole(u.id, roleName); setSuccess(`Assigned ${roleName}.`); load(); } catch (err) { setError(err); }
  };

  return (
    <PortalLayout>
      <h1>Users & Roles</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <div style={{ display: 'flex', gap: '8px', marginBottom: '16px' }}>
        <input className="form-control" placeholder="Search name, email, phone..." value={search} onChange={(e) => setSearch(e.target.value)} />
        <button type="button" className="btn btn-primary" onClick={load}>Search</button>
      </div>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Name</th><th>Email</th><th>Roles</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {items.map((u) => (
              <tr key={u.id}>
                <td><strong>{u.fullName}</strong></td>
                <td>{u.email}</td>
                <td>{(u.roles || []).join(', ')}</td>
                <td><StatusBadge status={u.accountStatus} /></td>
                <td style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                  <button type="button" className="btn btn-outline btn-sm" onClick={() => toggleStatus(u)}>
                    {u.accountStatus === 'ACTIVE' ? 'Suspend' : 'Activate'}
                  </button>
                  {!u.roles?.includes('INSPECTOR') && (
                    <button type="button" className="btn btn-primary btn-sm" onClick={() => addRole(u, 'INSPECTOR')}>+ Inspector</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminSellersPage() {
  const [items, setItems] = useState([]);
  const [notes, setNotes] = useState('Verified by administrator');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    sellerVerificationApi.adminPending({ page: 0, size: 40 }).then((r) => setItems(r?.data?.items || [])).catch(setError);
  };
  useEffect(load, []);

  const decide = async (sellerId, status) => {
    try {
      await sellerVerificationApi.adminDecision(sellerId, { status, reviewNotes: notes });
      setSuccess(`Seller verification marked ${status}.`);
      load();
    } catch (err) { setError(err); }
  };

  return (
    <PortalLayout>
      <h1>Seller Verifications</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <div className="form-group" style={{ maxWidth: '480px' }}>
        <label className="form-label">Decision Notes</label>
        <input className="form-control" value={notes} onChange={(e) => setNotes(e.target.value)} />
      </div>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Seller</th><th>Type</th><th>Owner</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {items.length === 0 ? <tr><td colSpan={5}>No seller submissions in queue.</td></tr> : items.map((s) => (
              <tr key={s.id}>
                <td><strong>{s.displayName}</strong></td>
                <td>{s.sellerType}</td>
                <td>{s.ownerFullName} ({s.ownerEmail})</td>
                <td><StatusBadge status={s.verificationStatus} /></td>
                <td style={{ display: 'flex', gap: '6px' }}>
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => decide(s.id, 'APPROVED')}>Approve</button>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => decide(s.id, 'REJECTED')}>Reject</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminPropertiesPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState(null);

  const load = () => {
    adminApi.properties({ page: 0, size: 40 }).then((r) => setItems(r?.data?.items || [])).catch(setError);
  };
  useEffect(load, []);

  const getMissingFields = (p) => {
    const missing = [];
    if (!p.title || !p.title.trim()) missing.push('Title');
    if (p.price == null || Number(p.price) <= 0) missing.push('Price');
    if (!p.propertyType) missing.push('Type');
    if (!p.city || !p.city.trim()) missing.push('City');
    if (p.areaSize == null || Number(p.areaSize) <= 0) missing.push('Area');
    if (!p.primaryImageId) missing.push('Image');
    return missing;
  };

  return (
    <PortalLayout>
      <h1>All Properties &amp; Data Quality</h1>
      <ErrorBanner error={error} />
      <div className="table-wrap">
        <table>
          <thead><tr><th>Title</th><th>Type</th><th>City</th><th>Price</th><th>Listing</th><th>Verification</th><th>Data Quality</th><th>Actions</th></tr></thead>
          <tbody>
            {items.map((p) => {
              const missing = getMissingFields(p);
              return (
                <tr key={p.id}>
                  <td><strong>{p.title || 'Missing title'}</strong></td>
                  <td>{p.propertyType ? <StatusBadge status={p.propertyType} /> : <span className="badge badge-danger">Missing</span>}</td>
                  <td>{p.city || 'Missing city'}</td>
                  <td className="tabular-nums">{p.price != null ? formatMoney(p.price, p.currency) : 'Missing price'}</td>
                  <td><StatusBadge status={p.listingStatus} /></td>
                  <td><StatusBadge status={p.verificationStatus || 'NOT_SUBMITTED'} /></td>
                  <td>
                    {missing.length === 0 ? (
                      <span className="badge badge-success">Complete</span>
                    ) : (
                      <span className="badge badge-warning">Missing: {missing.join(', ')}</span>
                    )}
                  </td>
                  <td style={{ display: 'flex', gap: '6px' }}>
                    <Link to={`/properties/${p.id}`} className="btn btn-outline btn-sm">View</Link>
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => adminApi.updatePropertyStatus(p.id, 'SUSPENDED').then(load)}>Suspend</button>
                    <button type="button" className="btn btn-primary btn-sm" onClick={() => adminApi.updatePropertyStatus(p.id, 'HIDDEN').then(load)}>Hide</button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminVerificationsPage() {
  const [items, setItems] = useState([]);
  const [notes, setNotes] = useState('Reviewed by administrator');
  const [inspectionRequired, setInspectionRequired] = useState(false);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    adminApi.verifications({ page: 0, size: 40 }).then((r) => setItems(r?.data?.items || [])).catch(setError);
  };
  useEffect(load, []);

  const decide = async (verificationId, status) => {
    try {
      await adminApi.decidePropertyVerification(verificationId, { decision: status, reviewNotes: notes, inspectionRequired });
      setSuccess(`Property verification updated to ${status}.`);
      load();
    } catch (err) { setError(err); }
  };

  return (
    <PortalLayout>
      <h1>Property Verification Queue</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <div className="card card-compact" style={{ marginBottom: '16px', display: 'flex', gap: '16px', alignItems: 'center', flexWrap: 'wrap' }}>
        <input className="form-control" style={{ maxWidth: '380px' }} value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Decision notes..." />
        <label style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
          <input type="checkbox" checked={inspectionRequired} onChange={(e) => setInspectionRequired(e.target.checked)} />
          Require Physical Inspection
        </label>
      </div>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Property</th><th>City</th><th>Owner</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {items.length === 0 ? <tr><td colSpan={5}>No property verifications in queue.</td></tr> : items.map((v) => (
              <tr key={v.id}>
                <td><strong>{v.propertyTitle}</strong></td>
                <td>{v.city}</td>
                <td>{v.ownerFullName}</td>
                <td><StatusBadge status={v.verificationStatus} /></td>
                <td style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                  <Link to={`/admin/verifications/${v.id}/communication`} className="btn btn-gold btn-sm">Land Admin Comm</Link>
                  <button type="button" className="btn btn-primary btn-sm" onClick={() => decide(v.id, 'APPROVED')}>Approve</button>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => decide(v.id, 'REJECTED')}>Reject</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminInspectionsPage() {
  const [items, setItems] = useState([]);
  const [assignForm, setAssignForm] = useState({ propertyId: '', inspectorId: '', scheduledAt: '' });
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    inspectionApi.adminList({ page: 0, size: 40 }).then((r) => setItems(r?.data?.items || [])).catch(setError);
  };
  useEffect(load, []);

  const assign = async (e) => {
    e.preventDefault();
    try {
      await inspectionApi.assign({
        propertyId: assignForm.propertyId,
        inspectorId: assignForm.inspectorId,
        scheduledAt: assignForm.scheduledAt ? new Date(assignForm.scheduledAt).toISOString() : null,
      });
      setAssignForm({ propertyId: '', inspectorId: '', scheduledAt: '' });
      setSuccess('Inspector assigned.');
      load();
    } catch (err) { setError(err); }
  };

  return (
    <PortalLayout>
      <h1>Inspection Management</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <form className="card" style={{ marginBottom: '20px' }} onSubmit={assign}>
        <h3>Assign Inspector</h3>
        <div className="grid-4">
          <input className="form-control" placeholder="Property UUID" required value={assignForm.propertyId} onChange={(e) => setAssignForm({ ...assignForm, propertyId: e.target.value })} />
          <input className="form-control" placeholder="Inspector User UUID" required value={assignForm.inspectorId} onChange={(e) => setAssignForm({ ...assignForm, inspectorId: e.target.value })} />
          <input type="datetime-local" className="form-control" value={assignForm.scheduledAt} onChange={(e) => setAssignForm({ ...assignForm, scheduledAt: e.target.value })} />
          <button type="submit" className="btn btn-gold">Assign</button>
        </div>
      </form>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Property</th><th>Inspector</th><th>Result</th><th>Findings</th><th>Updated</th></tr></thead>
          <tbody>
            {items.map((i) => (
              <tr key={i.id}><td>{i.propertyTitle}</td><td>{i.inspectorName}</td><td><StatusBadge status={i.inspectionResult} /></td><td>{i.findings || '—'}</td><td>{formatDate(i.updatedAt)}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminSubscriptionsPage() {
  const [plans, setPlans] = useState([]);
  const [subs, setSubs] = useState([]);
  const [error, setError] = useState(null);

  useEffect(() => {
    adminApi.plans().then((r) => setPlans(r?.data || [])).catch(setError);
    adminApi.subscriptions({ page: 0, size: 30 }).then((r) => setSubs(r?.data?.items || [])).catch(setError);
  }, []);

  return (
    <PortalLayout>
      <h1>Plans & Subscriptions</h1>
      <ErrorBanner error={error} />
      <h3>Subscription Plans</h3>
      <div className="grid-3" style={{ marginBottom: '24px' }}>
        {plans.map((p) => (
          <div key={p.id} className="card card-compact">
            <strong>{p.name}</strong> ({p.billingInterval})
            <div className="kpi-value tabular-nums" style={{ fontSize: '1.3rem' }}>{formatMoney(p.price, p.currency)}</div>
            <div>Max Listings: {p.maxActiveListings}</div>
          </div>
        ))}
      </div>
      <h3>Seller Subscriptions</h3>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Seller</th><th>Plan</th><th>Status</th><th>End Date</th></tr></thead>
          <tbody>
            {subs.map((s) => (
              <tr key={s.id}><td>{s.sellerName || s.ownerFullName}</td><td>{s.planName}</td><td><StatusBadge status={s.subscriptionStatus} /></td><td>{formatDate(s.endDate)}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminPaymentsPage() {
  const [payments, setPayments] = useState([]);
  const [bank, setBank] = useState({ bankName: '', accountHolderName: '', accountNumber: '', telebirrNumber: '', instructions: '', active: true });
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    adminApi.payments({ page: 0, size: 40 }).then((r) => setPayments(r?.data?.items || [])).catch(setError);
    adminApi.bankAccount().then((r) => { if (r?.data) setBank(r.data); }).catch(() => {});
  };
  useEffect(load, []);

  const saveBank = async (e) => {
    e.preventDefault();
    try { await adminApi.updateBankAccount(bank); setSuccess('Bank/Telebirr config saved.'); } catch (err) { setError(err); }
  };

  return (
    <PortalLayout>
      <h1>Payments & Bank Configuration</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <form className="card" style={{ marginBottom: '24px' }} onSubmit={saveBank}>
        <h3>Receiving Bank & Telebirr Account</h3>
        <div className="grid-4">
          <input className="form-control" placeholder="Bank Name" required value={bank.bankName || ''} onChange={(e) => setBank({ ...bank, bankName: e.target.value })} />
          <input className="form-control" placeholder="Account Holder" required value={bank.accountHolderName || ''} onChange={(e) => setBank({ ...bank, accountHolderName: e.target.value })} />
          <input className="form-control" placeholder="Account Number" required value={bank.accountNumber || ''} onChange={(e) => setBank({ ...bank, accountNumber: e.target.value })} />
          <input className="form-control" placeholder="Telebirr Number" value={bank.telebirrNumber || ''} onChange={(e) => setBank({ ...bank, telebirrNumber: e.target.value })} />
        </div>
        <button type="submit" className="btn btn-primary btn-sm" style={{ marginTop: '10px' }}>Save Bank Details</button>
      </form>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Seller</th><th>Amount</th><th>Bank Tx ID</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {payments.map((p) => (
              <tr key={p.id}>
                <td>{p.sellerDisplayName || p.ownerFullName}</td>
                <td className="tabular-nums">{formatMoney(p.amount, p.currency)}</td>
                <td>{p.bankTransactionId || '—'}</td>
                <td><StatusBadge status={p.paymentStatus} /></td>
                <td style={{ display: 'flex', gap: '6px' }}>
                  {p.paymentStatus === 'PENDING_VERIFICATION' && (
                    <>
                      <button type="button" className="btn btn-primary btn-sm" onClick={() => adminApi.verifyPayment(p.id).then(load)}>Verify</button>
                      <button type="button" className="btn btn-danger btn-sm" onClick={() => adminApi.rejectPayment(p.id, 'Receipt mismatch').then(load)}>Reject</button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}

export function AdminReportsPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState(null);

  const load = () => {
    adminApi.reports({ page: 0, size: 40 }).then((r) => setItems(r?.data?.items || [])).catch(setError);
  };
  useEffect(load, []);

  return (
    <PortalLayout>
      <h1>Moderation Reports</h1>
      <ErrorBanner error={error} />
      {items.length === 0 ? <EmptyState title="No reports" /> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Reporter</th><th>Reason</th><th>Status</th><th>Created</th><th>Actions</th></tr></thead>
            <tbody>
              {items.map((r) => (
                <tr key={r.id}>
                  <td>{r.reporterName}</td>
                  <td>{r.reason}</td>
                  <td><StatusBadge status={r.reportStatus} /></td>
                  <td>{formatDate(r.createdAt)}</td>
                  <td style={{ display: 'flex', gap: '6px' }}>
                    {r.reportStatus === 'OPEN' && (
                      <>
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => adminApi.resolveReport(r.id, { status: 'RESOLVED', resolution: 'Reviewed and resolved' }).then(load)}>Resolve</button>
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => adminApi.resolveReport(r.id, { status: 'DISMISSED', resolution: 'No violation found' }).then(load)}>Dismiss</button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </PortalLayout>
  );
}

export function AdminEngagementPage() {
  const [inquiries, setInquiries] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [contactMessages, setContactMessages] = useState([]);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    adminApi.inquiries({ page: 0, size: 20 }).then((r) => setInquiries(r?.data?.items || [])).catch(setError);
    adminApi.appointments({ page: 0, size: 20 }).then((r) => setAppointments(r?.data?.items || [])).catch(setError);
    contactApi.adminList({ page: 0, size: 20 }).then((r) => setContactMessages(r?.data?.items || [])).catch(() => {});
  };

  useEffect(load, []);

  const updateContact = async (id, status) => {
    setError(null);
    setSuccess('');
    try {
      await contactApi.adminUpdate(id, status, '');
      setSuccess(`Contact message marked ${status}.`);
      load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Engagement Overview</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <div className="grid-2" style={{ marginBottom: '24px' }}>
        <div className="card">
          <h3>Recent Inquiries ({inquiries.length})</h3>
          {inquiries.length === 0 ? <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>No inquiries yet.</p> :
            inquiries.map((i) => <div key={i.id} style={{ padding: '6px 0', borderBottom: '1px solid var(--color-border)' }}>{i.propertyTitle} — <StatusBadge status={i.inquiryStatus} /></div>)}
        </div>
        <div className="card">
          <h3>Recent Appointments ({appointments.length})</h3>
          {appointments.length === 0 ? <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>No appointments yet.</p> :
            appointments.map((a) => <div key={a.id} style={{ padding: '6px 0', borderBottom: '1px solid var(--color-border)' }}>{a.propertyTitle} — <StatusBadge status={a.appointmentStatus} /></div>)}
        </div>
      </div>

      <div className="card">
        <h3>Contact Us Messages ({contactMessages.length})</h3>
        {contactMessages.length === 0 ? (
          <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>No Contact Us messages submitted yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Sender</th><th>Subject</th><th>Message</th><th>Status</th><th>Submitted</th><th>Action</th></tr>
              </thead>
              <tbody>
                {contactMessages.map((m) => (
                  <tr key={m.id}>
                    <td><strong>{m.name}</strong><br /><span style={{ fontSize: '0.8rem', color: 'var(--color-text-muted)' }}>{m.email}</span></td>
                    <td>{m.subject}</td>
                    <td style={{ maxWidth: '280px' }}>{m.message}</td>
                    <td><StatusBadge status={m.status} /></td>
                    <td>{formatDate(m.createdAt)}</td>
                    <td style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                      {m.status !== 'IN_REVIEW' && (
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => updateContact(m.id, 'IN_REVIEW')}>Review</button>
                      )}
                      {m.status !== 'RESOLVED' && (
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => updateContact(m.id, 'RESOLVED')}>Resolve</button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </PortalLayout>
  );
}

export function AdminAuditLogsPage() {
  const [items, setItems] = useState([]);
  const [error, setError] = useState(null);

  useEffect(() => {
    adminApi.auditLogs(0, 50).then((r) => setItems(r?.data?.items || [])).catch(setError);
  }, []);

  return (
    <PortalLayout>
      <h1>Audit Logs</h1>
      <ErrorBanner error={error} />
      <div className="table-wrap">
        <table>
          <thead><tr><th>Action</th><th>Entity</th><th>Actor ID</th><th>Timestamp</th></tr></thead>
          <tbody>
            {items.map((l) => (
              <tr key={l.id}><td><strong>{l.action}</strong></td><td>{l.entityType} ({l.entityId})</td><td>{l.actorId || 'System'}</td><td>{formatDate(l.createdAt)}</td></tr>
            ))}
          </tbody>
        </table>
      </div>
    </PortalLayout>
  );
}


export function AdminTransactionsPage() {
  const [transactions, setTransactions] = useState([]);
  const [rate, setRate] = useState('0.02');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    Promise.all([saleApi.adminTransactions(), saleApi.getCommissionRate()])
      .then(([txRes, rateRes]) => {
        setTransactions(txRes?.data || []);
        if (rateRes?.data?.rate != null) setRate(String(rateRes.data.rate));
      })
      .catch(setError);
  };

  useEffect(load, []);

  const saveRate = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess('');
    try {
      await saleApi.updateCommissionRate(Number(rate));
      setSuccess('Commission rate updated.');
      load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Sale Transactions, Commissions & Settlements</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <form className="card card-compact" style={{ marginBottom: '24px', display: 'flex', gap: '12px', alignItems: 'flex-end', flexWrap: 'wrap' }} onSubmit={saveRate}>
        <div className="form-group" style={{ marginBottom: 0 }}>
          <label className="form-label">Sale Commission Rate (decimal, e.g. 0.02 = 2%)</label>
          <input type="number" step="0.005" min="0" max="0.20" className="form-control" value={rate} onChange={(e) => setRate(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary btn-sm">Update Commission Rate</button>
      </form>

      {transactions.length === 0 ? <EmptyState title="No property sale transactions yet" /> : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>Property</th><th>Buyer / Seller</th><th>Sale Price</th><th>Commission</th><th>Est. Proceeds</th><th>Settled</th><th>Payment</th><th>Settlement</th><th>Mode</th><th>Admin Actions</th></tr>
            </thead>
            <tbody>
              {transactions.map((t) => (
                <tr key={t.id}>
                  <td>{t.propertyTitle}</td>
                  <td>{t.buyerName} → {t.sellerName}</td>
                  <td className="tabular-nums">{formatMoney(t.salePrice, 'ETB')}</td>
                  <td className="tabular-nums">{formatMoney(t.commissionAmount, 'ETB')}</td>
                  <td className="tabular-nums">{formatMoney(t.estimatedSellerProceeds, 'ETB')}</td>
                  <td className="tabular-nums">{formatMoney(t.settledAmount, 'ETB')}</td>
                  <td><StatusBadge status={t.paymentStatus} /></td>
                  <td><StatusBadge status={t.settlementStatus} /></td>
                  <td><span className="badge badge-info">{t.paymentMode}</span></td>
                  <td style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                    <Link to={`/transactions/${t.id}`} className="btn btn-outline btn-sm">Review</Link>
                    {t.paymentStatus !== 'CONFIRMED' && (
                      <>
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => saleApi.adminUpdatePaymentStatus(t.id, true, 'Verified').then(() => { setSuccess('Payment confirmed.'); load(); }).catch(setError)}>Confirm Payment</button>
                        <button type="button" className="btn btn-danger btn-sm" onClick={() => saleApi.adminUpdatePaymentStatus(t.id, false, 'Failed').then(() => { setSuccess('Payment marked failed.'); load(); }).catch(setError)}>Fail</button>
                      </>
                    )}
                    {t.paymentStatus === 'CONFIRMED' && t.settlementStatus !== 'SETTLED' && (
                      <button type="button" className="btn btn-gold btn-sm" onClick={() => saleApi.adminSettle(t.id, null, 'Transfer & settlement completed').then(() => { setSuccess('Transfer completed and proceeds settled.'); load(); }).catch(setError)}>Complete & Settle</button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </PortalLayout>
  );
}
