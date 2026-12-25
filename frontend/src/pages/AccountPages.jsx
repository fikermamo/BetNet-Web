import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { engagementApi, favoriteApi, propertyApi, saleApi, userApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { PortalLayout } from '../components/Layout';
import PropertyCard from '../components/PropertyCard';
import { EmptyState, ErrorBanner, FieldError, formatDate, formatMoney, LoadingState, PasswordChecklist, PasswordInput, StatusBadge, SuccessBanner } from '../components/UI';
import { sanitizeNameInput, sanitizePhoneInput, validateEmail, validateEthiopianPhone, validateFullName, validatePassword } from '../utils/validation';

export function DashboardPage() {
  const { user, isSeller, refreshUser } = useAuth();
  const [sellerStats, setSellerStats] = useState(null);
  const [unread, setUnread] = useState(0);
  const [favCount, setFavCount] = useState(0);
  const [purchaseRequests, setPurchaseRequests] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const loadSales = () => {
    saleApi.myBuyerRequests().then((r) => setPurchaseRequests(r?.data || [])).catch(() => {});
    saleApi.buyerTransactions().then((r) => setTransactions(r?.data || [])).catch(() => {});
  };

  useEffect(() => {
    engagementApi.unreadCount().then((r) => setUnread(r?.data?.unreadCount || 0)).catch(() => {});
    favoriteApi.list(0, 1).then((r) => setFavCount(r?.data?.totalElements || 0)).catch(() => {});
    loadSales();
    if (isSeller) {
      propertyApi.sellerStats().then((r) => setSellerStats(r?.data || null)).catch(() => {});
    }
  }, [isSeller]);

  const handleBecomeSeller = async () => {
    setError(null);
    try {
      await userApi.becomeSeller();
      await refreshUser();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Welcome, {user?.fullName}</h1>
      <p style={{ color: 'var(--color-text-muted)' }}>Account status: <StatusBadge status={user?.accountStatus} /></p>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <div className="grid-3" style={{ marginBottom: '24px' }}>
        <div className="kpi-card"><div className="kpi-label">Saved Favorites</div><div className="kpi-value tabular-nums">{favCount}</div></div>
        <div className="kpi-card"><div className="kpi-label">Unread Notifications</div><div className="kpi-value tabular-nums">{unread}</div></div>
        <div className="kpi-card">
          <div className="kpi-label">{isSeller ? 'Published Listings' : 'Purchase Requests'}</div>
          <div className="kpi-value tabular-nums">{isSeller ? (sellerStats?.publishedCount ?? 0) : purchaseRequests.length}</div>
        </div>
      </div>

      {purchaseRequests.length > 0 && (
        <div className="card" style={{ marginBottom: '24px' }}>
          <h3>My Purchase Requests</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Property</th><th>Offered Price</th><th>Conditions</th><th>Status</th><th>Submitted</th></tr>
              </thead>
              <tbody>
                {purchaseRequests.map((pr) => (
                  <tr key={pr.id}>
                    <td><Link to={`/properties/${pr.propertyId}`}>{pr.propertyTitle}</Link></td>
                    <td className="tabular-nums">{formatMoney(pr.offeredPrice, 'ETB')}</td>
                    <td>{pr.conditions || '—'}</td>
                    <td><StatusBadge status={pr.status} /></td>
                    <td>{formatDate(pr.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {transactions.length > 0 && (
        <div className="card" style={{ marginBottom: '24px' }}>
          <h3>My Property Sale Transactions</h3>
          <p style={{ fontSize: '0.84rem', color: 'var(--color-text-muted)', marginTop: 0 }}>
            Demo payments are simulated for testing and do not transfer real funds. Admin verification completes payment and transfer.
          </p>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Property</th><th>Sale Price</th><th>Payment Status</th><th>Transfer / Status</th><th>Mode</th><th>Action</th></tr>
              </thead>
              <tbody>
                {transactions.map((tx) => (
                  <tr key={tx.id}>
                    <td>{tx.propertyTitle}</td>
                    <td className="tabular-nums">{formatMoney(tx.salePrice, 'ETB')}</td>
                    <td><StatusBadge status={tx.paymentStatus} /></td>
                    <td><StatusBadge status={tx.status} /></td>
                    <td><span className="badge badge-info">{tx.paymentMode} MODE</span></td>
                    <td>
                      <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap', alignItems: 'center' }}>
                        <Link to={`/transactions/${tx.id}`} className="btn btn-outline btn-sm">Open Workspace</Link>
                        {(tx.paymentStatus === 'UNPAID' || tx.paymentStatus === 'FAILED') && (
                          <button
                            type="button"
                            className="btn btn-gold btn-sm"
                            onClick={() => saleApi.initiatePayment(tx.id, 'DEMO_GATEWAY', '')
                              .then(() => { setSuccess('Demo payment initiated. Awaiting admin confirmation.'); loadSales(); })
                              .catch(setError)}
                          >
                            Initiate Demo Payment
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {!isSeller && (
        <div className="card" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '16px', flexWrap: 'wrap' }}>
          <div>
            <h3>Want to list properties on Bet Net?</h3>
            <p style={{ margin: 0, color: 'var(--color-text-muted)' }}>Enable your seller role to complete verification and publish listings.</p>
          </div>
          <button type="button" className="btn btn-gold" onClick={handleBecomeSeller}>Become a Seller</button>
        </div>
      )}
    </PortalLayout>
  );
}

export function ProfilePage() {
  const { user, refreshUser } = useAuth();
  const [form, setForm] = useState({ fullName: user?.fullName || '', email: user?.email || '', phone: user?.phone || '' });
  const [pwd, setPwd] = useState({ currentPassword: '', newPassword: '' });
  const [profileErrors, setProfileErrors] = useState({});
  const [pwdErrors, setPwdErrors] = useState({});
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPwd, setSavingPwd] = useState(false);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const saveProfile = async (e) => {
    e.preventDefault();
    if (savingProfile) return;
    const errs = {
      fullName: validateFullName(form.fullName),
      email: validateEmail(form.email, true),
      phone: validateEthiopianPhone(form.phone, false),
    };
    setProfileErrors(errs);
    if (Object.values(errs).some(Boolean)) return;

    setSavingProfile(true);
    setError(null);
    setSuccess('');
    try {
      await userApi.updateMe({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
      });
      await refreshUser();
      setSuccess('Profile updated.');
    } catch (err) {
      setError(err);
    } finally {
      setSavingProfile(false);
    }
  };

  const changePassword = async (e) => {
    e.preventDefault();
    if (savingPwd) return;
    const errs = {
      currentPassword: pwd.currentPassword ? '' : 'Current password is required.',
      newPassword: validatePassword(pwd.newPassword),
    };
    setPwdErrors(errs);
    if (Object.values(errs).some(Boolean)) return;

    setSavingPwd(true);
    setError(null);
    setSuccess('');
    try {
      await userApi.changePassword(pwd);
      setPwd({ currentPassword: '', newPassword: '' });
      setPwdErrors({});
      setSuccess('Password changed.');
    } catch (err) {
      setError(err);
    } finally {
      setSavingPwd(false);
    }
  };

  return (
    <PortalLayout>
      <h1>Profile &amp; Security</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <div className="grid-2">
        <form className="card" onSubmit={saveProfile} noValidate>
          <h3>Personal Information</h3>
          <div className="form-group">
            <label className="form-label">Full Name</label>
            <input
              className={`form-control ${profileErrors.fullName ? 'is-invalid' : ''}`}
              aria-invalid={Boolean(profileErrors.fullName)}
              value={form.fullName}
              onChange={(e) => {
                const val = sanitizeNameInput(e.target.value);
                setForm({ ...form, fullName: val });
                setProfileErrors((p) => ({ ...p, fullName: validateFullName(val) }));
              }}
            />
            <FieldError error={profileErrors.fullName} />
          </div>
          <div className="form-group">
            <label className="form-label">Email</label>
            <input
              type="email"
              className={`form-control ${profileErrors.email ? 'is-invalid' : ''}`}
              aria-invalid={Boolean(profileErrors.email)}
              value={form.email}
              onChange={(e) => {
                const val = e.target.value;
                setForm({ ...form, email: val });
                setProfileErrors((p) => ({ ...p, email: validateEmail(val, true) }));
              }}
            />
            <FieldError error={profileErrors.email} />
          </div>
          <div className="form-group">
            <label className="form-label">Phone</label>
            <input
              className={`form-control ${profileErrors.phone ? 'is-invalid' : ''}`}
              aria-invalid={Boolean(profileErrors.phone)}
              placeholder="09XXXXXXXX, 07XXXXXXXX, or +251..."
              value={form.phone}
              onChange={(e) => {
                const val = sanitizePhoneInput(e.target.value);
                setForm({ ...form, phone: val });
                setProfileErrors((p) => ({ ...p, phone: validateEthiopianPhone(val, false) }));
              }}
            />
            <FieldError error={profileErrors.phone} />
          </div>
          <button type="submit" className="btn btn-primary" disabled={savingProfile}>
            {savingProfile ? 'Saving...' : 'Save Changes'}
          </button>
        </form>
        <form className="card" onSubmit={changePassword} noValidate>
          <h3>Change Password</h3>
          <div className="form-group">
            <label className="form-label">Current Password</label>
            <PasswordInput
              required
              value={pwd.currentPassword}
              onChange={(e) => {
                const val = e.target.value;
                setPwd({ ...pwd, currentPassword: val });
                setPwdErrors((p) => ({ ...p, currentPassword: val ? '' : 'Current password is required.' }));
              }}
            />
            <FieldError error={pwdErrors.currentPassword} />
          </div>
          <div className="form-group">
            <label className="form-label">New Password</label>
            <PasswordInput
              required
              value={pwd.newPassword}
              onChange={(e) => {
                const val = e.target.value;
                setPwd({ ...pwd, newPassword: val });
                setPwdErrors((p) => ({ ...p, newPassword: validatePassword(val) }));
              }}
            />
            <FieldError error={pwdErrors.newPassword} />
            <PasswordChecklist password={pwd.newPassword} />
          </div>
          <button type="submit" className="btn btn-outline" disabled={savingPwd}>
            {savingPwd ? 'Updating...' : 'Update Password'}
          </button>
        </form>
      </div>
    </PortalLayout>
  );
}

export function FavoritesPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = () => {
    setLoading(true);
    favoriteApi.list(0, 50)
      .then((res) => setItems(res?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };

  useEffect(load, []);

  const removeFav = async (propertyId) => {
    await favoriteApi.remove(propertyId);
    load();
  };

  return (
    <PortalLayout>
      <h1>Saved Favorites</h1>
      <ErrorBanner error={error} />
      {loading ? <LoadingState /> : items.length === 0 ? (
        <EmptyState title="No saved properties" description="Save properties while browsing to compare them here." action={<Link to="/properties" className="btn btn-primary btn-sm">Browse Properties</Link>} />
      ) : (
        <div className="grid-3">
          {items.map((fav) => (
            <PropertyCard
              key={fav.propertyId}
              property={fav.property || { id: fav.propertyId, title: fav.propertyTitle, price: fav.price, currency: fav.currency, city: fav.city, primaryImageId: fav.primaryImageId }}
              isFavorite
              onToggleFavorite={(id) => removeFav(id)}
            />
          ))}
        </div>
      )}
    </PortalLayout>
  );
}

export function InquiriesPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = () => {
    setLoading(true);
    engagementApi.myInquiries({ page: 0, size: 30 })
      .then((r) => setItems(r?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };
  useEffect(load, []);

  return (
    <PortalLayout>
      <h1>My Inquiries</h1>
      <ErrorBanner error={error} />
      {loading ? <LoadingState /> : items.length === 0 ? (
        <EmptyState
          title="You haven't sent any inquiries yet"
          description="Explore available properties and contact verified sellers directly from any listing page."
          action={<Link to="/properties" className="btn btn-primary btn-sm">Explore Properties</Link>}
        />
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Property</th><th>Subject</th><th>Counterparty</th><th>Status</th><th>Updated</th><th>Action</th></tr></thead>
            <tbody>
              {items.map((inq) => (
                <tr key={inq.id}>
                  <td><Link to={`/properties/${inq.propertyId}`}>{inq.propertyTitle}</Link></td>
                  <td>{inq.subject}</td>
                  <td>{inq.sellerName} / {inq.buyerName}</td>
                  <td><StatusBadge status={inq.inquiryStatus} /></td>
                  <td>{formatDate(inq.updatedAt)}</td>
                  <td><Link to={`/messages?conversationId=${inq.conversationId}`} className="btn btn-outline btn-sm">Open Chat</Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </PortalLayout>
  );
}

export function MessagesPage() {
  const [conversations, setConversations] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [messages, setMessages] = useState([]);
  const [draft, setDraft] = useState('');
  const [error, setError] = useState(null);

  useEffect(() => {
    engagementApi.conversations(0, 30)
      .then((r) => {
        const list = r?.data?.items || [];
        setConversations(list);
        if (list.length > 0 && !selectedId) setSelectedId(list[0].conversationId);
      })
      .catch(setError);
  }, []);

  useEffect(() => {
    if (!selectedId) return;
    engagementApi.messages(selectedId)
      .then((r) => setMessages(r?.data || []))
      .catch(setError);
  }, [selectedId]);

  const send = async (e) => {
    e.preventDefault();
    if (!draft.trim() || !selectedId) return;
    try {
      await engagementApi.sendMessage(selectedId, draft.trim());
      setDraft('');
      const r = await engagementApi.messages(selectedId);
      setMessages(r?.data || []);
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Messages Inbox</h1>
      <ErrorBanner error={error} />
      <div className="messages-layout">
        <div className="card card-compact">
          {conversations.length === 0 ? <p style={{ color: 'var(--color-text-muted)' }}>No conversations yet.</p> : conversations.map((c) => (
            <button
              key={c.conversationId}
              type="button"
              onClick={() => setSelectedId(c.conversationId)}
              className={`btn ${selectedId === c.conversationId ? 'btn-primary' : 'btn-outline'} btn-sm`}
              style={{ width: '100%', justifyContent: 'flex-start', marginBottom: '6px', textAlign: 'left' }}
            >
              {c.propertyTitle}
            </button>
          ))}
        </div>
        <div className="card">
          <div style={{ maxHeight: '360px', overflowY: 'auto', marginBottom: '14px', display: 'flex', flexDirection: 'column', gap: '8px' }}>
            {messages.map((m) => (
              <div key={m.id} style={{ padding: '10px', borderRadius: '8px', background: 'var(--color-bg)' }}>
                <div style={{ fontSize: '0.8rem', fontWeight: 700 }}>{m.senderName} · {formatDate(m.sentAt)}</div>
                <div>{m.content}</div>
              </div>
            ))}
          </div>
          {selectedId && (
            <form onSubmit={send} style={{ display: 'flex', gap: '8px' }}>
              <input className="form-control" placeholder="Write a message..." value={draft} onChange={(e) => setDraft(e.target.value)} />
              <button type="submit" className="btn btn-gold">Send</button>
            </form>
          )}
        </div>
      </div>
    </PortalLayout>
  );
}

export function AppointmentsPage() {
  const { user } = useAuth();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = () => {
    setLoading(true);
    engagementApi.myAppointments({ page: 0, size: 30 })
      .then((r) => setItems(r?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };
  useEffect(load, []);

  const act = async (fn) => {
    try { await fn(); load(); } catch (err) { setError(err); }
  };

  return (
    <PortalLayout>
      <h1>Viewing Appointments</h1>
      <ErrorBanner error={error} />
      {loading ? <LoadingState /> : items.length === 0 ? (
        <EmptyState
          title="No viewing appointments yet"
          description="Request a property viewing when sending an inquiry on any verified listing."
          action={<Link to="/properties" className="btn btn-primary btn-sm">Browse Properties</Link>}
        />
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Property</th><th>Requested Time</th><th>Location</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {items.map((a) => (
                <tr key={a.id}>
                  <td>{a.propertyTitle}</td>
                  <td>{formatDate(a.requestedStartAt)}</td>
                  <td>{a.meetingLocation || '—'}</td>
                  <td><StatusBadge status={a.appointmentStatus} /></td>
                  <td style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                    {user?.id === a.sellerOwnerUserId && a.appointmentStatus === 'REQUESTED' && (
                      <>
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => act(() => engagementApi.respondAppointment(a.id, { status: 'CONFIRMED', sellerResponse: 'Confirmed' }))}>Confirm</button>
                        <button type="button" className="btn btn-danger btn-sm" onClick={() => act(() => engagementApi.respondAppointment(a.id, { status: 'DECLINED', sellerResponse: 'Unavailable' }))}>Decline</button>
                      </>
                    )}
                    {['REQUESTED', 'CONFIRMED'].includes(a.appointmentStatus) && (
                      <button type="button" className="btn btn-outline btn-sm" onClick={() => act(() => engagementApi.cancelAppointment(a.id))}>Cancel</button>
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

export function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = () => {
    setLoading(true);
    engagementApi.notifications(false, 0, 50)
      .then((r) => setItems(r?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };
  useEffect(load, []);

  return (
    <PortalLayout>
      <div className="section-header">
        <h1>Notifications</h1>
        <button type="button" className="btn btn-outline btn-sm" onClick={() => engagementApi.markAllNotificationsRead().then(load)}>
          Mark All Read
        </button>
      </div>
      <ErrorBanner error={error} />
      {loading ? <LoadingState /> : items.length === 0 ? (
        <EmptyState
          title="No notifications yet"
          description="Updates on your inquiries, viewing appointments, and verification decisions will appear here."
        />
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
          {items.map((n) => (
            <div key={n.id} className="card card-compact" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '12px' }}>
              <div>
                <strong>{n.title}</strong> {!n.read && <span className="badge badge-info">NEW</span>}
                <div style={{ color: 'var(--color-text-muted)', fontSize: '0.9rem' }}>{n.message}</div>
                <div style={{ fontSize: '0.78rem', color: 'var(--color-text-muted)' }}>{formatDate(n.createdAt)}</div>
              </div>
              {!n.read && (
                <button type="button" className="btn btn-outline btn-sm" onClick={() => engagementApi.markNotificationRead(n.id).then(load)}>
                  Mark Read
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </PortalLayout>
  );
}

export function ReportSubmitPage() {
  const [form, setForm] = useState({ propertyId: '', reportedUserId: '', reason: '', description: '' });
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess('');
    try {
      await engagementApi.submitReport({
        propertyId: form.propertyId || null,
        reportedUserId: form.reportedUserId || null,
        reason: form.reason,
        description: form.description,
      });
      setForm({ propertyId: '', reportedUserId: '', reason: '', description: '' });
      setSuccess('Report submitted for moderation review.');
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Submit Moderation Report</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      <form className="card" style={{ maxWidth: '640px' }} onSubmit={handleSubmit}>
        <div className="form-group"><label className="form-label">Property ID (optional UUID)</label><input className="form-control" value={form.propertyId} onChange={(e) => setForm({ ...form, propertyId: e.target.value })} /></div>
        <div className="form-group"><label className="form-label">Reported User ID (optional UUID)</label><input className="form-control" value={form.reportedUserId} onChange={(e) => setForm({ ...form, reportedUserId: e.target.value })} /></div>
        <div className="form-group"><label className="form-label">Reason</label><input className="form-control" required value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} /></div>
        <div className="form-group"><label className="form-label">Description</label><textarea className="form-control" rows={4} required value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></div>
        <button type="submit" className="btn btn-primary">Submit Report</button>
      </form>
    </PortalLayout>
  );
}
