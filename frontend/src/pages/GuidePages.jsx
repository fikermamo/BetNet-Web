import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Calendar,
  CheckCircle2,
  Home,
  Lock,
  Mail,
  MapPin,
  MessageSquare,
  Search,
  ShieldCheck,
  UserCheck,
} from 'lucide-react';
import { contactApi, subscriptionApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import {
  CTABanner,
  DynamicIcon,
  FeatureCard,
  ProcessSteps,
  SectionHeading,
  WaveHero,
} from '../components/MarketingSections';
import { ABOUT_PAGE_CONTENT, BUYERS_PAGE_CONTENT, SELLERS_PAGE_CONTENT } from '../content/guideContent';
import { ErrorBanner, FieldError, formatMoney, SuccessBanner } from '../components/UI';
import { sanitizeNameInput, validateEmail, validateFullName } from '../utils/validation';

export function AboutPage() {
  const c = ABOUT_PAGE_CONTENT;

  return (
    <div className="mkt-page">
      <WaveHero
        badge={c.hero.badge}
        titleBefore={c.hero.titleBefore}
        titleGold={c.hero.titleGold}
        subtitle={c.hero.subtitle}
        image={c.hero.image}
        imageAlt={c.hero.imageAlt}
      />

      <section className="mkt-section">
        <div className="marketing-container">
          <div className="mkt-mission-grid">
            {c.missionVision.map((item) => (
              <article key={item.key} className={`mkt-mission-card ${item.variant}`}>
                <DynamicIcon name={item.icon} size={32} className="gold-text" />
                <h2>{item.title}</h2>
                <div className="mkt-gold-bar" />
                <p>{item.text}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container">
          <SectionHeading title={c.challenges.title} />
          <div className="mkt-grid-4">
            {c.challenges.cards.map((card) => (
              <FeatureCard
                key={card.title}
                icon={card.icon}
                title={card.title}
                text={card.text}
                iconTone="navy"
              />
            ))}
          </div>
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container">
          <SectionHeading title={c.trust.title} subtitle={c.trust.subtitle} />
          <div className="mkt-trust-grid">
            {c.trust.items.map((item) => (
              <div key={item.label} className="mkt-trust-pill">
                <span className="mkt-trust-icon">
                  <DynamicIcon name={item.icon} size={18} />
                </span>
                <span>{item.label}</span>
              </div>
            ))}
          </div>
        </div>
      </section>

      <CTABanner
        icon={c.cta.icon}
        title={c.cta.title}
        subtitle={c.cta.subtitle}
        buttonLabel={c.cta.buttonLabel}
        to="/properties"
        image={c.cta.image}
        imageAlt={c.cta.imageAlt}
      />
    </div>
  );
}

export function ForBuyersPage() {
  const { user } = useAuth();
  const c = BUYERS_PAGE_CONTENT;

  return (
    <div className="mkt-page">
      <WaveHero
        badge={c.hero.badge}
        titleBefore={c.hero.titleBefore}
        titleGold={c.hero.titleGold}
        subtitle={c.hero.subtitle}
        primaryCta={{ label: c.hero.primaryLabel, to: '/properties' }}
        secondaryCta={{
          label: user ? 'Go to Dashboard' : c.hero.secondaryLabel,
          to: user ? '/dashboard' : '/register',
        }}
        image={c.hero.image}
        imageAlt={c.hero.imageAlt}
        goldWaveAccent
      />

      <section className="mkt-section">
        <div className="marketing-container">
          <SectionHeading title={c.howItWorks.title} subtitle={c.howItWorks.subtitle} />
          <ProcessSteps steps={c.howItWorks.steps} />
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container">
          <div className="mkt-cream-panel">
            <img src={c.smartSearch.image} alt={c.smartSearch.imageAlt} className="mkt-split-photo" />
            <div>
              <h2>{c.smartSearch.title}</h2>
              <p>{c.smartSearch.subtitle}</p>
              <ul className="mkt-check-list">
                {c.smartSearch.checks.map((item) => (
                  <li key={item}>
                    <CheckCircle2 size={18} color="#E0A41C" aria-hidden="true" />
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container">
          <SectionHeading title={c.whyChoose.title} subtitle={c.whyChoose.subtitle} />
          <div className="mkt-grid-4">
            {c.whyChoose.cards.map((card) => (
              <FeatureCard
                key={card.title}
                icon={card.icon}
                title={card.title}
                text={card.text}
                iconTone="navy"
              />
            ))}
          </div>
        </div>
      </section>

      <CTABanner
        icon={c.cta.icon}
        title={c.cta.title}
        subtitle={c.cta.subtitle}
        buttonLabel={c.cta.buttonLabel}
        to="/properties"
        image={c.cta.image}
        imageAlt={c.cta.imageAlt}
      />
    </div>
  );
}

export function ForSellersPage() {
  const { user, isSeller } = useAuth();
  const [livePlans, setLivePlans] = useState([]);
  const [showDocDetails, setShowDocDetails] = useState(false);

  useEffect(() => {
    subscriptionApi.plans()
      .then((r) => setLivePlans(r?.data || []))
      .catch(() => {});
  }, []);

  const c = SELLERS_PAGE_CONTENT;
  const registerTarget = isSeller ? '/seller/properties/new' : user ? '/seller/onboarding' : '/register';

  const displayPlans = livePlans.length >= 3
    ? livePlans.slice(0, 3).map((p, idx) => ({
        key: p.id,
        name: p.name,
        price: Number(p.price) === 0 ? 'Free' : formatMoney(p.price, p.currency || 'ETB'),
        period: Number(p.price) === 0 ? 'a month' : `per ${String(p.billingInterval || 'month').toLowerCase()}`,
        limit: `Up to ${p.maxActiveListings} active ${p.maxActiveListings === 1 ? 'listing' : 'listings'}`,
        cta: Number(p.price) === 0 ? 'Get Started' : 'Choose Plan',
        featured: idx === 1,
        badge: idx === 1 ? 'Most Popular' : null,
      }))
    : c.plans.tiers;

  return (
    <div className="mkt-page">
      <WaveHero
        badge={c.hero.badge}
        titleBefore={c.hero.titleBefore}
        titleGold={c.hero.titleGold}
        subtitle={c.hero.subtitle}
        primaryCta={{ label: isSeller ? 'Add New Property' : c.hero.ctaLabel, to: registerTarget }}
        checklist={c.hero.checklist}
        image={c.hero.image}
        imageAlt={c.hero.imageAlt}
      />

      <section className="mkt-section">
        <div className="marketing-container">
          <SectionHeading title={c.whySell.title} subtitle={c.whySell.subtitle} />
          <div className="mkt-grid-4">
            {c.whySell.cards.map((card) => (
              <FeatureCard key={card.title} icon={card.icon} title={card.title} text={card.text} />
            ))}
          </div>
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container mkt-split-2">
          <div>
            <h2>{c.sellerDocs.title}</h2>
            <p>{c.sellerDocs.subtitle}</p>
            <button
              type="button"
              className="mkt-btn mkt-btn-navy"
              onClick={() => setShowDocDetails((v) => !v)}
              aria-expanded={showDocDetails}
            >
              <span>{showDocDetails ? 'Hide Details' : c.sellerDocs.ctaLabel}</span>
              <ArrowRight size={16} />
            </button>
            {showDocDetails && (
              <div className="mkt-doc-list">
                {c.sellerDocs.types.map((item) => (
                  <div key={item.name} className="mkt-doc-item">
                    <strong>{item.name}</strong>
                    <span>{item.docs}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
          <img src={c.sellerDocs.image} alt={c.sellerDocs.imageAlt} className="mkt-split-photo" />
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container">
          <SectionHeading title={c.process.title} />
          <ProcessSteps steps={c.process.steps} />
        </div>
      </section>

      <section className="mkt-section" style={{ paddingTop: 0 }}>
        <div className="marketing-container">
          <div className="mkt-plans-panel">
            <SectionHeading title={c.plans.title} subtitle={c.plans.subtitle} light />
            <div className="mkt-plans-grid">
              {displayPlans.map((tier) => (
                <div key={tier.key} className={`mkt-plan-card ${tier.featured ? 'featured' : ''}`}>
                  {tier.badge && <span className="mkt-plan-popular">{tier.badge}</span>}
                  <div>
                    <h3>{tier.name}</h3>
                    <div className="mkt-plan-price tabular-nums" style={{ marginTop: '12px' }}>{tier.price}</div>
                    <div className="mkt-plan-period">{tier.period}</div>
                  </div>
                  <div className="mkt-plan-limit">{tier.limit}</div>
                  <Link
                    to="/subscriptions/plans"
                    className={`mkt-btn ${tier.featured ? 'mkt-btn-gold' : 'mkt-btn-light'}`}
                  >
                    {tier.cta}
                  </Link>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      <CTABanner
        icon={c.cta.icon}
        title={c.cta.title}
        subtitle={c.cta.subtitle}
        buttonLabel={c.cta.buttonLabel}
        to={registerTarget}
        image={c.cta.image}
        imageAlt={c.cta.imageAlt}
      />
    </div>
  );
}

export function FaqPage() {
  const faqs = [
    {
      q: 'Do buyers pay to browse or contact sellers?',
      a: 'No. Buyers can browse verified listings, save favorites, send inquiries, and request viewing appointments free of charge.',
    },
    {
      q: 'What is the difference between Seller Verification and Property Verification?',
      a: 'Seller Verification confirms who you are (Owner, Authorized Representative, Agent, or Company). Property Verification confirms the specific property documents and optional field inspection before a listing can be published.',
    },
    {
      q: 'Are approved properties published automatically?',
      a: 'No. An approved listing still requires all eligibility checks (approved seller verification, approved property verification, and active subscription capacity) before the seller publishes it.',
    },
    {
      q: 'Do seller subscriptions auto-renew?',
      a: 'No. Subscriptions never auto-renew. Sellers renew manually and receive a 7-day grace period after expiration.',
    },
    {
      q: 'How are subscription payments verified?',
      a: 'Sellers upload their bank transfer or Telebirr receipt with transaction details. An administrator manually reviews and confirms or rejects the payment. Rejected retries create a new payment record.',
    },
    {
      q: 'Are private verification documents visible to the public?',
      a: 'No. Seller IDs, property ownership deeds, and payment receipts are stored privately and accessible only to the submitting seller and authorized administrators.',
    },
  ];

  return (
    <div className="container page-section">
      <div className="card" style={{ marginBottom: '24px' }}>
        <h1>Frequently Asked Questions</h1>
        <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>
          Answers about buyer access, seller and property verification, subscriptions, and document privacy.
        </p>
      </div>
      <div style={{ display: 'grid', gap: '16px' }}>
        {faqs.map((item) => (
          <div key={item.q} className="card">
            <h3 style={{ marginBottom: '6px' }}>{item.q}</h3>
            <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>{item.a}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export function ContactPage() {
  const { user } = useAuth();
  const [form, setForm] = useState({
    subject: 'Property Inquiry Support',
    name: user?.fullName || '',
    email: user?.email || '',
    message: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  useEffect(() => {
    if (user) {
      setForm((f) => ({
        ...f,
        name: f.name || user.fullName || '',
        email: f.email || user.email || '',
      }));
    }
  }, [user]);

  const validateAll = (current) => {
    const errs = {};
    const nameErr = validateFullName(current.name, true);
    if (nameErr) errs.name = nameErr;
    const emailErr = validateEmail(current.email, true);
    if (emailErr) errs.email = emailErr;
    const subj = current.subject?.trim() || '';
    if (subj.length < 3) errs.subject = 'Please select or enter a subject.';
    const msg = current.message?.trim() || '';
    if (msg.length < 10) errs.message = 'Please enter a message of at least 10 characters.';
    else if (msg.length > 2000) errs.message = 'Message must be 2000 characters or fewer.';
    return errs;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;
    setError(null);
    setSuccess('');
    const errs = validateAll(form);
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) return;

    setSubmitting(true);
    try {
      const res = await contactApi.submit({
        name: form.name.trim(),
        email: form.email.trim(),
        subject: form.subject.trim(),
        message: form.message.trim(),
      });
      setSuccess(res?.message || 'Your message has been submitted. Our team will review it shortly.');
      setForm((f) => ({ ...f, message: '' }));
      setFieldErrors({});
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="container page-section">
      <div className="card" style={{ marginBottom: '24px' }}>
        <h1>Contact Bet Net</h1>
        <p style={{ color: 'var(--color-text-muted-strong)', maxWidth: '760px', margin: 0 }}>
          Need help with property discovery, seller verification, commission agreements, viewing appointments, or manual
          bank/Telebirr payment confirmation? Send us a message or use the support channels below.
        </p>
      </div>

      <div className="detail-layout">
        <div className="card">
          <h2 style={{ marginBottom: '12px' }}>Send Us a Message</h2>
          <ErrorBanner error={error} />
          <SuccessBanner message={success} />
          <form onSubmit={handleSubmit} noValidate>
            <div className="form-group">
              <label className="form-label" htmlFor="contact-subject">Subject</label>
              <select
                id="contact-subject"
                className={`form-control ${fieldErrors.subject ? 'is-invalid' : ''}`}
                aria-invalid={Boolean(fieldErrors.subject)}
                value={form.subject}
                onChange={(e) => {
                  const val = e.target.value;
                  setForm({ ...form, subject: val });
                  setFieldErrors((prev) => ({ ...prev, subject: '' }));
                }}
              >
                <option value="Property Inquiry Support">Property Inquiry Support</option>
                <option value="Seller Verification">Seller Verification</option>
                <option value="Buyer Commission & Transaction">Buyer Commission &amp; Transaction</option>
                <option value="Payment Verification">Payment Verification</option>
                <option value="Technical Issue">Technical Issue</option>
                <option value="General Question">General Question</option>
              </select>
              <FieldError error={fieldErrors.subject} />
            </div>

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="contact-name">Full Name</label>
                <input
                  id="contact-name"
                  className={`form-control ${fieldErrors.name ? 'is-invalid' : ''}`}
                  aria-invalid={Boolean(fieldErrors.name)}
                  value={form.name}
                  placeholder="Abebe Tesfaye"
                  onChange={(e) => {
                    const val = sanitizeNameInput(e.target.value);
                    setForm({ ...form, name: val });
                    setFieldErrors((prev) => ({ ...prev, name: validateFullName(val, true) }));
                  }}
                />
                <FieldError error={fieldErrors.name} />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="contact-email">Email Address</label>
                <input
                  id="contact-email"
                  type="email"
                  className={`form-control ${fieldErrors.email ? 'is-invalid' : ''}`}
                  aria-invalid={Boolean(fieldErrors.email)}
                  value={form.email}
                  placeholder="name@example.com"
                  onChange={(e) => {
                    const val = e.target.value;
                    setForm({ ...form, email: val });
                    setFieldErrors((prev) => ({ ...prev, email: validateEmail(val, true) }));
                  }}
                />
                <FieldError error={fieldErrors.email} />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="contact-message">Message</label>
              <textarea
                id="contact-message"
                className={`form-control ${fieldErrors.message ? 'is-invalid' : ''}`}
                aria-invalid={Boolean(fieldErrors.message)}
                rows="5"
                value={form.message}
                placeholder="Describe how our team can help you..."
                onChange={(e) => {
                  const val = e.target.value;
                  setForm({ ...form, message: val });
                  setFieldErrors((prev) => ({
                    ...prev,
                    message: val.trim().length >= 10 ? '' : prev.message,
                  }));
                }}
              />
              <FieldError error={fieldErrors.message} />
            </div>

            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Sending Message...' : 'Send Message'}
            </button>
          </form>
        </div>

        <div style={{ display: 'grid', gap: '16px' }}>
          <div className="card">
            <h3><Mail size={18} style={{ verticalAlign: 'middle', marginRight: '6px' }} />Support Phone &amp; Email</h3>
            <p style={{ color: 'var(--color-text-muted-strong)', margin: '0 0 8px' }}>
              <strong>Phone:</strong> <a href="tel:0979574804">0979574804</a>
            </p>
            <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>
              <strong>Email:</strong> support@betnet.et (configuration placeholder until production mail domain is set)
            </p>
          </div>
          <div className="card">
            <h3><MapPin size={18} style={{ verticalAlign: 'middle', marginRight: '6px' }} />Office Location</h3>
            <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>
              Addis Ababa, Ethiopia (street address configuration placeholder)
            </p>
          </div>
          <div className="card">
            <h3><CheckCircle2 size={18} style={{ verticalAlign: 'middle', marginRight: '6px' }} />Listing Reports &amp; Disputes</h3>
            <p style={{ color: 'var(--color-text-muted-strong)', marginBottom: '10px' }}>
              Signed-in users can also report suspicious listings or open transaction disputes directly from their workspace.
            </p>
            <Link to="/reports/new" className="btn btn-outline btn-sm">Submit a Report</Link>
          </div>
        </div>
      </div>
    </div>
  );
}

export function TermsPage() {
  const sections = [
    {
      title: '1. Platform Scope',
      body: 'Bet Net provides a verified real estate discovery and communication platform connecting buyers and verified sellers in Ethiopia.',
    },
    {
      title: '2. Seller & Document Authenticity',
      body: 'Sellers must submit authentic identity, authorization, and property ownership documents. Fraudulent submissions result in rejection, listing suspension, and audit logging.',
    },
    {
      title: '3. Verification & Publication',
      body: 'Inspectors submit field findings when assigned, and Bet Net administrators make final verification decisions. Approval does not guarantee automatic publication without active subscription eligibility.',
    },
    {
      title: '4. Subscriptions & Manual Payments',
      body: 'Paid seller plans are manually verified via uploaded bank transfer or Telebirr receipts. Subscriptions do not auto-renew and include a 7-day post-expiry grace period.',
    },
  ];
  return (
    <div className="container page-section">
      <div className="card" style={{ marginBottom: '20px' }}>
        <h1>Terms and Conditions</h1>
        <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>Rules governing use of the Bet Net Real Estate Marketplace.</p>
      </div>
      <div style={{ display: 'grid', gap: '16px' }}>
        {sections.map((s) => (
          <div key={s.title} className="card">
            <h3>{s.title}</h3>
            <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>{s.body}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export function PrivacyPage() {
  const sections = [
    {
      title: '1. Account & Contact Data',
      body: 'We collect your name, email address, optional Ethiopian phone number, and hashed password to authenticate your account and deliver notifications.',
    },
    {
      title: '2. Private Verification & Payment Records',
      body: 'Identity documents, property deeds, authorization letters, and bank/Telebirr payment receipts are stored privately and never exposed publicly.',
    },
    {
      title: '3. Access Controls & Audit Logging',
      body: 'Only the submitting owner and authorized Bet Net administrators can access private verification files. Verification decisions and administrative actions are recorded in audit logs.',
    },
  ];
  return (
    <div className="container page-section">
      <div className="card" style={{ marginBottom: '20px' }}>
        <h1>Privacy Policy</h1>
        <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>How Bet Net protects account information and private verification documents.</p>
      </div>
      <div style={{ display: 'grid', gap: '16px' }}>
        {sections.map((s) => (
          <div key={s.title} className="card">
            <h3>{s.title}</h3>
            <p style={{ color: 'var(--color-text-muted-strong)', margin: 0 }}>{s.body}</p>
          </div>
        ))}
      </div>
    </div>
  );
}
