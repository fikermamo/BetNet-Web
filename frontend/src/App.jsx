import { Suspense, lazy, useEffect } from 'react';
import { BrowserRouter, Route, Routes, useLocation } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { LanguageProvider } from './context/LanguageContext';
import { Footer, Header } from './components/Layout';
import ProtectedRoute from './components/ProtectedRoute';
import { LoadingState } from './components/UI';
import { HomePage, PlansPage, PropertyListPage, PublicSellerPage } from './pages/PublicPages';
import {
  AboutPage,
  ContactPage,
  FaqPage,
  ForBuyersPage,
  ForSellersPage,
  PrivacyPage,
  TermsPage,
} from './pages/GuidePages';
import {
  AccessDeniedPage,
  ForgotPasswordPage,
  LoginPage,
  RegisterPage,
  ResetPasswordPage,
  VerifyEmailPage,
} from './pages/AuthPages';

const PropertyDetailPage = lazy(() => import('./pages/PropertyDetailPage'));
const AgreementViewerPage = lazy(() => import('./pages/AgreementViewerPage'));
const TransactionDetailPage = lazy(() => import('./pages/TransactionDetailPage'));
const LandAdminCommunicationPage = lazy(() => import('./pages/LandAdminCommunicationPage'));

const AppointmentsPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.AppointmentsPage })));
const DashboardPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.DashboardPage })));
const FavoritesPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.FavoritesPage })));
const InquiriesPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.InquiriesPage })));
const MessagesPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.MessagesPage })));
const NotificationsPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.NotificationsPage })));
const ProfilePage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.ProfilePage })));
const ReportSubmitPage = lazy(() => import('./pages/AccountPages').then((m) => ({ default: m.ReportSubmitPage })));

const MySubscriptionPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.MySubscriptionPage })));
const PaymentCheckoutPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.PaymentCheckoutPage })));
const PaymentHistoryPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.PaymentHistoryPage })));
const SellerOnboardingPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.SellerOnboardingPage })));
const SellerPropertiesPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.SellerPropertiesPage })));
const SellerPropertyFormPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.SellerPropertyFormPage })));
const SellerSalesPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.SellerSalesPage })));
const SellerVerificationPage = lazy(() => import('./pages/SellerPages').then((m) => ({ default: m.SellerVerificationPage })));

const InspectorAssignmentsPage = lazy(() => import('./pages/InspectorPages').then((m) => ({ default: m.InspectorAssignmentsPage })));

const AdminAuditLogsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminAuditLogsPage })));
const AdminDashboardPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminDashboardPage })));
const AdminEngagementPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminEngagementPage })));
const AdminInspectionsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminInspectionsPage })));
const AdminPaymentsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminPaymentsPage })));
const AdminPropertiesPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminPropertiesPage })));
const AdminReportsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminReportsPage })));
const AdminSellersPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminSellersPage })));
const AdminSubscriptionsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminSubscriptionsPage })));
const AdminTransactionsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminTransactionsPage })));
const AdminUsersPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminUsersPage })));
const AdminVerificationsPage = lazy(() => import('./pages/AdminPages').then((m) => ({ default: m.AdminVerificationsPage })));

const ROUTE_TITLES = [
  ['/', 'Bet Net — Verified Ethiopian Real Estate Marketplace'],
  ['/properties', 'Properties — Bet Net'],
  ['/for-sellers', 'For Sellers — Bet Net'],
  ['/for-buyers', 'For Buyers — Bet Net'],
  ['/about', 'About Bet Net — Ethiopian Real Estate Marketplace'],
  ['/contact', 'Contact Us — Bet Net'],
  ['/faq', 'Frequently Asked Questions — Bet Net'],
  ['/subscriptions/plans', 'Subscription Plans — Bet Net'],
  ['/terms', 'Terms and Conditions — Bet Net'],
  ['/privacy', 'Privacy Policy — Bet Net'],
  ['/login', 'Sign In — Bet Net'],
  ['/register', 'Create Account — Bet Net'],
  ['/dashboard', 'Dashboard — Bet Net'],
  ['/admin', 'Admin Dashboard — Bet Net'],
];

function DocumentTitleSync() {
  const { pathname } = useLocation();
  useEffect(() => {
    const exact = ROUTE_TITLES.find(([p]) => p === pathname);
    if (exact) {
      document.title = exact[1];
    } else if (pathname.startsWith('/properties/')) {
      document.title = 'Property Details — Bet Net';
    } else if (pathname.startsWith('/agreements/')) {
      document.title = 'Commission Agreement — Bet Net';
    } else if (pathname.startsWith('/admin')) {
      document.title = 'Administration — Bet Net';
    } else if (pathname.startsWith('/seller')) {
      document.title = 'Seller Studio — Bet Net';
    } else {
      document.title = 'Bet Net — Verified Ethiopian Real Estate Marketplace';
    }
  }, [pathname]);
  return null;
}

export default function App() {
  return (
    <LanguageProvider>
      <AuthProvider>
        <BrowserRouter>
        <DocumentTitleSync />
        <div className="app-shell">
          <Header />
          <main className="app-main">
            <Suspense fallback={<div className="container page-section"><LoadingState message="Loading page..." /></div>}>
            <Routes>
              {/* Public Marketplace */}
              <Route path="/" element={<HomePage />} />
              <Route path="/properties" element={<PropertyListPage />} />
              <Route path="/properties/:id" element={<PropertyDetailPage />} />
              <Route path="/sellers/:userId" element={<PublicSellerPage />} />
              <Route path="/subscriptions/plans" element={<PlansPage />} />
              <Route path="/for-sellers" element={<ForSellersPage />} />
              <Route path="/for-buyers" element={<ForBuyersPage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/how-it-works" element={<ForBuyersPage />} />
              <Route path="/contact" element={<ContactPage />} />
              <Route path="/faq" element={<FaqPage />} />
              <Route path="/terms" element={<TermsPage />} />
              <Route path="/privacy" element={<PrivacyPage />} />
              <Route path="/agreements/:type" element={<AgreementViewerPage />} />

              {/* Auth */}
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/verify-email" element={<VerifyEmailPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/reset-password" element={<ResetPasswordPage />} />
              <Route path="/access-denied" element={<AccessDeniedPage />} />

              {/* Authenticated Buyer & Shared Account */}
              <Route path="/dashboard" element={<ProtectedRoute><DashboardPage /></ProtectedRoute>} />
              <Route path="/profile" element={<ProtectedRoute><ProfilePage /></ProtectedRoute>} />
              <Route path="/favorites" element={<ProtectedRoute><FavoritesPage /></ProtectedRoute>} />
              <Route path="/inquiries" element={<ProtectedRoute><InquiriesPage /></ProtectedRoute>} />
              <Route path="/messages" element={<ProtectedRoute><MessagesPage /></ProtectedRoute>} />
              <Route path="/appointments" element={<ProtectedRoute><AppointmentsPage /></ProtectedRoute>} />
              <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
              <Route path="/reports/new" element={<ProtectedRoute><ReportSubmitPage /></ProtectedRoute>} />
              <Route path="/transactions/:id" element={<ProtectedRoute><TransactionDetailPage /></ProtectedRoute>} />

              {/* Seller Studio */}
              <Route path="/seller/onboarding" element={<ProtectedRoute><SellerOnboardingPage /></ProtectedRoute>} />
              <Route path="/seller/verification" element={<ProtectedRoute roles={['SELLER']}><SellerVerificationPage /></ProtectedRoute>} />
              <Route path="/seller/properties" element={<ProtectedRoute roles={['SELLER']}><SellerPropertiesPage /></ProtectedRoute>} />
              <Route path="/seller/properties/new" element={<ProtectedRoute roles={['SELLER']}><SellerPropertyFormPage /></ProtectedRoute>} />
              <Route path="/seller/properties/:id/edit" element={<ProtectedRoute roles={['SELLER']}><SellerPropertyFormPage /></ProtectedRoute>} />
              <Route path="/seller/sales" element={<ProtectedRoute roles={['SELLER']}><SellerSalesPage /></ProtectedRoute>} />
              <Route path="/subscriptions/my" element={<ProtectedRoute roles={['SELLER']}><MySubscriptionPage /></ProtectedRoute>} />
              <Route path="/payments/checkout" element={<ProtectedRoute roles={['SELLER']}><PaymentCheckoutPage /></ProtectedRoute>} />
              <Route path="/payments/history" element={<ProtectedRoute roles={['SELLER']}><PaymentHistoryPage /></ProtectedRoute>} />

              {/* Inspector */}
              <Route path="/inspector/inspections" element={<ProtectedRoute roles={['INSPECTOR']}><InspectorAssignmentsPage /></ProtectedRoute>} />

              {/* Admin */}
              <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><AdminDashboardPage /></ProtectedRoute>} />
              <Route path="/admin/users" element={<ProtectedRoute roles={['ADMIN']}><AdminUsersPage /></ProtectedRoute>} />
              <Route path="/admin/sellers" element={<ProtectedRoute roles={['ADMIN']}><AdminSellersPage /></ProtectedRoute>} />
              <Route path="/admin/properties" element={<ProtectedRoute roles={['ADMIN']}><AdminPropertiesPage /></ProtectedRoute>} />
              <Route path="/admin/verifications" element={<ProtectedRoute roles={['ADMIN']}><AdminVerificationsPage /></ProtectedRoute>} />
              <Route path="/admin/verifications/:verificationId/communication" element={<ProtectedRoute roles={['ADMIN']}><LandAdminCommunicationPage /></ProtectedRoute>} />
              <Route path="/admin/inspections" element={<ProtectedRoute roles={['ADMIN']}><AdminInspectionsPage /></ProtectedRoute>} />
              <Route path="/admin/subscriptions" element={<ProtectedRoute roles={['ADMIN']}><AdminSubscriptionsPage /></ProtectedRoute>} />
              <Route path="/admin/payments" element={<ProtectedRoute roles={['ADMIN']}><AdminPaymentsPage /></ProtectedRoute>} />
              <Route path="/admin/transactions" element={<ProtectedRoute roles={['ADMIN']}><AdminTransactionsPage /></ProtectedRoute>} />
              <Route path="/admin/reports" element={<ProtectedRoute roles={['ADMIN']}><AdminReportsPage /></ProtectedRoute>} />
              <Route path="/admin/engagement" element={<ProtectedRoute roles={['ADMIN']}><AdminEngagementPage /></ProtectedRoute>} />
              <Route path="/admin/audit-logs" element={<ProtectedRoute roles={['ADMIN']}><AdminAuditLogsPage /></ProtectedRoute>} />
            </Routes>
            </Suspense>
          </main>
          <Footer />
        </div>
      </BrowserRouter>
    </AuthProvider>
    </LanguageProvider>
  );
}
