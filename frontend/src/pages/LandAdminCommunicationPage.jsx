import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Mail, Phone, Building2, FileText, Paperclip, Reply, Plus } from 'lucide-react';
import { adminApi, landAdminApi, propertyApi } from '../api/services';
import { PortalLayout } from '../components/Layout';
import { EmptyState, ErrorBanner, formatDate, LoadingState, StatusBadge, SuccessBanner } from '../components/UI';

export default function LandAdminCommunicationPage() {
  const { verificationId } = useParams();
  const [detail, setDetail] = useState(null);
  const [offices, setOffices] = useState([]);
  const [timeline, setTimeline] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const [filters, setFilters] = useState({ search: '', channel: '', status: '' });
  const [activeTab, setActiveTab] = useState('email'); // 'email' | 'manual' | 'office'

  const [emailForm, setEmailForm] = useState({
    officeId: '',
    subject: 'Official Ownership Verification Request',
    body: '',
    threadId: '',
    inReplyToMessageId: '',
    propertyDocumentIds: [],
    adminConfirmed: false,
  });
  const [emailFiles, setEmailFiles] = useState([]);

  const [manualForm, setManualForm] = useState({
    officeId: '',
    channel: 'PHONE_CALL',
    direction: 'OUTBOUND',
    subject: '',
    body: '',
    officialName: '',
    department: '',
    referenceNumber: '',
    contactedAt: '',
    propertyDocumentIds: [],
  });
  const [manualFiles, setManualFiles] = useState([]);

  const [officeForm, setOfficeForm] = useState({
    officeName: '',
    region: 'Addis Ababa',
    city: 'Addis Ababa',
    subCity: '',
    department: '',
    officialEmail: '',
    emailVerified: false,
    acceptsEmail: false,
    phone: '',
    physicalAddress: '',
    notes: '',
    active: true,
  });

  const loadAll = async () => {
    setLoading(true);
    setError(null);
    try {
      const [detRes, offRes, timeRes] = await Promise.all([
        adminApi.verificationDetail(verificationId),
        landAdminApi.offices({ activeOnly: false }),
        landAdminApi.timeline(verificationId, filters),
      ]);
      setDetail(detRes?.data || null);
      const offList = offRes?.data || [];
      setOffices(offList);
      setTimeline(timeRes?.data || []);
      if (offList.length > 0 && !emailForm.officeId) {
        setEmailForm((f) => ({ ...f, officeId: offList[0].id }));
      }
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadAll(); }, [verificationId]);

  const reloadTimeline = async (nextFilters = filters) => {
    try {
      const res = await landAdminApi.timeline(verificationId, nextFilters);
      setTimeline(res?.data || []);
    } catch (err) {
      setError(err);
    }
  };

  const selectedOffice = offices.find((o) => o.id === emailForm.officeId) || null;
  const propertyDocs = detail?.documents || [];

  const toggleDocSelection = (docId, setter) => {
    setter((prev) => {
      const exists = prev.propertyDocumentIds.includes(docId);
      return {
        ...prev,
        propertyDocumentIds: exists
          ? prev.propertyDocumentIds.filter((id) => id !== docId)
          : [...prev.propertyDocumentIds, docId],
      };
    });
  };

  const handleSendEmail = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess('');
    try {
      const res = await landAdminApi.sendEmail(verificationId, emailForm, emailFiles);
      const comm = res?.data;
      if (comm?.status === 'FAILED') {
        setError(`Email recorded as FAILED: ${comm.failureReason}`);
      } else {
        setSuccess('Official ownership verification email sent and logged.');
      }
      setEmailForm((f) => ({
        ...f,
        body: '',
        threadId: '',
        inReplyToMessageId: '',
        adminConfirmed: false,
      }));
      setEmailFiles([]);
      await reloadTimeline();
    } catch (err) {
      setError(err);
    }
  };

  const handleRecordManual = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess('');
    try {
      const payload = {
        ...manualForm,
        officeId: manualForm.officeId || null,
        contactedAt: manualForm.contactedAt ? new Date(manualForm.contactedAt).toISOString() : null,
      };
      await landAdminApi.recordManual(verificationId, payload, manualFiles);
      setManualForm((f) => ({
        ...f,
        subject: '',
        body: '',
        officialName: '',
        department: '',
        referenceNumber: '',
        contactedAt: '',
        propertyDocumentIds: [],
      }));
      setManualFiles([]);
      setSuccess('Manual communication logged to timeline.');
      await reloadTimeline();
    } catch (err) {
      setError(err);
    }
  };

  const handleCreateOffice = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess('');
    try {
      const res = await landAdminApi.createOffice(officeForm);
      const created = res?.data;
      setOffices((prev) => [...prev, created]);
      setEmailForm((f) => ({ ...f, officeId: created.id }));
      setOfficeForm({
        officeName: '', region: 'Addis Ababa', city: 'Addis Ababa', subCity: '',
        department: '', officialEmail: '', emailVerified: false, acceptsEmail: false,
        phone: '', physicalAddress: '', notes: '', active: true,
      });
      setSuccess('Land administration office registered.');
      setActiveTab('email');
    } catch (err) {
      setError(err);
    }
  };

  const startReply = (comm) => {
    setActiveTab('email');
    setEmailForm((f) => ({
      ...f,
      officeId: comm.officeId || f.officeId,
      threadId: comm.threadId || '',
      inReplyToMessageId: comm.messageIdHeader || '',
      subject: comm.subject?.startsWith('Re:') ? comm.subject : `Re: ${comm.subject || 'Ownership Verification'}`,
      adminConfirmed: false,
    }));
  };

  return (
    <PortalLayout>
      <div className="section-header">
        <div>
          <h1>Ethiopian Land Administration Communication</h1>
          <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
            Official correspondence & manual verification tracking for{' '}
            <strong>{detail?.title || verificationId}</strong>
          </p>
        </div>
        <Link to="/admin/verifications" className="btn btn-outline btn-sm">
          Back to Verification Queue
        </Link>
      </div>

      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <div className="alert alert-info">
        <strong>Separation of Decision Rule:</strong> Official office replies and manual records inform your review,
        but final property ownership approval or rejection must be explicitly recorded in the Verification Queue.
      </div>

      {loading ? (
        <LoadingState />
      ) : (
        <>
          {detail && (
            <div className="card card-compact" style={{ marginBottom: '20px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '12px' }}>
                <div>
                  <strong>{detail.title}</strong> · {detail.city} {detail.subCity ? `(${detail.subCity})` : ''}
                  <div style={{ fontSize: '0.86rem', color: 'var(--color-text-muted)' }}>
                    Seller: {detail.sellerName} · Verification Status:{' '}
                    <StatusBadge status={detail.latestVerificationStatus || 'PENDING'} />
                  </div>
                </div>
                <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                  {propertyDocs.map((d) => (
                    <a
                      key={d.id}
                      href={propertyApi.documentDownloadUrl(d.id)}
                      target="_blank"
                      rel="noreferrer"
                      className="btn btn-outline btn-sm"
                    >
                      <FileText size={14} /> {d.documentType}: {d.originalFilename}
                    </a>
                  ))}
                </div>
              </div>
            </div>
          )}

          <div style={{ display: 'flex', gap: '8px', marginBottom: '16px', flexWrap: 'wrap' }}>
            <button type="button" className={`btn ${activeTab === 'email' ? 'btn-primary' : 'btn-outline'} btn-sm`} onClick={() => setActiveTab('email')}>
              <Mail size={15} /> Compose Official Email
            </button>
            <button type="button" className={`btn ${activeTab === 'manual' ? 'btn-primary' : 'btn-outline'} btn-sm`} onClick={() => setActiveTab('manual')}>
              <Phone size={15} /> Record Manual Communication
            </button>
            <button type="button" className={`btn ${activeTab === 'office' ? 'btn-primary' : 'btn-outline'} btn-sm`} onClick={() => setActiveTab('office')}>
              <Plus size={15} /> Register Land Office
            </button>
          </div>

          {activeTab === 'email' && (
            <form className="card" style={{ marginBottom: '24px' }} onSubmit={handleSendEmail}>
              <h3>Send Official Verification Email</h3>
              <div className="form-group">
                <label className="form-label">Responsible Ethiopian Land Administration Office</label>
                <select
                  className="form-control"
                  required
                  value={emailForm.officeId}
                  onChange={(e) => setEmailForm({ ...emailForm, officeId: e.target.value })}
                >
                  <option value="">-- Select verified land office --</option>
                  {offices.filter((o) => o.active).map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.officeName} ({o.city}{o.subCity ? ` / ${o.subCity}` : ''})
                    </option>
                  ))}
                </select>
                {selectedOffice && (
                  <div style={{ marginTop: '6px', fontSize: '0.86rem', display: 'flex', gap: '8px', flexWrap: 'wrap', alignItems: 'center' }}>
                    <span>Email: <code>{selectedOffice.officialEmail || 'None'}</code></span>
                    <StatusBadge status={selectedOffice.emailVerified ? 'APPROVED' : 'PENDING'} />
                    {!selectedOffice.acceptsEmail && (
                      <span className="badge badge-warning">Offline Only — Does Not Accept Email</span>
                    )}
                    {selectedOffice.phone && <span>Phone: {selectedOffice.phone}</span>}
                  </div>
                )}
              </div>

              {emailForm.threadId && (
                <div className="alert alert-info" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span>Replying in thread <code>{emailForm.threadId}</code></span>
                  <button type="button" className="btn btn-outline btn-sm" onClick={() => setEmailForm((f) => ({ ...f, threadId: '', inReplyToMessageId: '' }))}>
                    New Thread
                  </button>
                </div>
              )}

              <div className="form-group">
                <label className="form-label">Subject</label>
                <input className="form-control" required value={emailForm.subject} onChange={(e) => setEmailForm({ ...emailForm, subject: e.target.value })} />
              </div>

              <div className="form-group">
                <label className="form-label">Official Request Body</label>
                <textarea className="form-control" rows={5} required placeholder="Include parcel/title deed number, owner name, and specific authenticity confirmation requested..." value={emailForm.body} onChange={(e) => setEmailForm({ ...emailForm, body: e.target.value })} />
              </div>

              {propertyDocs.length > 0 && (
                <div className="form-group">
                  <label className="form-label">Attach Property Ownership Certificates</label>
                  <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap' }}>
                    {propertyDocs.map((d) => (
                      <label key={d.id} style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', fontSize: '0.88rem' }}>
                        <input
                          type="checkbox"
                          checked={emailForm.propertyDocumentIds.includes(d.id)}
                          onChange={() => toggleDocSelection(d.id, setEmailForm)}
                        />
                        {d.documentType} ({d.originalFilename})
                      </label>
                    ))}
                  </div>
                </div>
              )}

              <div className="form-group">
                <label className="form-label">Upload Additional Supporting Documents (PDF/PNG/JPG, max 10 MB)</label>
                <input type="file" multiple accept=".pdf,.png,.jpg,.jpeg" className="form-control" onChange={(e) => setEmailFiles(Array.from(e.target.files || []))} />
              </div>

              <div className="form-group">
                <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', fontWeight: 600 }}>
                  <input
                    type="checkbox"
                    checked={emailForm.adminConfirmed}
                    onChange={(e) => setEmailForm({ ...emailForm, adminConfirmed: e.target.checked })}
                  />
                  I confirm the recipient office contact information is verified and authorize sending this official request.
                </label>
              </div>

              <button
                type="submit"
                className="btn btn-gold"
                disabled={!emailForm.adminConfirmed || !selectedOffice?.emailVerified || !selectedOffice?.acceptsEmail}
              >
                <Mail size={16} /> Send Official Verification Email
              </button>
            </form>
          )}

          {activeTab === 'manual' && (
            <form className="card" style={{ marginBottom: '24px' }} onSubmit={handleRecordManual}>
              <h3>Record Telephone Call, Office Visit, or Submitted Letter</h3>
              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label">Channel</label>
                  <select className="form-control" value={manualForm.channel} onChange={(e) => setManualForm({ ...manualForm, channel: e.target.value })}>
                    <option value="PHONE_CALL">Telephone Call</option>
                    <option value="OFFICE_VISIT">Physical Office Visit</option>
                    <option value="SUBMITTED_LETTER">Submitted / Received Letter</option>
                    <option value="OTHER_OFFLINE">Other Offline Response</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Direction</label>
                  <select className="form-control" value={manualForm.direction} onChange={(e) => setManualForm({ ...manualForm, direction: e.target.value })}>
                    <option value="OUTBOUND">Outbound (Bet Net contacted office)</option>
                    <option value="INBOUND">Inbound (Office responded)</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Land Office (optional)</label>
                  <select className="form-control" value={manualForm.officeId} onChange={(e) => setManualForm({ ...manualForm, officeId: e.target.value })}>
                    <option value="">-- Select office --</option>
                    {offices.map((o) => <option key={o.id} value={o.id}>{o.officeName}</option>)}
                  </select>
                </div>
                <div className="form-group"><label className="form-label">Official Name</label><input className="form-control" value={manualForm.officialName} onChange={(e) => setManualForm({ ...manualForm, officialName: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Department</label><input className="form-control" value={manualForm.department} onChange={(e) => setManualForm({ ...manualForm, department: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Letter / Case Reference #</label><input className="form-control" value={manualForm.referenceNumber} onChange={(e) => setManualForm({ ...manualForm, referenceNumber: e.target.value })} /></div>
              </div>
              <div className="grid-2">
                <div className="form-group"><label className="form-label">Summary Subject</label><input className="form-control" required value={manualForm.subject} onChange={(e) => setManualForm({ ...manualForm, subject: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Contact Date & Time</label><input type="datetime-local" className="form-control" value={manualForm.contactedAt} onChange={(e) => setManualForm({ ...manualForm, contactedAt: e.target.value })} /></div>
              </div>
              <div className="form-group"><label className="form-label">Notes & Official Response Summary</label><textarea className="form-control" rows={4} required value={manualForm.body} onChange={(e) => setManualForm({ ...manualForm, body: e.target.value })} /></div>
              <div className="form-group"><label className="form-label">Supporting Evidence / Scanned Letter (PDF/PNG/JPG)</label><input type="file" multiple accept=".pdf,.png,.jpg,.jpeg" className="form-control" onChange={(e) => setManualFiles(Array.from(e.target.files || []))} /></div>
              <button type="submit" className="btn btn-primary">Record Communication</button>
            </form>
          )}

          {activeTab === 'office' && (
            <form className="card" style={{ marginBottom: '24px' }} onSubmit={handleCreateOffice}>
              <h3><Building2 size={18} style={{ verticalAlign: 'middle', marginRight: '6px' }} />Register Verified Ethiopian Land Administration Office</h3>
              <p style={{ color: 'var(--color-text-muted)', fontSize: '0.88rem' }}>
                Only enter verified official contact details. Unverified or offline-only offices cannot receive outbound emails.
              </p>
              <div className="grid-3">
                <div className="form-group"><label className="form-label">Office Name</label><input className="form-control" required value={officeForm.officeName} onChange={(e) => setOfficeForm({ ...officeForm, officeName: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Region</label><input className="form-control" required value={officeForm.region} onChange={(e) => setOfficeForm({ ...officeForm, region: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">City</label><input className="form-control" required value={officeForm.city} onChange={(e) => setOfficeForm({ ...officeForm, city: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Sub-City / Woreda</label><input className="form-control" value={officeForm.subCity} onChange={(e) => setOfficeForm({ ...officeForm, subCity: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Department</label><input className="form-control" value={officeForm.department} onChange={(e) => setOfficeForm({ ...officeForm, department: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Official Email</label><input type="email" className="form-control" value={officeForm.officialEmail} onChange={(e) => setOfficeForm({ ...officeForm, officialEmail: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Phone</label><input className="form-control" value={officeForm.phone} onChange={(e) => setOfficeForm({ ...officeForm, phone: e.target.value })} /></div>
                <div className="form-group"><label className="form-label">Physical Address</label><input className="form-control" value={officeForm.physicalAddress} onChange={(e) => setOfficeForm({ ...officeForm, physicalAddress: e.target.value })} /></div>
              </div>
              <div style={{ display: 'flex', gap: '16px', marginBottom: '14px', flexWrap: 'wrap' }}>
                <label style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                  <input type="checkbox" checked={officeForm.acceptsEmail} onChange={(e) => setOfficeForm({ ...officeForm, acceptsEmail: e.target.checked })} />
                  Accepts Official Email
                </label>
                <label style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                  <input type="checkbox" checked={officeForm.emailVerified} onChange={(e) => setOfficeForm({ ...officeForm, emailVerified: e.target.checked })} />
                  Official Email Verified
                </label>
              </div>
              <button type="submit" className="btn btn-primary">Save Office</button>
            </form>
          )}

          <div className="section-header" style={{ marginBottom: '12px' }}>
            <h2>Communication History ({timeline.length})</h2>
            <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', flex: '1 1 auto' }}>
              <input className="form-control" style={{ flex: '1 1 180px', minWidth: 0 }} placeholder="Search timeline..." value={filters.search} onChange={(e) => setFilters({ ...filters, search: e.target.value })} />
              <select className="form-control" style={{ flex: '1 1 150px', minWidth: 0 }} value={filters.channel} onChange={(e) => setFilters({ ...filters, channel: e.target.value })}>
                <option value="">All Channels</option>
                <option value="EMAIL">Email</option>
                <option value="PHONE_CALL">Phone Call</option>
                <option value="OFFICE_VISIT">Office Visit</option>
                <option value="SUBMITTED_LETTER">Submitted Letter</option>
              </select>
              <select className="form-control" style={{ flex: '1 1 130px', minWidth: 0 }} value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
                <option value="">All Statuses</option>
                <option value="SENT">Sent</option>
                <option value="RECEIVED">Received</option>
                <option value="FAILED">Failed</option>
                <option value="LOGGED">Logged</option>
              </select>
              <button type="button" className="btn btn-outline btn-sm" onClick={() => reloadTimeline(filters)}>Filter</button>
            </div>
          </div>

          {timeline.length === 0 ? (
            <EmptyState title="No communications recorded yet" description="Send an official verification email or log a manual office contact above." />
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {timeline.map((c) => (
                <div key={c.id} className="card card-compact">
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start', gap: '12px', flexWrap: 'wrap' }}>
                    <div>
                      <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap', marginBottom: '4px' }}>
                        <span className="badge badge-info">{c.direction}</span>
                        <span className="badge badge-neutral">{c.channel.replace(/_/g, ' ')}</span>
                        <StatusBadge status={c.status} />
                      </div>
                      <strong>{c.subject}</strong>
                      <div style={{ fontSize: '0.84rem', color: 'var(--color-text-muted)' }}>
                        {c.officeName ? `Office: ${c.officeName} · ` : ''}
                        {c.recipientEmail ? `To: ${c.recipientEmail} · ` : ''}
                        {c.senderEmail ? `From: ${c.senderEmail} · ` : ''}
                        {c.officialName ? `Official: ${c.officialName} · ` : ''}
                        {c.referenceNumber ? `Ref: ${c.referenceNumber} · ` : ''}
                        Admin: {c.adminName} · {formatDate(c.contactedAt)}
                      </div>
                    </div>
                    {c.channel === 'EMAIL' && (
                      <button type="button" className="btn btn-outline btn-sm" onClick={() => startReply(c)}>
                        <Reply size={14} /> Reply
                      </button>
                    )}
                  </div>
                  <p style={{ whiteSpace: 'pre-line', margin: '10px 0 6px' }}>{c.body}</p>
                  {c.failureReason && (
                    <div className="alert alert-error" style={{ marginBottom: '6px' }}>
                      Delivery failure: {c.failureReason}
                    </div>
                  )}
                  {c.attachments?.length > 0 && (
                    <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginTop: '8px' }}>
                      {c.attachments.map((att) => (
                        <a
                          key={att.index}
                          href={landAdminApi.attachmentUrl(c.id, att.index)}
                          target="_blank"
                          rel="noreferrer"
                          className="btn btn-outline btn-sm"
                        >
                          <Paperclip size={13} /> {att.originalFilename}
                        </a>
                      ))}
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </>
      )}
    </PortalLayout>
  );
}
