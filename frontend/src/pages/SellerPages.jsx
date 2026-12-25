import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import {
  agreementApi,
  paymentApi,
  propertyApi,
  saleApi,
  sellerVerificationApi,
  subscriptionApi,
  userApi,
} from '../api/services';
import AgreementModal from '../components/AgreementModal';
import { PortalLayout } from '../components/Layout';
import { SellerLocationPicker } from '../components/EthiopiaMap';
import { EmptyState, ErrorBanner, FieldError, formatDate, formatMoney, LoadingState, StatusBadge, SuccessBanner } from '../components/UI';
import {
  MAX_PROPERTY_IMAGES,
  sanitizeNameInput,
  validateAreaSize,
  validateDocumentFile,
  validateFullName,
  validateImageFile,
  validateLocation,
  validateNonNegativeInt,
  validatePositivePrice,
  validatePropertyDescription,
  validatePropertyTitle,
  validateRequiredText,
  validateTransactionRef,
} from '../utils/validation';

export function SellerOnboardingPage() {
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({
    sellerType: 'OWNER',
    displayName: '',
    bio: '',
    businessRegistrationNumber: '',
    licenseNumber: '',
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');
  const [pendingPublishId, setPendingPublishId] = useState(null);

  useEffect(() => {
    userApi.getSellerProfile()
      .then((r) => {
        if (r?.data) {
          setProfile(r.data);
          setForm({
            sellerType: r.data.sellerType || 'OWNER',
            displayName: r.data.displayName || '',
            bio: r.data.bio || '',
            businessRegistrationNumber: r.data.businessRegistrationNumber || '',
            licenseNumber: r.data.licenseNumber || '',
          });
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    setSuccess('');
    try {
      const res = profile ? await userApi.updateSellerProfile(form) : await userApi.createSellerProfile(form);
      setProfile(res?.data || null);
      setSuccess('Seller profile saved.');
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Seller Profile & Onboarding</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      {loading ? <LoadingState /> : (
        <form className="card" style={{ maxWidth: '680px' }} onSubmit={handleSubmit}>
          {profile && <p>Verification Status: <StatusBadge status={profile.verificationStatus} /></p>}
          <div className="form-group">
            <label className="form-label">Seller Type</label>
            <select className="form-control" value={form.sellerType} onChange={(e) => setForm({ ...form, sellerType: e.target.value })}>
              <option value="OWNER">Property Owner</option>
              <option value="AUTHORIZED_REPRESENTATIVE">Authorized Representative</option>
              <option value="AGENT">Licensed Agent</option>
              <option value="COMPANY">Real Estate Company / Developer</option>
            </select>
          </div>
          <div className="form-group"><label className="form-label">Display Name</label><input className="form-control" required value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} /></div>
          <div className="form-group"><label className="form-label">Bio / Agency Description</label><textarea className="form-control" rows={3} value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} /></div>
          <div className="grid-2">
            <div className="form-group"><label className="form-label">Business Registration #</label><input className="form-control" value={form.businessRegistrationNumber} onChange={(e) => setForm({ ...form, businessRegistrationNumber: e.target.value })} /></div>
            <div className="form-group"><label className="form-label">Agent License #</label><input className="form-control" value={form.licenseNumber} onChange={(e) => setForm({ ...form, licenseNumber: e.target.value })} /></div>
          </div>
          <div style={{ display: 'flex', gap: '12px' }}>
            <button type="submit" className="btn btn-primary">Save Seller Profile</button>
            <Link to="/seller/verification" className="btn btn-gold">Go to Verification</Link>
          </div>
        </form>
      )}
    </PortalLayout>
  );
}

export function SellerVerificationPage() {
  const [status, setStatus] = useState(null);
  const [docs, setDocs] = useState([]);
  const [history, setHistory] = useState([]);
  const [docType, setDocType] = useState('NATIONAL_ID');
  const [file, setFile] = useState(null);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    sellerVerificationApi.me().then((r) => setStatus(r?.data || null)).catch(() => {});
    sellerVerificationApi.myDocuments().then((r) => setDocs(r?.data || [])).catch(() => {});
    sellerVerificationApi.myHistory().then((r) => setHistory(r?.data || [])).catch(() => {});
  };
  useEffect(load, []);

  const upload = async (e) => {
    e.preventDefault();
    if (!file) return;
    setError(null);
    setSuccess('');
    try {
      await sellerVerificationApi.uploadDocument(docType, file);
      setFile(null);
      setSuccess('Document uploaded.');
      load();
    } catch (err) {
      setError(err);
    }
  };

  const submit = async () => {
    setError(null);
    setSuccess('');
    try {
      await sellerVerificationApi.submit();
      setSuccess('Submitted for administrator review.');
      load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <div className="section-header">
        <div>
          <h1>Seller Verification</h1>
          {status && <StatusBadge status={status.verificationStatus} />}
        </div>
        <button type="button" className="btn btn-gold" onClick={submit}>Submit for Verification</button>
      </div>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <form className="card" style={{ marginBottom: '24px' }} onSubmit={upload}>
        <h3>Upload Verification Document</h3>
        <div className="grid-3">
          <select className="form-control" value={docType} onChange={(e) => setDocType(e.target.value)}>
            <option value="NATIONAL_ID">National ID</option>
            <option value="AUTHORIZATION_LETTER">Authorization Letter</option>
            <option value="AGENT_LICENSE">Agent License</option>
            <option value="BUSINESS_REGISTRATION">Business Registration</option>
          </select>
          <input type="file" className="form-control" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setFile(e.target.files?.[0] || null)} />
          <button type="submit" className="btn btn-primary" disabled={!file}>Upload Document</button>
        </div>
      </form>

      <div className="table-wrap" style={{ marginBottom: '24px' }}>
        <table>
          <thead><tr><th>Document Type</th><th>Filename</th><th>Review Status</th><th>Notes</th><th>Actions</th></tr></thead>
          <tbody>
            {docs.length === 0 ? <tr><td colSpan={5}>No documents uploaded yet.</td></tr> : docs.map((d) => (
              <tr key={d.id}>
                <td>{d.documentType}</td>
                <td>{d.originalFilename}</td>
                <td><StatusBadge status={d.reviewStatus} /></td>
                <td>{d.rejectionReason || '—'}</td>
                <td style={{ display: 'flex', gap: '8px' }}>
                  <a href={sellerVerificationApi.documentDownloadUrl(d.id)} target="_blank" rel="noreferrer" className="btn btn-outline btn-sm">View</a>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => sellerVerificationApi.deleteDocument(d.id).then(load)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {history.length > 0 && (
        <div className="card">
          <h3>Verification History</h3>
          {history.map((h) => (
            <div key={h.id} style={{ padding: '8px 0', borderBottom: '1px solid var(--color-border)' }}>
              <strong>{h.newStatus}</strong> by {h.actorName} · {formatDate(h.createdAt)}
              {h.notes && <div style={{ color: 'var(--color-text-muted)', fontSize: '0.88rem' }}>{h.notes}</div>}
            </div>
          ))}
        </div>
      )}
    </PortalLayout>
  );
}

export function SellerPropertiesPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');
  const [pendingPublishId, setPendingPublishId] = useState(null);

  const load = () => {
    setLoading(true);
    propertyApi.myListings({ page: 0, size: 50 })
      .then((r) => setItems(r?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };
  useEffect(load, []);

  const act = async (fn, msg) => {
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

  const handlePublish = async (propertyId) => {
    setError(null);
    setSuccess('');
    try {
      const statusRes = await agreementApi.status('SELLER');
      if (!statusRes?.data?.accepted) {
        setPendingPublishId(propertyId);
        return;
      }
      await act(() => propertyApi.updateStatus(propertyId, 'PUBLISHED'), 'Property published!');
    } catch {
      setPendingPublishId(propertyId);
    }
  };

  return (
    <PortalLayout>
      <div className="section-header">
        <h1>My Properties</h1>
        <Link to="/seller/properties/new" className="btn btn-gold">+ Add Property</Link>
      </div>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      {loading ? <LoadingState /> : items.length === 0 ? (
        <EmptyState
          title="You haven't listed any properties yet"
          description="Start by submitting your first property draft, uploading photos and ownership deeds, and submitting for verification."
          action={<Link to="/seller/properties/new" className="btn btn-primary">Create First Listing</Link>}
        />
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Title</th><th>City</th><th>Price</th><th>Listing</th><th>Verification</th><th>Actions</th></tr></thead>
            <tbody>
              {items.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.title}</strong></td>
                  <td>{p.city}</td>
                  <td className="tabular-nums">{formatMoney(p.price, p.currency)}</td>
                  <td><StatusBadge status={p.listingStatus} /></td>
                  <td><StatusBadge status={p.latestVerificationStatus || 'NOT_SUBMITTED'} /></td>
                  <td style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                    <Link to={`/seller/properties/${p.id}/edit`} className="btn btn-outline btn-sm">Edit</Link>
                    {['DRAFT', 'REJECTED', 'HIDDEN'].includes(p.listingStatus) && (
                      <button type="button" className="btn btn-primary btn-sm" onClick={() => act(() => propertyApi.submitForVerification(p.id), 'Submitted for verification.')}>Submit</button>
                    )}
                    {p.latestVerificationStatus === 'APPROVED' && p.listingStatus !== 'PUBLISHED' && (
                      <button type="button" className="btn btn-gold btn-sm" onClick={() => handlePublish(p.id)}>Publish</button>
                    )}
                    {p.listingStatus === 'PUBLISHED' && (
                      <button type="button" className="btn btn-outline btn-sm" onClick={() => act(() => propertyApi.updateStatus(p.id, 'HIDDEN'), 'Property hidden.')}>Hide</button>
                    )}
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => act(() => propertyApi.remove(p.id), 'Property deleted.')}>Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <AgreementModal
        open={Boolean(pendingPublishId)}
        type="SELLER"
        propertyId={pendingPublishId}
        onAgree={async () => {
          const targetId = pendingPublishId;
          setPendingPublishId(null);
          if (targetId) {
            await act(() => propertyApi.updateStatus(targetId, 'PUBLISHED'), 'Property published!');
          }
        }}
        onDecline={() => setPendingPublishId(null)}
      />
    </PortalLayout>
  );
}

export function SellerPropertyFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEdit = Boolean(id);
  const [form, setForm] = useState({
    title: '', description: '', propertyType: 'HOUSE', listingType: 'FOR_SALE',
    price: '', currency: 'ETB', bedrooms: 3, bathrooms: 2, areaSize: '', areaUnit: 'sqm',
    country: 'Ethiopia', region: 'Addis Ababa', city: 'Addis Ababa', subCity: '', neighborhood: '', addressDetails: '',
    latitude: '', longitude: '',
  });
  const [images, setImages] = useState([]);
  const [docs, setDocs] = useState([]);
  const [imgFile, setImgFile] = useState(null);
  const [imgPreview, setImgPreview] = useState('');
  const [imgError, setImgError] = useState('');
  const [docFile, setDocFile] = useState(null);
  const [docError, setDocError] = useState('');
  const [docType, setDocType] = useState('TITLE_DEED');
  const [fieldErrors, setFieldErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const loadDetail = () => {
    if (!isEdit) return;
    propertyApi.myListingDetail(id).then((r) => {
      const p = r?.data;
      if (!p) return;
      const s = p.summary || p;
      setForm({
        title: s.title || '', description: p.description || '', propertyType: s.propertyType || 'HOUSE',
        listingType: 'FOR_SALE', price: s.price ?? '', currency: s.currency || 'ETB',
        bedrooms: s.bedrooms ?? 0, bathrooms: s.bathrooms ?? 0, areaSize: s.areaSize ?? '', areaUnit: s.areaUnit || 'sqm',
        country: p.country || 'Ethiopia', region: p.region || '', city: s.city || '',
        subCity: s.subCity || '', neighborhood: s.neighborhood || '', addressDetails: p.addressDetails || '',
        latitude: p.latitude ?? '', longitude: p.longitude ?? '',
      });
      setImages(p.images || []);
      setDocs(p.documents || []);
    }).catch(setError);
  };
  useEffect(loadDetail, [id]);

  const validateFormField = (name, next = form) => {
    switch (name) {
      case 'title': return validatePropertyTitle(next.title);
      case 'description': return validatePropertyDescription(next.description);
      case 'price': return validatePositivePrice(next.price, 'Sale price');
      case 'bedrooms': return validateNonNegativeInt(next.bedrooms, 'Bedrooms', { max: 50 });
      case 'bathrooms': return validateNonNegativeInt(next.bathrooms, 'Bathrooms', { max: 50 });
      case 'areaSize': return validateAreaSize(next.areaSize);
      case 'region': return validateLocation(next.region, true);
      case 'city': return validateLocation(next.city, true);
      case 'subCity': return validateLocation(next.subCity, false);
      case 'neighborhood': return validateLocation(next.neighborhood, false);
      default: return '';
    }
  };

  const updateFormField = (name, value) => {
    const next = { ...form, [name]: value };
    setForm(next);
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: validateFormField(name, next) }));
    }
  };

  const blurFormField = (name) => {
    setFieldErrors((prev) => ({ ...prev, [name]: validateFormField(name) }));
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (saving) return;
    const errors = {
      title: validateFormField('title'),
      description: validateFormField('description'),
      price: validateFormField('price'),
      bedrooms: validateFormField('bedrooms'),
      bathrooms: validateFormField('bathrooms'),
      areaSize: validateFormField('areaSize'),
      region: validateFormField('region'),
      city: validateFormField('city'),
      subCity: validateFormField('subCity'),
      neighborhood: validateFormField('neighborhood'),
    };
    setFieldErrors(errors);
    if (Object.values(errors).some(Boolean)) return;

    setSaving(true);
    setError(null);
    setSuccess('');
    try {
      const payload = {
        ...form,
        listingType: 'FOR_SALE',
        title: form.title.trim(),
        description: form.description.trim(),
        region: form.region.trim(),
        city: form.city.trim(),
        subCity: form.subCity.trim(),
        neighborhood: form.neighborhood.trim(),
        addressDetails: form.addressDetails.trim(),
        price: Number(form.price),
        areaSize: Number(form.areaSize),
        bedrooms: Number(form.bedrooms || 0),
        bathrooms: Number(form.bathrooms || 0),
        latitude: form.latitude === '' || form.latitude == null ? null : Number(form.latitude),
        longitude: form.longitude === '' || form.longitude == null ? null : Number(form.longitude),
      };
      if (isEdit) {
        await propertyApi.update(id, payload);
        setSuccess('Property updated.');
      } else {
        const res = await propertyApi.create(payload);
        const createdId = res?.data?.summary?.id || res?.data?.id;
        navigate(`/seller/properties/${createdId}/edit`, { replace: true });
      }
    } catch (err) {
      setError(err);
    } finally {
      setSaving(false);
    }
  };

  const onSelectImage = (file) => {
    if (!file) {
      setImgFile(null);
      setImgPreview('');
      setImgError('');
      return;
    }
    const err = validateImageFile(file, images.length);
    if (err) {
      setImgError(err);
      setImgFile(null);
      setImgPreview('');
      return;
    }
    setImgError('');
    setImgFile(file);
    setImgPreview(URL.createObjectURL(file));
  };

  const onSelectDoc = (file) => {
    if (!file) {
      setDocFile(null);
      setDocError('');
      return;
    }
    const err = validateDocumentFile(file);
    if (err) {
      setDocError(err);
      setDocFile(null);
      return;
    }
    setDocError('');
    setDocFile(file);
  };

  return (
    <PortalLayout>
      <div className="section-header">
        <h1>{isEdit ? 'Edit Property' : 'New Property Listing'}</h1>
        <Link to="/seller/properties" className="btn btn-outline btn-sm">Back to My Properties</Link>
      </div>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <form className="card" onSubmit={handleSave} style={{ marginBottom: '24px' }} noValidate>
        <div className="form-group">
          <label className="form-label">Title</label>
          <input className="form-control" required value={form.title} onChange={(e) => updateFormField('title', e.target.value)} onBlur={() => blurFormField('title')} />
          <FieldError error={fieldErrors.title} />
        </div>
        <div className="form-group">
          <label className="form-label">Description</label>
          <textarea className="form-control" rows={4} required value={form.description} onChange={(e) => updateFormField('description', e.target.value)} onBlur={() => blurFormField('description')} />
          <FieldError error={fieldErrors.description} />
        </div>
        <div className="grid-3">
          <div className="form-group"><label className="form-label">Property Type</label><select className="form-control" value={form.propertyType} onChange={(e) => updateFormField('propertyType', e.target.value)}><option value="HOUSE">House</option><option value="APARTMENT">Apartment</option><option value="TOWNHOUSE">Townhouse</option><option value="COMMERCIAL">Commercial</option><option value="LAND">Land</option></select></div>
          <div className="form-group"><label className="form-label">Listing Purpose</label><input className="form-control" value="For Sale (Sale-Only Marketplace)" disabled /></div>
          <div className="form-group"><label className="form-label">Price ({form.currency})</label><input type="number" step="0.01" className="form-control" required value={form.price} onChange={(e) => updateFormField('price', e.target.value)} onBlur={() => blurFormField('price')} /><FieldError error={fieldErrors.price} /></div>
          <div className="form-group"><label className="form-label">Bedrooms</label><input type="number" min="0" className="form-control" value={form.bedrooms} onChange={(e) => updateFormField('bedrooms', e.target.value)} onBlur={() => blurFormField('bedrooms')} /><FieldError error={fieldErrors.bedrooms} /></div>
          <div className="form-group"><label className="form-label">Bathrooms</label><input type="number" min="0" className="form-control" value={form.bathrooms} onChange={(e) => updateFormField('bathrooms', e.target.value)} onBlur={() => blurFormField('bathrooms')} /><FieldError error={fieldErrors.bathrooms} /></div>
          <div className="form-group"><label className="form-label">Area Size ({form.areaUnit})</label><input type="number" step="0.01" className="form-control" required value={form.areaSize} onChange={(e) => updateFormField('areaSize', e.target.value)} onBlur={() => blurFormField('areaSize')} /><FieldError error={fieldErrors.areaSize} /></div>
          <div className="form-group"><label className="form-label">Region</label><input className="form-control" required value={form.region} onChange={(e) => updateFormField('region', e.target.value)} onBlur={() => blurFormField('region')} /><FieldError error={fieldErrors.region} /></div>
          <div className="form-group"><label className="form-label">City</label><input className="form-control" required value={form.city} onChange={(e) => updateFormField('city', e.target.value)} onBlur={() => blurFormField('city')} /><FieldError error={fieldErrors.city} /></div>
          <div className="form-group"><label className="form-label">Sub-city</label><input className="form-control" value={form.subCity} onChange={(e) => updateFormField('subCity', e.target.value)} onBlur={() => blurFormField('subCity')} /><FieldError error={fieldErrors.subCity} /></div>
          <div className="form-group"><label className="form-label">Neighborhood / Area</label><input className="form-control" value={form.neighborhood} onChange={(e) => updateFormField('neighborhood', e.target.value)} onBlur={() => blurFormField('neighborhood')} /><FieldError error={fieldErrors.neighborhood} /></div>
          <div className="form-group"><label className="form-label">Street Address / House No.</label><input className="form-control" value={form.addressDetails} onChange={(e) => updateFormField('addressDetails', e.target.value)} /></div>
          <div className="form-group"><label className="form-label">Latitude</label><input type="number" step="0.000001" className="form-control" placeholder="Pick on map below" value={form.latitude} onChange={(e) => updateFormField('latitude', e.target.value)} /></div>
          <div className="form-group"><label className="form-label">Longitude</label><input type="number" step="0.000001" className="form-control" placeholder="Pick on map below" value={form.longitude} onChange={(e) => updateFormField('longitude', e.target.value)} /></div>
        </div>
        <SellerLocationPicker
          latitude={form.latitude}
          longitude={form.longitude}
          onChange={(lat, lng) => setForm((f) => ({ ...f, latitude: lat, longitude: lng }))}
        />
        <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : isEdit ? 'Save Changes' : 'Create Draft & Upload Media'}</button>
      </form>

      {isEdit && (
        <div className="grid-2">
          <div className="card">
            <h3>Property Images ({images.length}/{MAX_PROPERTY_IMAGES})</h3>
            <div style={{ display: 'flex', gap: '8px', marginBottom: '10px', flexWrap: 'wrap' }}>
              <input type="file" className="form-control" accept=".png,.jpg,.jpeg,.webp" onChange={(e) => onSelectImage(e.target.files?.[0] || null)} />
              <button type="button" className="btn btn-primary btn-sm" disabled={!imgFile} onClick={() => propertyApi.uploadImage(id, imgFile, images.length === 0).then(() => { setImgFile(null); setImgPreview(''); loadDetail(); }).catch(setError)}>Upload</button>
              {imgFile && <button type="button" className="btn btn-outline btn-sm" onClick={() => onSelectImage(null)}>Remove</button>}
            </div>
            <FieldError error={imgError} />
            {imgPreview && (
              <div style={{ marginBottom: '12px' }}>
                <img src={imgPreview} alt="Preview" style={{ width: '140px', height: '92px', objectFit: 'cover', borderRadius: '6px', border: '1px solid var(--color-border)' }} />
              </div>
            )}
            <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
              {images.map((img) => (
                <div key={img.id} style={{ width: '110px' }}>
                  <img src={propertyApi.imageUrl(img.id)} alt="" style={{ width: '110px', height: '74px', objectFit: 'cover', borderRadius: '6px' }} />
                  <button type="button" className="btn btn-danger btn-sm" style={{ width: '100%', marginTop: '4px' }} onClick={() => propertyApi.deleteImage(img.id).then(loadDetail)}>Remove</button>
                </div>
              ))}
            </div>
          </div>

          <div className="card">
            <h3>Ownership Documents ({docs.length})</h3>
            <div style={{ display: 'flex', gap: '8px', marginBottom: '10px', flexWrap: 'wrap' }}>
              <select className="form-control" value={docType} onChange={(e) => setDocType(e.target.value)}>
                <option value="TITLE_DEED">Title Deed</option>
                <option value="OWNERSHIP_CERTIFICATE">Ownership Certificate</option>
                <option value="AUTHORIZATION_LETTER">Authorization Letter</option>
              </select>
              <input type="file" className="form-control" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => onSelectDoc(e.target.files?.[0] || null)} />
              <button type="button" className="btn btn-primary btn-sm" disabled={!docFile} onClick={() => propertyApi.uploadDocument(id, docType, docFile).then(() => { setDocFile(null); loadDetail(); }).catch(setError)}>Upload</button>
            </div>
            <FieldError error={docError} />
            {docs.map((d) => (
              <div key={d.id} style={{ display: 'flex', justifyContent: 'space-between', padding: '6px 0', borderBottom: '1px solid var(--color-border)' }}>
                <span>{d.documentType}: {d.originalFilename}</span>
                <a href={propertyApi.documentDownloadUrl(d.id)} target="_blank" rel="noreferrer">View</a>
              </div>
            ))}
          </div>
        </div>
      )}
    </PortalLayout>
  );
}

export function MySubscriptionPage() {
  const navigate = useNavigate();
  const [sub, setSub] = useState(null);
  const [history, setHistory] = useState([]);
  const [error, setError] = useState(null);

  const load = () => {
    subscriptionApi.me().then((r) => setSub(r?.data || null)).catch(() => setSub(null));
    subscriptionApi.history(0, 20).then((r) => setHistory(r?.data?.items || [])).catch(() => {});
  };
  useEffect(load, []);

  return (
    <PortalLayout>
      <div className="section-header">
        <h1>My Subscription</h1>
        <Link to="/subscriptions/plans" className="btn btn-gold">View Plans</Link>
      </div>
      <ErrorBanner error={error} />
      {sub ? (
        <div className="card" style={{ marginBottom: '24px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
            <div>
              <h2>{sub.planName}</h2>
              <div>Max Active Listings: <strong>{sub.maxActiveListings}</strong> · Price: <strong>{formatMoney(sub.planPrice, sub.planCurrency)}</strong></div>
              <div style={{ color: 'var(--color-text-muted)', fontSize: '0.88rem' }}>
                Ends: {formatDate(sub.endDate)} · Grace Ends: {formatDate(sub.gracePeriodEnd)}
              </div>
            </div>
            <StatusBadge status={sub.subscriptionStatus} />
          </div>
          <div style={{ display: 'flex', gap: '8px', marginTop: '16px' }}>
            {Number(sub.planPrice) > 0 && (
              <button type="button" className="btn btn-primary btn-sm" onClick={() => subscriptionApi.renew(sub.id).then((r) => navigate(`/payments/checkout?planId=${sub.planId}&subscriptionId=${r.data.id}`)).catch(setError)}>
                Manual Renew
              </button>
            )}
            <button type="button" className="btn btn-outline btn-sm" onClick={() => subscriptionApi.cancel(sub.id).then(load).catch(setError)}>Cancel</button>
          </div>
        </div>
      ) : (
        <EmptyState title="No active subscription" action={<Link to="/subscriptions/plans" className="btn btn-primary">Choose a Plan</Link>} />
      )}

      {history.length > 0 && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Plan</th><th>Status</th><th>Start</th><th>End</th></tr></thead>
            <tbody>
              {history.map((s) => (
                <tr key={s.id}><td>{s.planName}</td><td><StatusBadge status={s.subscriptionStatus} /></td><td>{formatDate(s.startDate)}</td><td>{formatDate(s.endDate)}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </PortalLayout>
  );
}

export function PaymentCheckoutPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const planId = searchParams.get('planId') || '';
  const subscriptionId = searchParams.get('subscriptionId') || '';
  const [bank, setBank] = useState(null);
  const [payment, setPayment] = useState(null);
  const [form, setForm] = useState({ payerName: '', submittedAmount: '', bankTransactionId: '', receiptFile: null });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    paymentApi.bankAccount().then((r) => setBank(r?.data || null)).catch(() => {});
    if (planId) {
      paymentApi.initiate({ planId, subscriptionId: subscriptionId || null, paymentProvider: 'BANK_TRANSFER' })
        .then((r) => {
          setPayment(r?.data || null);
          if (r?.data?.amount) setForm((f) => ({ ...f, submittedAmount: String(r.data.amount) }));
        })
        .catch(setError);
    }
  }, [planId, subscriptionId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!payment || submitting) return;
    const errs = {
      payerName: validateFullName(form.payerName),
      submittedAmount: validatePositivePrice(form.submittedAmount, 'Submitted amount'),
      bankTransactionId: validateTransactionRef(form.bankTransactionId),
      receiptFile: validateDocumentFile(form.receiptFile),
    };
    setFieldErrors(errs);
    if (Object.values(errs).some(Boolean)) return;

    setSubmitting(true);
    setError(null);
    try {
      await paymentApi.submitManual(payment.id, {
        ...form,
        payerName: form.payerName.trim(),
        bankTransactionId: form.bankTransactionId.trim(),
      });
      navigate('/payments/history');
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <PortalLayout>
      <h1>Manual Bank / Telebirr Payment</h1>
      <ErrorBanner error={error} />
      {bank && (
        <div className="alert alert-info">
          <strong>{bank.bankName}</strong> · Account: <code>{bank.accountNumber}</code> ({bank.accountHolderName})
          {bank.telebirrNumber && <> · Telebirr: <code>{bank.telebirrNumber}</code></>}
          {bank.instructions && <div>{bank.instructions}</div>}
        </div>
      )}
      {payment && (
        <form className="card" style={{ maxWidth: '580px' }} onSubmit={handleSubmit} noValidate>
          <p>Reference: <code>{payment.transactionReference}</code> · Amount Due: <strong>{formatMoney(payment.amount, payment.currency)}</strong></p>
          <div className="form-group">
            <label className="form-label">Payer Full Name</label>
            <input
              className={`form-control ${fieldErrors.payerName ? 'is-invalid' : ''}`}
              aria-invalid={Boolean(fieldErrors.payerName)}
              value={form.payerName}
              onChange={(e) => {
                const val = sanitizeNameInput(e.target.value);
                setForm({ ...form, payerName: val });
                setFieldErrors((p) => ({ ...p, payerName: validateFullName(val) }));
              }}
            />
            <FieldError error={fieldErrors.payerName} />
          </div>
          <div className="form-group">
            <label className="form-label">Submitted Amount</label>
            <input
              type="number"
              step="0.01"
              className={`form-control ${fieldErrors.submittedAmount ? 'is-invalid' : ''}`}
              aria-invalid={Boolean(fieldErrors.submittedAmount)}
              value={form.submittedAmount}
              onChange={(e) => {
                const val = e.target.value;
                setForm({ ...form, submittedAmount: val });
                setFieldErrors((p) => ({ ...p, submittedAmount: validatePositivePrice(val, 'Submitted amount') }));
              }}
            />
            <FieldError error={fieldErrors.submittedAmount} />
          </div>
          <div className="form-group">
            <label className="form-label">Bank / Telebirr Transaction ID</label>
            <input
              className={`form-control ${fieldErrors.bankTransactionId ? 'is-invalid' : ''}`}
              aria-invalid={Boolean(fieldErrors.bankTransactionId)}
              value={form.bankTransactionId}
              onChange={(e) => {
                const val = e.target.value;
                setForm({ ...form, bankTransactionId: val });
                setFieldErrors((p) => ({ ...p, bankTransactionId: validateTransactionRef(val) }));
              }}
            />
            <FieldError error={fieldErrors.bankTransactionId} />
          </div>
          <div className="form-group">
            <label className="form-label">Receipt File (PDF/PNG/JPG)</label>
            <input
              type="file"
              className={`form-control ${fieldErrors.receiptFile ? 'is-invalid' : ''}`}
              accept=".pdf,.png,.jpg,.jpeg"
              onChange={(e) => {
                const f = e.target.files?.[0] || null;
                setForm({ ...form, receiptFile: f });
                setFieldErrors((p) => ({ ...p, receiptFile: validateDocumentFile(f) }));
              }}
            />
            <FieldError error={fieldErrors.receiptFile} />
          </div>
          <button type="submit" className="btn btn-gold" disabled={submitting}>
            {submitting ? 'Submitting Receipt...' : 'Submit Payment Receipt'}
          </button>
        </form>
      )}
    </PortalLayout>
  );
}

export function PaymentHistoryPage() {
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = () => {
    setLoading(true);
    paymentApi.myHistory(0, 30)
      .then((r) => setItems(r?.data?.items || []))
      .catch(setError)
      .finally(() => setLoading(false));
  };
  useEffect(load, []);

  const retry = async (paymentId) => {
    try {
      const res = await paymentApi.retry(paymentId);
      const p = res?.data;
      if (p) navigate(`/payments/checkout?planId=${p.subscriptionId || ''}`);
      load();
    } catch (err) {
      setError(err);
    }
  };

  return (
    <PortalLayout>
      <h1>Payment History</h1>
      <ErrorBanner error={error} />
      {loading ? <LoadingState /> : items.length === 0 ? (
        <EmptyState
          title="No payments submitted yet"
          description="Choose a subscription plan and upload your bank transfer or Telebirr receipt to activate paid listing capacity."
          action={<Link to="/subscriptions/plans" className="btn btn-primary btn-sm">View Subscription Plans</Link>}
        />
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Reference</th><th>Amount</th><th>Status</th><th>Bank Tx ID</th><th>Created</th><th>Actions</th></tr></thead>
            <tbody>
              {items.map((p) => (
                <tr key={p.id}>
                  <td><code>{p.transactionReference}</code></td>
                  <td className="tabular-nums">{formatMoney(p.amount, p.currency)}</td>
                  <td><StatusBadge status={p.paymentStatus} /></td>
                  <td>{p.bankTransactionId || '—'}</td>
                  <td>{formatDate(p.createdAt)}</td>
                  <td style={{ display: 'flex', gap: '6px' }}>
                    {p.receiptStorageKey && <a href={paymentApi.receiptUrl(p.id)} target="_blank" rel="noreferrer" className="btn btn-outline btn-sm">Receipt</a>}
                    {p.paymentStatus === 'REJECTED' && <button type="button" className="btn btn-gold btn-sm" onClick={() => retry(p.id)}>Retry</button>}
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


export function SellerSalesPage() {
  const [requests, setRequests] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const load = () => {
    Promise.all([saleApi.mySellerRequests(), saleApi.sellerTransactions()])
      .then(([reqRes, txRes]) => {
        setRequests(reqRes?.data || []);
        setTransactions(txRes?.data || []);
      })
      .catch(setError);
  };

  useEffect(load, []);

  const totalEstimated = transactions.reduce((sum, t) => sum + Number(t.estimatedSellerProceeds || 0), 0);
  const totalSettled = transactions.reduce((sum, t) => sum + Number(t.settledAmount || 0), 0);
  const totalCommission = transactions.reduce((sum, t) => sum + Number(t.commissionAmount || 0), 0);

  return (
    <PortalLayout>
      <h1>Purchase Requests & Sales Proceeds</h1>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />

      <div className="grid-3" style={{ marginBottom: '24px' }}>
        <div className="kpi-card">
          <div className="kpi-label">Estimated Seller Proceeds</div>
          <div className="kpi-value tabular-nums">{formatMoney(totalEstimated, 'ETB')}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Actually Settled Funds</div>
          <div className="kpi-value tabular-nums">{formatMoney(totalSettled, 'ETB')}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Bet Net Commission</div>
          <div className="kpi-value tabular-nums">{formatMoney(totalCommission, 'ETB')}</div>
        </div>
      </div>

      <div className="card" style={{ marginBottom: '24px' }}>
        <h3>Incoming Purchase Requests</h3>
        {requests.length === 0 ? <EmptyState title="No purchase requests yet" /> : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Property</th><th>Buyer</th><th>Offered Price</th><th>Conditions</th><th>Status</th><th>Action</th></tr>
              </thead>
              <tbody>
                {requests.map((r) => (
                  <tr key={r.id}>
                    <td>{r.propertyTitle}</td>
                    <td>{r.buyerName}</td>
                    <td className="tabular-nums">{formatMoney(r.offeredPrice, 'ETB')}</td>
                    <td>{r.conditions || '—'}</td>
                    <td><StatusBadge status={r.status} /></td>
                    <td style={{ display: 'flex', gap: '6px' }}>
                      {r.status === 'PENDING' && (
                        <>
                          <button type="button" className="btn btn-primary btn-sm" onClick={() => saleApi.acceptRequest(r.id, 'Accepted').then(() => { setSuccess('Purchase request accepted and sale transaction initiated.'); load(); }).catch(setError)}>Accept</button>
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => saleApi.rejectRequest(r.id, 'Declined').then(() => { setSuccess('Purchase request rejected.'); load(); }).catch(setError)}>Reject</button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <h3>Sales History & Commission Breakdown</h3>
        {transactions.length === 0 ? <EmptyState title="No sales transactions yet" /> : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Property</th><th>Buyer</th><th>Sale Price</th><th>Commission</th><th>Estimated Proceeds</th><th>Settled Funds</th><th>Payment</th><th>Settlement</th><th>Workspace</th></tr>
              </thead>
              <tbody>
                {transactions.map((t) => (
                  <tr key={t.id}>
                    <td>{t.propertyTitle}</td>
                    <td>{t.buyerName}</td>
                    <td className="tabular-nums">{formatMoney(t.salePrice, 'ETB')}</td>
                    <td className="tabular-nums">{formatMoney(t.commissionAmount, 'ETB')} ({(Number(t.commissionRate || 0.02) * 100).toFixed(1)}%)</td>
                    <td className="tabular-nums">{formatMoney(t.estimatedSellerProceeds, 'ETB')}</td>
                    <td className="tabular-nums">{formatMoney(t.settledAmount, 'ETB')}</td>
                    <td><StatusBadge status={t.paymentStatus} /></td>
                    <td><StatusBadge status={t.settlementStatus} /></td>
                    <td><Link to={`/transactions/${t.id}`} className="btn btn-outline btn-sm">Manage</Link></td>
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
