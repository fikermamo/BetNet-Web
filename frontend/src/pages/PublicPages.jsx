import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import {
  ArrowRight,
  Calendar,
  CheckCircle2,
  Crown,
  Gem,
  Headphones,
  Home,
  Mail,
  Scale,
  Search,
  Send,
  ShieldCheck,
  Users,
} from 'lucide-react';
import { favoriteApi, propertyApi, subscriptionApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import PropertyCard from '../components/PropertyCard';
import { EthiopiaPropertyMap } from '../components/EthiopiaMap';
import SmartSearchBar from '../components/SmartSearchBar';
import { EmptyState, ErrorBanner, formatMoney, LoadingState, Pagination, StatusBadge, SuccessBanner } from '../components/UI';
import { validateLocation, validatePriceRange, validateSearchKeyword } from '../utils/validation';

const DESTINATIONS = [
  { city: 'Addis Ababa', img: '/images/home/dest-addis-ababa.jpg' },
  { city: 'Adama', img: '/images/home/dest-adama.jpg' },
  { city: 'Bahir Dar', img: '/images/home/dest-bahir-dar.jpg' },
  { city: 'Hawassa', img: '/images/home/dest-hawassa.png' },
  { city: 'Dire Dawa', img: '/images/home/dest-dire-dawa.jpg' },
];

const PROPERTY_TYPES = [
  { type: 'HOUSE', label: 'Houses & Villas', img: '/images/home/type-house.jpg' },
  { type: 'APARTMENT', label: 'Apartments', img: '/images/home/type-apartment.png' },
  { type: 'TOWNHOUSE', label: 'Townhouses', img: '/images/home/type-townhouse.jpg' },
  { type: 'COMMERCIAL', label: 'Commercial', img: '/images/home/type-commercial.jpg' },
  { type: 'LAND', label: 'Land & Plots', img: '/images/home/type-land.jpg' },
];

export function HomePage() {
  const { user } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [featured, setFeatured] = useState([]);
  const [plans, setPlans] = useState([]);
  const [favIds, setFavIds] = useState(new Set());
  const [loading, setLoading] = useState(true);
  const [heroFilters, setHeroFilters] = useState({ query: '', city: '', propertyType: '' });
  const [heroError, setHeroError] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [res, planRes] = await Promise.all([
          propertyApi.listPublic({ page: 0, size: 6, sort: 'newest' }),
          subscriptionApi.plans().catch(() => null),
        ]);
        if (active) {
          setFeatured(res?.data?.items || []);
          setPlans(planRes?.data || []);
        }
        if (user) {
          const favRes = await favoriteApi.list(0, 100).catch(() => null);
          if (active && favRes?.data?.items) {
            setFavIds(new Set(favRes.data.items.map((f) => f.propertyId)));
          }
        }
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => { active = false; };
  }, [user]);

  const handleSearch = (e) => {
    e.preventDefault();
    const qErr = validateSearchKeyword(heroFilters.query);
    if (qErr) { setHeroError(qErr); return; }
    const cityErr = validateLocation(heroFilters.city, false);
    if (cityErr) { setHeroError(cityErr); return; }
    setHeroError('');
    const params = new URLSearchParams();
    if (heroFilters.query.trim()) params.set('query', heroFilters.query.trim());
    if (heroFilters.city.trim()) params.set('city', heroFilters.city.trim());
    if (heroFilters.propertyType) params.set('propertyType', heroFilters.propertyType);
    navigate(`/properties?${params.toString()}`);
  };

  const toggleFav = async (propertyId, isFav) => {
    if (!user) return navigate('/login');
    if (isFav) {
      await favoriteApi.remove(propertyId);
      setFavIds((s) => { const n = new Set(s); n.delete(propertyId); return n; });
    } else {
      await favoriteApi.add(propertyId);
      setFavIds((s) => new Set(s).add(propertyId));
    }
  };

  return (
    <>
      <section className="hero-section" style={{ backgroundImage: "url('/images/hero-villa-twilight.jpg')" }}>
        <div className="hero-overlay" />
        <div className="container">
          <div className="hero-content">
            <span className="badge badge-gold" style={{ marginBottom: '12px' }}>
              <ShieldCheck size={14} /> {t('heroBadge')}
            </span>
            <h1>{t('heroTitle')}</h1>
            <p className="hero-subtitle">
              {t('heroSubtitle')}
            </p>
            <SmartSearchBar
              variant="hero"
              filters={heroFilters}
              onChange={setHeroFilters}
              onSubmit={handleSearch}
              errorText={heroError}
              labels={{
                keywordPlaceholder: t('searchKeywordPlaceholder'),
                cityPlaceholder: t('searchCityPlaceholder'),
                searchBtn: t('searchBtn'),
              }}
            />
          </div>
        </div>
      </section>

      <section className="container page-section">
        <div className="section-header">
          <div>
            <h2>{t('exploreByCity')}</h2>
            <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>{t('exploreByCitySub')}</p>
          </div>
          <Link to="/properties" className="btn btn-outline btn-sm">{t('viewAllListings')}</Link>
        </div>
        <div className="home-grid-5">
          {DESTINATIONS.map((d) => (
            <Link key={d.city} to={`/properties?city=${encodeURIComponent(d.city)}`} className="property-card">
              <div className="property-card-media" style={{ aspectRatio: '4 / 3' }}>
                <img src={d.img} alt={d.city} loading="lazy" />
              </div>
              <div className="property-card-body" style={{ padding: '12px' }}>
                <strong style={{ color: 'var(--color-navy)' }}>{d.city}</strong>
              </div>
            </Link>
          ))}
        </div>
      </section>

      <section className="container page-section" style={{ paddingTop: 0 }}>
        <h2>{t('browseByType')}</h2>
        <div className="home-grid-5" style={{ marginTop: '16px' }}>
          {PROPERTY_TYPES.map((item) => (
            <Link key={item.type} to={`/properties?propertyType=${item.type}`} className="property-card">
              <div className="property-card-media" style={{ aspectRatio: '4 / 3' }}>
                <img src={item.img} alt={item.label} loading="lazy" />
              </div>
              <div className="property-card-body" style={{ padding: '12px' }}>
                <strong style={{ color: 'var(--color-navy)' }}>{item.label}</strong>
              </div>
            </Link>
          ))}
        </div>
      </section>

      <section className="container page-section" style={{ paddingTop: 0 }}>
        <div className="section-header">
          <h2>{t('latestListings')}</h2>
          <Link to="/properties" className="btn btn-primary btn-sm">{t('browseMarketplace')}</Link>
        </div>
        {loading ? (
          <LoadingState message="Loading verified properties..." />
        ) : featured.length === 0 ? (
          <EmptyState title="No published listings yet" description="Verified listings will appear here once approved and published." />
        ) : (
          <div className="grid-3">
            {featured.map((p) => (
              <PropertyCard key={p.id} property={p} isFavorite={favIds.has(p.id)} onToggleFavorite={toggleFav} />
            ))}
          </div>
        )}
      </section>

      <section className="container page-section" style={{ paddingTop: 0 }}>
        <div className="home-accent-heading">
          <span className="home-gold-vline" aria-hidden="true" />
          <div>
            <h2 style={{ marginBottom: '4px' }}>How Bet Net Works</h2>
            <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
              Discover verified listings across Ethiopia and connect with trusted sellers.
            </p>
          </div>
        </div>

        <div className="how-works-grid">
          <article className="how-works-card">
            <img src="/images/home/type-house.jpg" alt="Search verified Ethiopian properties" className="how-works-thumb" loading="lazy" />
            <div className="how-works-body">
              <span className="how-works-icon"><Search size={17} /></span>
              <h3>1. Search Verified Properties</h3>
              <p>Browse verified listings by Ethiopian city, sub-city, neighborhood, ETB price range, and live map pins.</p>
            </div>
          </article>

          <article className="how-works-card">
            <img src="/images/sellers-hero-villa.jpg" alt="Seller and property verification" className="how-works-thumb" loading="lazy" />
            <div className="how-works-body">
              <span className="how-works-icon"><ShieldCheck size={17} /></span>
              <h3>2. Seller &amp; Property Verification</h3>
              <p>Sellers verify identity and ownership deeds separately before administrators approve listings for publication.</p>
            </div>
          </article>

          <article className="how-works-card">
            <img src="/images/interior-luxury-suite.jpg" alt="Schedule property viewings" className="how-works-thumb" loading="lazy" />
            <div className="how-works-body">
              <span className="how-works-icon"><Calendar size={17} /></span>
              <h3>3. Connect &amp; Schedule Viewings</h3>
              <p>Send inquiries, request viewing appointments, or submit purchase requests directly with full tracking.</p>
            </div>
          </article>
        </div>

        <div className="audience-grid">
          <div className="audience-card">
            <div>
              <div className="audience-card-head">
                <Users size={22} color="#08182D" />
                <h3>For Property Buyers</h3>
              </div>
              <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>
                Search verified listings, save favorites, message sellers, and book viewings free of charge.
              </p>
            </div>
            <div className="audience-card-actions">
              <Link to="/properties" className="btn btn-primary btn-sm">
                Browse Properties <ArrowRight size={15} />
              </Link>
              <Link to="/for-buyers" className="btn btn-outline btn-sm">Buyer Guide</Link>
            </div>
          </div>

          <div className="audience-card">
            <div>
              <div className="audience-card-head">
                <Home size={22} color="#08182D" />
                <h3>For Property Sellers</h3>
              </div>
              <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>
                Complete seller verification, upload ownership documents, choose a capacity plan, and publish listings.
              </p>
            </div>
            <div className="audience-card-actions">
              <Link to="/for-sellers" className="btn btn-outline btn-sm">Seller Guide</Link>
              <Link to="/subscriptions/plans" className="btn btn-gold btn-sm">
                View Plans <ArrowRight size={15} />
              </Link>
            </div>
          </div>
        </div>
      </section>

      <section className="container page-section" style={{ paddingTop: 0 }}>
        <div className="seller-promo-banner">
          <img src="/images/home/dest-addis-ababa.jpg" alt="" aria-hidden="true" className="seller-promo-bg" />
          <div className="seller-promo-overlay" />
          <div className="seller-promo-content">
            <div className="seller-promo-left">
              <div className="seller-promo-badge">
                <ShieldCheck size={24} />
              </div>
              <span className="home-gold-vline" aria-hidden="true" />
              <div>
                <h2 style={{ color: '#FFFFFF', marginBottom: '4px', fontSize: 'clamp(1.35rem, 2.5vw, 1.85rem)' }}>
                  List Your Property With <span style={{ color: '#D6A642' }}>Confidence</span>
                </h2>
                <p style={{ color: 'var(--color-text-inverse-muted)', margin: 0 }}>
                  {t('sellerCtaBody')}
                </p>
              </div>
            </div>
            <Link to={user ? '/seller/onboarding' : '/register'} className="btn btn-gold">
              {t('becomeVerifiedSeller')} <ArrowRight size={16} />
            </Link>
          </div>
        </div>
      </section>

      {plans.length > 0 && (
        <section className="container page-section" style={{ paddingTop: 0 }}>
          <div className="section-header" style={{ marginBottom: '12px' }}>
            <div className="home-accent-heading">
              <span className="home-gold-vline" aria-hidden="true" />
              <div>
                <h2 style={{ marginBottom: '4px' }}>Seller Subscription Plans</h2>
                <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
                  Choose a plan that fits your needs. Manual bank or Telebirr verification, 7-day grace period, no auto-renewal.
                </p>
              </div>
            </div>
            <Link to="/subscriptions/plans" className="btn btn-outline btn-sm">
              <Scale size={15} /> Compare Plans
            </Link>
          </div>

          <div className="plan-cards-grid">
            {plans.slice(0, 3).map((plan, idx) => {
              const isPopular = idx === 1 || String(plan.name).toLowerCase().includes('growth');
              const IconComp = idx === 0 ? Send : idx === 1 ? Crown : Gem;
              return (
                <article key={plan.id} className={`plan-card ${isPopular ? 'popular' : ''}`}>
                  {isPopular && <span className="plan-popular-tag">Most Popular</span>}
                  <div className="plan-card-top">
                    <div className="plan-card-title-row">
                      <span className="plan-icon-circle"><IconComp size={18} /></span>
                      <h3 style={{ margin: 0 }}>{plan.name}</h3>
                    </div>
                    <span className="plan-interval-pill">
                      {Number(plan.price) === 0 ? 'FREE' : plan.billingInterval}
                    </span>
                  </div>
                  <div className="plan-price-display tabular-nums">
                    {formatMoney(plan.price, plan.currency || 'ETB')}
                  </div>
                  <p style={{ color: 'var(--color-text-muted-strong)', fontSize: '0.9rem', margin: 0 }}>
                    {plan.description}
                  </p>
                  <ul className="plan-features-list">
                    {(plan.features || []).slice(0, 4).map((f, fIdx) => (
                      <li key={fIdx}>
                        <CheckCircle2 size={15} color="#08182D" style={{ flexShrink: 0 }} />
                        <span>{f}</span>
                      </li>
                    ))}
                  </ul>
                  <Link
                    to="/subscriptions/plans"
                    className={`btn ${isPopular ? 'btn-gold' : 'btn-outline'}`}
                    style={{ width: '100%' }}
                  >
                    View Plan Details <ArrowRight size={15} />
                  </Link>
                </article>
              );
            })}
          </div>
        </section>
      )}

      <section className="container page-section" style={{ paddingTop: 0 }}>
        <div className="bottom-support-grid">
          <div className="faq-dark-card">
            <span className="faq-gold-circle" aria-hidden="true">?</span>
            <div>
              <h3 style={{ color: '#FFFFFF', marginBottom: '6px' }}>Frequently Asked Questions</h3>
              <p style={{ color: 'var(--color-text-inverse-muted)', fontSize: '0.92rem', margin: '0 0 16px' }}>
                Learn how seller &amp; property verification work, how the 2% buyer and 2% seller commission agreements apply upon sale completion, and how manual payments are verified.
              </p>
              <Link to="/faq" className="btn btn-outline-inverse btn-sm" style={{ borderColor: '#D6A642', color: '#E9C982' }}>
                Read FAQs <ArrowRight size={15} />
              </Link>
            </div>
          </div>

          <div className="support-light-card">
            <span className="plan-icon-circle" style={{ width: '42px', height: '42px' }}>
              <Headphones size={20} />
            </span>
            <div>
              <h3 style={{ color: '#08182D', marginBottom: '6px' }}>Need Support? Contact Bet Net</h3>
              <p style={{ color: 'var(--color-text-muted-strong)', fontSize: '0.92rem', margin: '0 0 16px' }}>
                Have questions about a listing, verification status, or a transaction? Send a message directly to the Bet Net team.
              </p>
              <Link to="/contact" className="btn btn-primary btn-sm">
                <Mail size={15} /> Contact Us
              </Link>
            </div>
          </div>
        </div>
      </section>
    </>
  );
}

export function PropertyListPage() {
  const { user } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const [data, setData] = useState(null);
  const [favIds, setFavIds] = useState(new Set());
  const [selectedId, setSelectedId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const [filters, setFilters] = useState({
    query: searchParams.get('query') || '',
    city: searchParams.get('city') || '',
    propertyType: searchParams.get('propertyType') || '',
    minPrice: searchParams.get('minPrice') || '',
    maxPrice: searchParams.get('maxPrice') || '',
    bedrooms: searchParams.get('bedrooms') || '',
    bathrooms: searchParams.get('bathrooms') || '',
    sort: searchParams.get('sort') || 'newest',
  });
  const page = Number(searchParams.get('page') || 0);
  const activeLocationQuery = searchParams.get('city') || searchParams.get('query') || '';

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    setSelectedId(null);
    const activeParams = {
      query: searchParams.get('query') || '',
      city: searchParams.get('city') || '',
      propertyType: searchParams.get('propertyType') || '',
      listingType: 'FOR_SALE',
      minPrice: searchParams.get('minPrice') || '',
      maxPrice: searchParams.get('maxPrice') || '',
      bedrooms: searchParams.get('bedrooms') || '',
      bathrooms: searchParams.get('bathrooms') || '',
      sort: searchParams.get('sort') || 'newest',
      page,
      size: 12,
    };
    (async () => {
      try {
        const res = await propertyApi.listPublic(activeParams);
        if (active) setData(res?.data || null);
        if (user) {
          const favRes = await favoriteApi.list(0, 100).catch(() => null);
          if (active && favRes?.data?.items) {
            setFavIds(new Set(favRes.data.items.map((f) => f.propertyId)));
          }
        }
      } catch (err) {
        if (active) setError(err);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => { active = false; };
  }, [searchParams, user, page]);

  const [filterError, setFilterError] = useState('');

  // Debounce valid filter changes (350ms) so search & map stay synchronized without extra API requests
  useEffect(() => {
    const qErr = validateSearchKeyword(filters.query);
    const locErr = validateLocation(filters.city, false);
    const priceErr = validatePriceRange(filters.minPrice, filters.maxPrice);
    if (qErr || locErr || priceErr) return;

    const timer = setTimeout(() => {
      const next = new URLSearchParams();
      Object.entries(filters).forEach(([k, v]) => {
        if (v && String(v).trim()) next.set(k, String(v).trim());
      });
      next.set('page', '0');
      const current = new URLSearchParams(searchParams);
      current.set('page', '0');
      if (next.toString() !== current.toString()) {
        setSearchParams(next);
      }
    }, 350);
    return () => clearTimeout(timer);
  }, [filters, searchParams, setSearchParams]);

  const applyFilters = (e) => {
    e.preventDefault();
    const qErr = validateSearchKeyword(filters.query);
    if (qErr) {
      setFilterError(qErr);
      return;
    }
    const locErr = validateLocation(filters.city, false);
    if (locErr) {
      setFilterError(locErr);
      return;
    }
    const priceErr = validatePriceRange(filters.minPrice, filters.maxPrice);
    if (priceErr) {
      setFilterError(priceErr);
      return;
    }
    setFilterError('');
    const next = new URLSearchParams();
    Object.entries(filters).forEach(([k, v]) => { if (v && String(v).trim()) next.set(k, String(v).trim()); });
    next.set('page', '0');
    setSearchParams(next);
  };

  const resetFilters = () => {
    setFilterError('');
    const cleared = {
      query: '',
      city: '',
      propertyType: '',
      minPrice: '',
      maxPrice: '',
      bedrooms: '',
      bathrooms: '',
      sort: 'newest',
    };
    setFilters(cleared);
    setSearchParams(new URLSearchParams({ page: '0' }));
  };

  const changePage = (nextPage) => {
    const next = new URLSearchParams(searchParams);
    next.set('page', String(nextPage));
    setSearchParams(next);
  };

  const toggleFav = async (propertyId, isFav) => {
    if (!user) return navigate('/login');
    if (isFav) {
      await favoriteApi.remove(propertyId);
      setFavIds((s) => { const n = new Set(s); n.delete(propertyId); return n; });
    } else {
      await favoriteApi.add(propertyId);
      setFavIds((s) => new Set(s).add(propertyId));
    }
  };

  const handleMarkerSelect = (id) => {
    setSelectedId(id);
    const el = document.getElementById(`property-card-${id}`);
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
  };

  const items = data?.items || [];

  return (
    <div className="container page-section">
      <div className="section-header">
        <div>
          <h1>{t('marketplaceTitle')}</h1>
          <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
            <strong className="tabular-nums">{data?.totalElements ?? 0}</strong> {t('verifiedListingsMatch')}
          </p>
        </div>
      </div>

      <SmartSearchBar
        variant="marketplace"
        filters={filters}
        onChange={setFilters}
        onSubmit={applyFilters}
        onReset={resetFilters}
        loading={loading}
        errorText={filterError}
        labels={{ searchBtn: t('searchBtn'), resetFiltersBtn: t('resetFiltersBtn') }}
      />

      <ErrorBanner error={error} />

      <div className="marketplace-split">
        <EthiopiaPropertyMap
          properties={items}
          selectedId={selectedId}
          onSelectProperty={handleMarkerSelect}
          locationQuery={activeLocationQuery}
        />

        <div>
          {loading ? (
            <LoadingState />
          ) : items.length === 0 ? (
            <EmptyState
              title={t('noPropertiesFound')}
              description={t('noPropertiesHint')}
              action={
                <button type="button" className="btn btn-primary btn-sm" onClick={resetFilters}>
                  Clear All Filters
                </button>
              }
            />
          ) : (
            <>
              <div className="grid-2">
                {items.map((p) => (
                  <PropertyCard
                    key={p.id}
                    property={p}
                    isFavorite={favIds.has(p.id)}
                    onToggleFavorite={toggleFav}
                    selected={p.id === selectedId}
                    onSelect={(id) => setSelectedId(id)}
                  />
                ))}
              </div>
              <Pagination page={data.page} totalPages={data.totalPages} onPageChange={changePage} />
            </>
          )}
        </div>
      </div>
    </div>
  );
}

export function PublicSellerPage() {
  const { userId } = useParams();
  const [catalog, setCatalog] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    setLoading(true);
    propertyApi.publicSellerCatalog(userId)
      .then((res) => setCatalog(res?.data || null))
      .catch(setError)
      .finally(() => setLoading(false));
  }, [userId]);

  if (loading) return <div className="container page-section"><LoadingState /></div>;
  if (error) return <div className="container page-section"><ErrorBanner error={error} /></div>;
  if (!catalog) return <div className="container page-section"><EmptyState title="Seller not found" /></div>;

  return (
    <div className="container page-section">
      <div className="card" style={{ marginBottom: '24px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
          <div>
            <h1>{catalog.displayName || catalog.fullName}</h1>
            <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>{catalog.bio || 'Verified Bet Net Seller'}</p>
          </div>
          <StatusBadge status={catalog.verificationStatus} />
        </div>
      </div>
      <h2>Published Properties</h2>
      {!catalog.properties?.items?.length ? (
        <EmptyState title="No published listings" />
      ) : (
        <div className="grid-3" style={{ marginTop: '16px' }}>
          {catalog.properties.items.map((p) => <PropertyCard key={p.id} property={p} />)}
        </div>
      )}
    </div>
  );
}

export function PlansPage() {
  const { user, isSeller } = useAuth();
  const navigate = useNavigate();
  const [plans, setPlans] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  useEffect(() => {
    subscriptionApi.plans()
      .then((res) => setPlans(res?.data || []))
      .catch(setError)
      .finally(() => setLoading(false));
  }, []);

  const handleSelect = async (plan) => {
    if (!user) return navigate('/login');
    if (!isSeller) return navigate('/seller/onboarding');
    setError(null);
    try {
      const res = await subscriptionApi.create(plan.id, false);
      const sub = res?.data;
      if (Number(plan.price) > 0) {
        navigate(`/payments/checkout?planId=${plan.id}&subscriptionId=${sub.id}`);
      } else {
        setSuccess(`Activated ${plan.name} plan.`);
      }
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="container page-section">
      <div className="home-accent-heading" style={{ marginBottom: '12px' }}>
        <span className="home-gold-vline" aria-hidden="true" />
        <div>
          <h1 style={{ marginBottom: '4px' }}>Seller Subscription Plans</h1>
          <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
            Buyers browse and contact sellers free of charge. Sellers choose a plan based on active listing capacity. Manual bank or Telebirr verification, 7-day grace period, no automatic renewal.
          </p>
        </div>
      </div>
      <ErrorBanner error={error} />
      <SuccessBanner message={success} />
      {loading ? <LoadingState /> : (
        <div className="plan-cards-grid">
          {plans.map((plan, idx) => {
            const isPopular = idx === 1 || String(plan.name).toLowerCase().includes('growth');
            const IconComp = idx === 0 ? Send : idx === 1 ? Crown : Gem;
            return (
              <article key={plan.id} className={`plan-card ${isPopular ? 'popular' : ''}`}>
                {isPopular && <span className="plan-popular-tag">Most Popular</span>}
                <div className="plan-card-top">
                  <div className="plan-card-title-row">
                    <span className="plan-icon-circle"><IconComp size={18} /></span>
                    <h3 style={{ margin: 0 }}>{plan.name}</h3>
                  </div>
                  <span className="plan-interval-pill">
                    {Number(plan.price) === 0 ? 'FREE' : plan.billingInterval}
                  </span>
                </div>
                <div className="plan-price-display tabular-nums">
                  {formatMoney(plan.price, plan.currency || 'ETB')}
                </div>
                <p style={{ color: 'var(--color-text-muted-strong)', fontSize: '0.9rem', margin: 0 }}>
                  {plan.description}
                </p>
                <ul className="plan-features-list">
                  {(plan.features || []).map((f, fIdx) => (
                    <li key={fIdx}>
                      <CheckCircle2 size={15} color="#08182D" style={{ flexShrink: 0 }} />
                      <span>{f}</span>
                    </li>
                  ))}
                </ul>
                <button
                  type="button"
                  className={`btn ${isPopular ? 'btn-gold' : 'btn-primary'}`}
                  style={{ width: '100%' }}
                  onClick={() => handleSelect(plan)}
                >
                  {Number(plan.price) > 0 ? 'Select & Pay via Bank/Telebirr' : 'Activate Free Plan'}
                </button>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}

const INFO_CONTENT = {
  about: {
    title: 'About Bet Net',
    body: 'Bet Net is a verification-first real estate marketplace built for the Ethiopian property market. Every seller and property listing undergoes structured document verification and optional field inspection before public publication.',
  },
  'how-it-works': {
    title: 'How Bet Net Works',
    body: '1. Buyers browse verified listings and contact sellers or book viewing appointments for free. 2. Sellers verify their identity/business, submit property ownership documents, and choose a listing capacity plan. 3. Inspectors submit field findings and administrators make final approval decisions.',
  },
  contact: {
    title: 'Contact Bet Net Support',
    body: 'Need assistance with seller verification, property inspections, or manual bank/Telebirr payment confirmation? Reach our operations team at support@betnet.et or submit a report from your account dashboard.',
  },
  faq: {
    title: 'Frequently Asked Questions',
    body: 'Does Bet Net charge sales commission? No — zero commission. Are subscriptions auto-renewed? No — sellers renew manually with a 7-day grace period after expiration. How are payments verified? Via uploaded bank transfer or Telebirr receipts reviewed by an administrator.',
  },
  terms: {
    title: 'Terms of Service',
    body: 'Sellers must submit authentic ownership or authorization documents. Fraudulent listings or unverified claims result in immediate suspension and audit logging.',
  },
  privacy: {
    title: 'Privacy Policy',
    body: 'Sensitive identity documents, property deeds, and payment receipts are stored privately and accessed only by authorized reviewers and administrators.',
  },
};

export function InfoPage({ pageKey }) {
  const item = INFO_CONTENT[pageKey] || INFO_CONTENT.about;
  return (
    <div className="container page-section">
      <div className="card">
        <h1>{item.title}</h1>
        <p style={{ fontSize: '1.02rem', color: 'var(--color-text-muted-strong)' }}>{item.body}</p>
      </div>
    </div>
  );
}
