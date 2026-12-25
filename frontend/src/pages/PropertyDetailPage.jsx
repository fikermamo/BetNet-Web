import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Heart, MapPin, ShieldCheck, Calendar, MessageSquare, Phone, Send } from 'lucide-react';
import { engagementApi, favoriteApi, propertyApi, agreementApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import AgreementModal from '../components/AgreementModal';
import PropertyCard from '../components/PropertyCard';
import { ErrorBanner, FieldError, formatMoney, LoadingState, StatusBadge, SuccessBanner } from '../components/UI';
import { validateFutureDateTime, validateRequiredText } from '../utils/validation';

export default function PropertyDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const [property, setProperty] = useState(null);
  const [similar, setSimilar] = useState([]);
  const [activeImage, setActiveImage] = useState(0);
  const [isFav, setIsFav] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const [subject, setSubject] = useState('Property Inquiry');
  const [message, setMessage] = useState('');
  const [apptStart, setApptStart] = useState('');
  const [apptLocation, setApptLocation] = useState('');
  const [showPhone, setShowPhone] = useState(false);
  const [showTourBooking, setShowTourBooking] = useState(false);
  const [showAgreementModal, setShowAgreementModal] = useState(false);
  const [inquiryErrors, setInquiryErrors] = useState({});

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    (async () => {
      try {
        const [detailRes, simRes] = await Promise.all([
          propertyApi.detail(id),
          propertyApi.similar(id).catch(() => ({ data: [] })),
        ]);
        if (!active) return;
        const prop = detailRes?.data || null;
        setProperty(prop);
        if (prop?.title) {
          const propTitle = prop.summary?.title || prop.title || 'this property';
          setMessage((prev) => prev || `Hi, I'm interested in "${propTitle}". Is it still available?`);
        }
        setSimilar(simRes?.data || []);
        setActiveImage(0);
        if (user) {
          const favRes = await favoriteApi.list(0, 100).catch(() => null);
          if (active && favRes?.data?.items) {
            setIsFav(favRes.data.items.some((f) => f.propertyId === id));
          }
        }
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => { active = false; };
  }, [id, user]);

  const toggleFavorite = async () => {
    if (!user) return navigate('/login');
    if (isFav) {
      await favoriteApi.remove(id);
      setIsFav(false);
    } else {
      await favoriteApi.add(id);
      setIsFav(true);
    }
  };

  const submitInquiryAction = async () => {
    setError(null);
    setSuccess('');
    try {
      const res = await engagementApi.createInquiry({ propertyId: id, subject, initialMessage: message });
      setMessage('');
      setSuccess('Inquiry sent! Redirecting or check your Messages inbox.');
      if (apptStart && res?.data?.id) {
        const startIso = new Date(apptStart).toISOString();
        const endIso = new Date(new Date(apptStart).getTime() + 60 * 60 * 1000).toISOString();
        await engagementApi.createAppointment({
          inquiryId: res.data.id,
          requestedStartAt: startIso,
          requestedEndAt: endIso,
          meetingLocation: apptLocation || summary.city || property.city,
        });
        setSuccess('Inquiry and viewing appointment request sent!');
      }
    } catch (err) {
      setError(err);
    }
  };

  const handleInquiry = async (e) => {
    e.preventDefault();
    if (!user) return navigate('/login');
    const errs = {
      message: validateRequiredText(message, 'Message', { min: 5, max: 2000 }),
      apptStart: showTourBooking ? validateFutureDateTime(apptStart, 'Preferred viewing date & time', true) : '',
    };
    setInquiryErrors(errs);
    if (errs.message || errs.apptStart) return;

    setError(null);
    try {
      const statusRes = await agreementApi.status('BUYER');
      if (!statusRes?.data?.accepted) {
        setShowAgreementModal(true);
        return;
      }
    } catch {
      setShowAgreementModal(true);
      return;
    }
    await submitInquiryAction();
  };

  if (loading) return <div className="container page-section"><LoadingState /></div>;
  if (error && !property) return <div className="container page-section"><ErrorBanner error={error} /></div>;
  if (!property) return null;

  const summary = property.summary || property;
  const verifStatus = property.latestVerification?.verificationStatus || summary.verificationStatus || 'NOT_SUBMITTED';
  const images = property.images || [];
  const mainImg = images[activeImage]
    ? propertyApi.imageUrl(images[activeImage].id)
    : '/images/interior-luxury-suite.jpg';
  const fullLocation = [
    property.addressDetails,
    summary.neighborhood,
    summary.subCity,
    summary.city,
    property.region,
    property.country,
  ].filter(Boolean).join(', ');

  return (
    <div className="container page-section">
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <div className="detail-layout">
        <div>
          <div className="card card-compact" style={{ overflow: 'hidden' }}>
            <img src={mainImg} alt={summary.title || 'Property image'} style={{ width: '100%', maxHeight: '460px', objectFit: 'cover', borderRadius: 'var(--radius-sm)' }} />
            {images.length > 1 && (
              <div style={{ display: 'flex', gap: '8px', marginTop: '10px', overflowX: 'auto' }}>
                {images.map((img, idx) => (
                  <button
                    key={img.id}
                    type="button"
                    onClick={() => setActiveImage(idx)}
                    style={{
                      border: idx === activeImage ? '2px solid var(--color-gold)' : '1px solid var(--color-border)',
                      padding: 0,
                      borderRadius: '6px',
                      overflow: 'hidden',
                      cursor: 'pointer',
                      width: '80px',
                      height: '56px',
                      flexShrink: 0,
                    }}
                  >
                    <img src={propertyApi.imageUrl(img.id)} alt="" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="card" style={{ marginTop: '24px' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap', alignItems: 'start' }}>
              <div>
                <div style={{ display: 'flex', gap: '8px', marginBottom: '8px', flexWrap: 'wrap' }}>
                  <span className="badge badge-gold">FOR SALE</span>
                  {summary.propertyType && <StatusBadge status={summary.propertyType} />}
                  {summary.listingStatus && <StatusBadge status={summary.listingStatus} />}
                </div>
                <h1>{summary.title || 'Untitled Property'}</h1>
                <div style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--color-text-muted)' }}>
                  <MapPin size={16} />
                  <span>{fullLocation || 'Location not provided'}</span>
                </div>
              </div>
              <button type="button" className="btn btn-outline btn-sm" onClick={toggleFavorite}>
                <Heart size={16} fill={isFav ? 'currentColor' : 'none'} /> {isFav ? 'Saved' : 'Save'}
              </button>
            </div>

            <div className="kpi-value tabular-nums" style={{ margin: '16px 0', display: 'flex', alignItems: 'baseline', gap: '14px', flexWrap: 'wrap' }}>
              <span>{summary.price != null ? formatMoney(summary.price, summary.currency || 'ETB') : 'Price not provided'}</span>
              {summary.price > 0 && summary.areaSize > 0 && (
                <span style={{ fontSize: '0.95rem', fontWeight: 600, color: 'var(--color-text-muted)' }}>
                  ({formatMoney(Math.round(Number(summary.price) / Number(summary.areaSize)), summary.currency || 'ETB')} / {summary.areaUnit || 'sqm'})
                </span>
              )}
            </div>

            <div className="grid-4" style={{ marginBottom: '20px' }}>
              <div className="kpi-card">
                <div className="kpi-label">Bedrooms</div>
                <strong>{summary.bedrooms != null ? summary.bedrooms : 'Not provided'}</strong>
              </div>
              <div className="kpi-card">
                <div className="kpi-label">Bathrooms</div>
                <strong>{summary.bathrooms != null ? summary.bathrooms : 'Not provided'}</strong>
              </div>
              <div className="kpi-card">
                <div className="kpi-label">Floor Area</div>
                <strong>{summary.areaSize != null ? `${summary.areaSize} ${summary.areaUnit || 'sqm'}` : 'Not provided'}</strong>
              </div>
              <div className="kpi-card">
                <div className="kpi-label">Property Verification</div>
                <StatusBadge status={verifStatus} />
              </div>
            </div>

            {(property.landSize != null || property.buildingSize != null) && (
              <div className="grid-2" style={{ marginBottom: '20px' }}>
                {property.landSize != null && (
                  <div className="kpi-card">
                    <div className="kpi-label">Land Area</div>
                    <strong>{property.landSize} {summary.areaUnit || 'sqm'}</strong>
                  </div>
                )}
                {property.buildingSize != null && (
                  <div className="kpi-card">
                    <div className="kpi-label">Building Area</div>
                    <strong>{property.buildingSize} {summary.areaUnit || 'sqm'}</strong>
                  </div>
                )}
              </div>
            )}

            <h3>Description</h3>
            <p style={{ whiteSpace: 'pre-line', color: 'var(--color-text-muted-strong)' }}>
              {property.description || 'No description provided.'}
            </p>
          </div>
        </div>

        <aside style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          <div className="card">
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px' }}>
              <ShieldCheck size={18} color={summary.sellerVerified ? 'var(--color-success)' : 'var(--color-warning)'} />
              <h3 style={{ margin: 0 }}>{summary.sellerVerified ? 'Verified Seller' : 'Seller Verification'}</h3>
            </div>
            <p style={{ margin: '0 0 8px' }}>
              <strong>{summary.sellerName || 'Property Seller'}</strong>
              {property.sellerType ? ` (${property.sellerType.replace(/_/g, ' ')})` : ''}
            </p>
            <div style={{ marginBottom: '12px' }}>
              <StatusBadge status={summary.sellerVerified ? 'APPROVED' : 'PENDING'} />
            </div>
            {summary.ownerUserId && (
              <Link to={`/sellers/${summary.ownerUserId}`} className="btn btn-outline btn-sm">
                View Seller Profile &amp; Listings
              </Link>
            )}
          </div>

          {String(summary.listingStatus || '').toUpperCase() === 'SOLD' ? (
            <div className="card" style={{ borderColor: '#FCA5A5', background: '#FEF2F2' }}>
              <h3 style={{ color: 'var(--color-danger-text)', marginBottom: '6px' }}>Property Sold</h3>
              <p style={{ margin: 0, color: 'var(--color-text-muted-strong)', fontSize: '0.92rem' }}>
                This property has been marked SOLD. New buyer inquiries and purchase requests are closed.
              </p>
            </div>
          ) : (
            <form className="card" onSubmit={handleInquiry} noValidate>
            <div style={{ marginBottom: '16px' }}>
              <h3 style={{ margin: '0 0 8px', display: 'flex', alignItems: 'center', gap: '8px' }}>
                <MessageSquare size={18} />
                <span>Contact Seller</span>
              </h3>
              <div style={{ width: '56px', height: '3px', borderRadius: '9999px', background: '#F5B82E' }} />
            </div>

            <div className="form-group">
              <label className="form-label">Subject</label>
              <select className="form-control" value={subject} onChange={(e) => setSubject(e.target.value)}>
                <option value="Property Inquiry">Property Inquiry</option>
                <option value="Schedule Viewing">Schedule Viewing</option>
                <option value="Price & Terms">Price & Terms</option>
                <option value="Document Verification Question">Document Verification Question</option>
              </select>
            </div>

            <div className="form-group">
              <label className="form-label">Message</label>
              <textarea
                className={`form-control ${inquiryErrors.message ? 'is-invalid' : ''}`}
                aria-invalid={Boolean(inquiryErrors.message)}
                rows={4}
                required
                placeholder="Ask about availability, viewing times, or documentation..."
                value={message}
                onChange={(e) => {
                  const val = e.target.value;
                  setMessage(val);
                  setInquiryErrors((p) => ({ ...p, message: validateRequiredText(val, 'Message', { min: 5, max: 2000 }) }));
                }}
              />
              <FieldError error={inquiryErrors.message} />
            </div>

            {showTourBooking && (
              <>
                <div className="form-group">
                  <label className="form-label">
                    <Calendar size={14} style={{ verticalAlign: 'middle', marginRight: '4px' }} />
                    Preferred Viewing Date &amp; Time
                  </label>
                  <input
                    type="datetime-local"
                    className={`form-control ${inquiryErrors.apptStart ? 'is-invalid' : ''}`}
                    aria-invalid={Boolean(inquiryErrors.apptStart)}
                    value={apptStart}
                    onChange={(e) => {
                      const val = e.target.value;
                      setApptStart(val);
                      setInquiryErrors((p) => ({ ...p, apptStart: validateFutureDateTime(val, 'Preferred viewing date & time', true) }));
                    }}
                  />
                  <FieldError error={inquiryErrors.apptStart} />
                </div>
                <div className="form-group">
                  <label className="form-label">Preferred Meeting Location</label>
                  <input className="form-control" placeholder={property.city} value={apptLocation} onChange={(e) => setApptLocation(e.target.value)} />
                </div>
              </>
            )}

            <button
              type="submit"
              className="btn"
              style={{
                width: '100%',
                background: 'linear-gradient(180deg, #F5B82E 0%, #E0A41C 100%)',
                color: '#07142F',
                borderRadius: '10px',
                padding: '12px 16px',
                fontWeight: 700,
              }}
            >
              <Send size={16} />
              <span>Submit Inquiry</span>
            </button>

            <div style={{ display: 'flex', alignItems: 'center', gap: '12px', margin: '12px 0', color: 'var(--color-text-muted)', fontSize: '0.84rem' }}>
              <span style={{ flex: 1, height: '1px', background: 'var(--color-border)' }} />
              <span>or</span>
              <span style={{ flex: 1, height: '1px', background: 'var(--color-border)' }} />
            </div>

            <a
              href="tel:0979574804"
              className="btn"
              style={{
                width: '100%',
                background: '#0B1F4B',
                color: '#FFFFFF',
                borderRadius: '10px',
                padding: '12px 16px',
                fontWeight: 700,
              }}
            >
              <Phone size={16} />
              <span>Contact BetNet</span>
            </a>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px', marginTop: '10px' }}>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                style={{ borderRadius: '10px', padding: '10px 12px' }}
                onClick={() => setShowPhone((v) => !v)}
              >
                <Phone size={15} />
                <span>{showPhone ? '0979574804' : 'Show phone'}</span>
              </button>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                style={{ borderRadius: '10px', padding: '10px 12px' }}
                onClick={() => setShowTourBooking((v) => !v)}
              >
                <Calendar size={15} />
                <span>Book a tour</span>
              </button>
            </div>

            {showPhone && (
              <div className="alert alert-info" style={{ marginTop: '12px', marginBottom: 0, textAlign: 'center' }}>
                Bet Net Admin Phone: <a href="tel:0979574804" style={{ fontWeight: 700 }}>0979574804</a>
              </div>
            )}
          </form>
          )}
        </aside>
      </div>

      {similar.length > 0 && (
        <section style={{ marginTop: '40px' }}>
          <h2>Similar Properties</h2>
          <div className="grid-3" style={{ marginTop: '16px' }}>
            {similar.map((p) => <PropertyCard key={p.id} property={p} />)}
          </div>
        </section>
      )}

      <AgreementModal
        open={showAgreementModal}
        type="BUYER"
        propertyId={id}
        onAgree={async () => {
          setShowAgreementModal(false);
          await submitInquiryAction();
        }}
        onDecline={() => {
          setShowAgreementModal(false);
        }}
      />
    </div>
  );
}
