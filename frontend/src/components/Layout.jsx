import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { ChevronDown, LayoutDashboard, LogOut, Mail, MapPin, Menu, Phone, Shield, User, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';

export function Header() {
  const { user, logout, isAdmin, isSeller, isInspector } = useAuth();
  const { lang, setLang, t } = useLanguage();
  const [menuOpen, setMenuOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const profileRef = useRef(null);
  const navigate = useNavigate();

  useEffect(() => {
    const onDocClick = (e) => {
      if (profileRef.current && !profileRef.current.contains(e.target)) {
        setProfileOpen(false);
      }
    };
    document.addEventListener('mousedown', onDocClick);
    return () => document.removeEventListener('mousedown', onDocClick);
  }, []);

  const handleLogout = async () => {
    setMenuOpen(false);
    setProfileOpen(false);
    await logout();
    navigate('/login');
  };

  return (
    <header className="site-header">
      <div className="container header-inner">
        <Link to="/" className="brand-link" onClick={() => setMenuOpen(false)}>
          <img src="/images/bet-net-logo.jpg" alt="Bet Net" className="brand-logo" />
          <span className="brand-text">
            <span className="brand-title">Bet Net</span>
            <span className="brand-subtitle">{t('brandSubtitle')}</span>
          </span>
        </Link>

        <nav className={`nav-links ${menuOpen ? 'open' : ''}`} aria-label="Primary navigation">
          <NavLink to="/" end className="nav-link" onClick={() => setMenuOpen(false)}>
            {t('navHome')}
          </NavLink>
          <NavLink to="/properties" className="nav-link" onClick={() => setMenuOpen(false)}>
            {t('navProperties')}
          </NavLink>
          <NavLink to="/for-sellers" className="nav-link" onClick={() => setMenuOpen(false)}>
            {t('navForSellers')}
          </NavLink>
          <NavLink to="/for-buyers" className="nav-link" onClick={() => setMenuOpen(false)}>
            {t('navForBuyers')}
          </NavLink>
          <NavLink to="/about" className="nav-link" onClick={() => setMenuOpen(false)}>
            {t('navAbout')}
          </NavLink>
          <NavLink to="/contact" className="nav-link" onClick={() => setMenuOpen(false)}>
            {t('navContact')}
          </NavLink>
          <div className="mobile-nav-auth">
            {user ? (
              <>
                <Link to="/dashboard" className="btn btn-header-signin" onClick={() => setMenuOpen(false)}>
                  {t('navDashboard')}
                </Link>
                {isSeller && (
                  <Link to="/seller/properties" className="btn btn-header-signin" onClick={() => setMenuOpen(false)}>
                    {t('navSellerStudio')}
                  </Link>
                )}
                {isInspector && (
                  <Link to="/inspector/inspections" className="btn btn-header-signin" onClick={() => setMenuOpen(false)}>
                    {t('navInspector')}
                  </Link>
                )}
                {isAdmin && (
                  <Link to="/admin" className="btn btn-header-signin" onClick={() => setMenuOpen(false)}>
                    {t('navAdmin')}
                  </Link>
                )}
                <Link to="/notifications" className="btn btn-header-signin" onClick={() => setMenuOpen(false)}>
                  {t('notifications')}
                </Link>
                <button type="button" className="btn btn-header-register" onClick={handleLogout}>
                  {t('signOut')}
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn btn-header-signin" onClick={() => setMenuOpen(false)}>
                  <User size={15} />
                  <span>{t('signIn')}</span>
                </Link>
                <Link to="/register" className="btn btn-header-register" onClick={() => setMenuOpen(false)}>
                  {t('register')}
                </Link>
              </>
            )}
          </div>
        </nav>

        <div className="header-actions">
          <div className="lang-switcher" role="group" aria-label="Language selector">
            <button
              type="button"
              className={`lang-btn ${lang === 'en' ? 'active' : ''}`}
              onClick={() => setLang('en')}
            >
              EN
            </button>
            <button
              type="button"
              className={`lang-btn ${lang === 'am' ? 'active' : ''}`}
              onClick={() => setLang('am')}
            >
              አማ
            </button>
          </div>
          {user ? (
            <div className="user-menu-wrap" ref={profileRef}>
              <button
                type="button"
                className="user-menu-btn"
                aria-expanded={profileOpen}
                aria-haspopup="menu"
                onClick={() => setProfileOpen((o) => !o)}
              >
                <User size={15} />
                <span>{user.fullName || 'Account'}</span>
                <ChevronDown size={14} />
              </button>
              {profileOpen && (
                <div className="user-menu-dropdown" role="menu">
                  <div className="user-menu-header">
                    <div style={{ fontWeight: 700, fontSize: '0.88rem', color: 'var(--color-navy)' }}>{user.fullName}</div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>{user.roles?.join(' · ')}</div>
                  </div>
                  <Link to="/dashboard" className="user-menu-item" role="menuitem" onClick={() => setProfileOpen(false)}>
                    <LayoutDashboard size={15} /> {t('navDashboard')}
                  </Link>
                  <Link to="/profile" className="user-menu-item" role="menuitem" onClick={() => setProfileOpen(false)}>
                    <User size={15} /> Profile &amp; Security
                  </Link>
                  <Link to="/notifications" className="user-menu-item" role="menuitem" onClick={() => setProfileOpen(false)}>
                    {t('notifications')}
                  </Link>
                  {isSeller && (
                    <Link to="/seller/properties" className="user-menu-item" role="menuitem" onClick={() => setProfileOpen(false)}>
                      {t('navSellerStudio')}
                    </Link>
                  )}
                  {isInspector && (
                    <Link to="/inspector/inspections" className="user-menu-item" role="menuitem" onClick={() => setProfileOpen(false)}>
                      {t('navInspector')}
                    </Link>
                  )}
                  {isAdmin && (
                    <Link to="/admin" className="user-menu-item" role="menuitem" onClick={() => setProfileOpen(false)}>
                      <Shield size={15} /> {t('navAdmin')}
                    </Link>
                  )}
                  <button type="button" className="user-menu-item danger" role="menuitem" onClick={handleLogout}>
                    <LogOut size={15} /> {t('signOut')}
                  </button>
                </div>
              )}
            </div>
          ) : (
            <>
              <Link to="/login" className="btn btn-header-signin">
                <User size={15} />
                <span>{t('signIn')}</span>
              </Link>
              <Link to="/register" className="btn btn-header-register">
                {t('register')}
              </Link>
            </>
          )}
          <button
            type="button"
            className="mobile-menu-btn"
            aria-label="Toggle navigation"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen((o) => !o)}
          >
            {menuOpen ? <X size={18} /> : <Menu size={18} />}
          </button>
        </div>
      </div>
    </header>
  );
}

export function Footer() {
  const { t } = useLanguage();
  return (
    <footer className="site-footer">
      <div className="container">
        <div className="footer-grid">
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '12px' }}>
              <img src="/images/bet-net-logo.jpg" alt="Bet Net" className="brand-logo" />
              <strong style={{ color: '#fff', fontSize: '1.1rem' }}>Bet Net</strong>
            </div>
            <p style={{ fontSize: '0.9rem', maxWidth: '280px', margin: '0 0 12px' }}>
              Verified Ethiopian real estate marketplace connecting buyers, verified property owners, licensed brokers, and inspectors.
            </p>
            <Link to="/contact" className="btn btn-gold btn-sm" style={{ display: 'inline-flex', width: 'fit-content' }}>
              {t('footerContact')}
            </Link>
          </div>
          <div>
            <h4>{t('footerCompany')}</h4>
            <Link to="/about">{t('footerAbout')}</Link>
            <Link to="/how-it-works">{t('footerHowItWorks')}</Link>
            <Link to="/contact">{t('footerContact')}</Link>
          </div>
          <div>
            <h4>For Buyers</h4>
            <Link to="/properties">{t('footerBrowse')}</Link>
            <Link to="/for-buyers">Buyer Guide</Link>
            <Link to="/faq">{t('footerFaq')}</Link>
          </div>
          <div>
            <h4>For Sellers</h4>
            <Link to="/seller/properties/new">List a Property</Link>
            <Link to="/for-sellers">Seller Guide</Link>
            <Link to="/subscriptions/plans">{t('footerPlans')}</Link>
          </div>
          <div>
            <h4>{t('footerLegal')}</h4>
            <Link to="/terms">{t('footerTerms')}</Link>
            <Link to="/privacy">{t('footerPrivacy')}</Link>
            <Link to="/agreements/BUYER">Buyer Commission Agreement</Link>
            <Link to="/agreements/SELLER">Seller Commission Agreement</Link>
            <div style={{ marginTop: '14px' }}>
              <h4>Contact</h4>
              <div className="footer-contact-item">
                <Phone size={14} style={{ flexShrink: 0, marginTop: '3px' }} />
                <a href="tel:0979574804" style={{ display: 'inline', marginBottom: 0 }}>0979574804</a>
              </div>
              <div className="footer-contact-item">
                <Mail size={14} style={{ flexShrink: 0, marginTop: '3px' }} />
                <span>support@betnet.et (config placeholder)</span>
              </div>
              <div className="footer-contact-item">
                <MapPin size={14} style={{ flexShrink: 0, marginTop: '3px' }} />
                <span>Addis Ababa, Ethiopia (office placeholder)</span>
              </div>
            </div>
          </div>
        </div>
        <div style={{ borderTop: '1px solid var(--color-header-border)', marginTop: '32px', paddingTop: '16px', fontSize: '0.84rem', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '12px' }}>
          <span>© {new Date().getFullYear()} Bet Net Real Estate Marketplace. All rights reserved.</span>
          <span>2% Buyer &amp; 2% Seller Commission applies upon completed sale under applicable agreement.</span>
        </div>
      </div>
    </footer>
  );
}

export function PortalLayout({ children }) {
  const { user, isSeller, isInspector, isAdmin } = useAuth();

  return (
    <div className="container portal-layout">
      <aside className="portal-sidebar">
        <div style={{ fontWeight: 700, fontSize: '0.95rem', marginBottom: '4px' }}>{user?.fullName}</div>
        <div style={{ fontSize: '0.8rem', color: 'var(--color-gold-light)', marginBottom: '12px' }}>
          {user?.roles?.join(' · ')}
        </div>

        <div className="sidebar-section-title">Account</div>
        <NavLink to="/dashboard" end className="sidebar-link">Overview</NavLink>
        <NavLink to="/profile" className="sidebar-link">Profile & Security</NavLink>
        <NavLink to="/favorites" className="sidebar-link">Saved Favorites</NavLink>
        <NavLink to="/inquiries" className="sidebar-link">Inquiries</NavLink>
        <NavLink to="/messages" className="sidebar-link">Messages</NavLink>
        <NavLink to="/appointments" className="sidebar-link">Appointments</NavLink>
        <NavLink to="/notifications" className="sidebar-link">Notifications</NavLink>
        <NavLink to="/reports/new" className="sidebar-link">Submit Report</NavLink>

        {isSeller && (
          <>
            <div className="sidebar-section-title">Seller Studio</div>
            <NavLink to="/seller/onboarding" className="sidebar-link">Seller Profile</NavLink>
            <NavLink to="/seller/verification" className="sidebar-link">Seller Verification</NavLink>
            <NavLink to="/seller/properties" className="sidebar-link">My Properties</NavLink>
            <NavLink to="/seller/sales" className="sidebar-link">Sales & Commissions</NavLink>
            <NavLink to="/subscriptions/my" className="sidebar-link">My Subscription</NavLink>
            <NavLink to="/payments/history" className="sidebar-link">Payment History</NavLink>
          </>
        )}

        {isInspector && (
          <>
            <div className="sidebar-section-title">Inspector</div>
            <NavLink to="/inspector/inspections" className="sidebar-link">My Assignments</NavLink>
          </>
        )}

        {isAdmin && (
          <>
            <div className="sidebar-section-title">Administration</div>
            <NavLink to="/admin" end className="sidebar-link">Admin Dashboard</NavLink>
            <NavLink to="/admin/users" className="sidebar-link">Users & Roles</NavLink>
            <NavLink to="/admin/sellers" className="sidebar-link">Seller Verifications</NavLink>
            <NavLink to="/admin/properties" className="sidebar-link">All Properties</NavLink>
            <NavLink to="/admin/verifications" className="sidebar-link">Property Verifications</NavLink>
            <NavLink to="/admin/inspections" className="sidebar-link">Inspections</NavLink>
            <NavLink to="/admin/subscriptions" className="sidebar-link">Plans & Subscriptions</NavLink>
            <NavLink to="/admin/payments" className="sidebar-link">Payments & Bank</NavLink>
            <NavLink to="/admin/transactions" className="sidebar-link">Sale Transactions</NavLink>
            <NavLink to="/admin/reports" className="sidebar-link">Moderation Reports</NavLink>
            <NavLink to="/admin/engagement" className="sidebar-link">Engagement</NavLink>
            <NavLink to="/admin/audit-logs" className="sidebar-link">Audit Logs</NavLink>
          </>
        )}
      </aside>
      <main>{children}</main>
    </div>
  );
}
