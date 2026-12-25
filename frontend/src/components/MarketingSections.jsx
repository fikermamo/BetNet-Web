import { Link } from 'react-router-dom';
import {
  ArrowRight,
  CheckCircle2,
  CloudUpload,
  Eye,
  FileText,
  Handshake,
  Headphones,
  Home,
  Landmark,
  Lock,
  MapPin,
  Search,
  ShieldCheck,
  SlidersHorizontal,
  Tag,
  Target,
  UserCheck,
  Users,
  Calendar,
  MessageSquare,
} from 'lucide-react';

const ICON_MAP = {
  Home,
  ShieldCheck,
  CloudUpload,
  Headphones,
  FileText,
  Landmark,
  UserCheck,
  Handshake,
  Search,
  SlidersHorizontal,
  MapPin,
  MessageSquare,
  Tag,
  Calendar,
  Target,
  Eye,
  Lock,
  Users,
};

export function DynamicIcon({ name, size = 24, className = '' }) {
  const Icon = ICON_MAP[name] || ShieldCheck;
  return <Icon size={size} className={className} aria-hidden="true" />;
}

export function WaveHero({
  badge,
  titleBefore,
  titleGold,
  subtitle,
  primaryCta,
  secondaryCta,
  checklist = [],
  image,
  imageAlt,
  goldWaveAccent = false,
  rightSlot = null,
}) {
  return (
    <section className="marketing-hero">
      {image && !rightSlot && (
        <img src={image} alt={imageAlt || ''} className="marketing-hero-bg" />
      )}
      <div className="marketing-hero-overlay" />
      <div className="marketing-container marketing-hero-grid">
        <div className="marketing-hero-copy">
          <span className="marketing-pill-badge">{badge}</span>
          <h1>
            {titleBefore}
            <span className="gold-text">{titleGold}</span>
          </h1>
          <p className="marketing-hero-sub">{subtitle}</p>
          <div className="marketing-hero-actions">
            {primaryCta && (
              <Link to={primaryCta.to} className="mkt-btn mkt-btn-gold">
                <span>{primaryCta.label}</span>
                <ArrowRight size={16} />
              </Link>
            )}
            {secondaryCta && (
              <Link to={secondaryCta.to} className="mkt-btn mkt-btn-outline">
                {secondaryCta.label}
              </Link>
            )}
          </div>
          {checklist.length > 0 && (
            <ul className="marketing-hero-checklist">
              {checklist.map((item) => (
                <li key={item}>
                  <CheckCircle2 size={16} color="#F5B82E" aria-hidden="true" />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          )}
        </div>
        {rightSlot && <div className="marketing-hero-right">{rightSlot}</div>}
      </div>

      <svg
        className="marketing-hero-wave"
        viewBox="0 0 1440 90"
        preserveAspectRatio="none"
        aria-hidden="true"
      >
        {goldWaveAccent && (
          <path
            d="M0,45 C380,95 960,5 1440,60 L1440,90 L0,90 Z"
            fill="#F5B82E"
            opacity="0.92"
          />
        )}
        <path
          d="M0,64 C420,18 980,88 1440,36 L1440,90 L0,90 Z"
          fill="#F8F9FC"
        />
      </svg>
    </section>
  );
}

export function SectionHeading({ title, subtitle, light = false }) {
  return (
    <div className={`mkt-section-heading ${light ? 'light' : ''}`}>
      <h2>{title}</h2>
      {subtitle && <p>{subtitle}</p>}
    </div>
  );
}

export function FeatureCard({ icon, title, text, iconTone = 'gold' }) {
  return (
    <article className="mkt-feature-card">
      <div className={`mkt-feature-icon ${iconTone}`}>
        <DynamicIcon name={icon} size={26} />
      </div>
      <h3>{title}</h3>
      <p>{text}</p>
    </article>
  );
}

export function ProcessSteps({ steps, variant = 'navy' }) {
  return (
    <div className={`mkt-process-row ${variant}`}>
      {steps.map((step, idx) => (
        <div key={step.label} className="mkt-process-item">
          <div className="mkt-process-step">
            <span className="mkt-step-num">{idx + 1}</span>
            <div className="mkt-step-circle">
              <DynamicIcon name={step.icon} size={20} />
            </div>
            <span className="mkt-step-label">{step.label}</span>
          </div>
          {idx < steps.length - 1 && (
            <ArrowRight size={18} className="mkt-step-arrow" aria-hidden="true" />
          )}
        </div>
      ))}
    </div>
  );
}

export function CTABanner({ icon = 'Handshake', title, subtitle, buttonLabel, to, image, imageAlt }) {
  return (
    <section className="mkt-section">
      <div className="marketing-container">
        <div className="mkt-cta-banner">
          {image && <img src={image} alt={imageAlt || ''} className="mkt-cta-bg" />}
          <div className="mkt-cta-overlay" />
          <div className="mkt-cta-content">
            <div className="mkt-cta-left">
              <div className="mkt-cta-icon">
                <DynamicIcon name={icon} size={34} />
              </div>
              <div>
                <h2>{title}</h2>
                <p>{subtitle}</p>
              </div>
            </div>
            <Link to={to} className="mkt-btn mkt-btn-gold">
              <span>{buttonLabel}</span>
              <ArrowRight size={16} />
            </Link>
          </div>
        </div>
      </div>
    </section>
  );
}
