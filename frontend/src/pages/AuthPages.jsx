import { useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { authApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { ErrorBanner, FieldError, PasswordChecklist, PasswordInput, SuccessBanner } from '../components/UI';
import {
  sanitizeNameInput,
  sanitizePhoneInput,
  validateConfirmPassword,
  validateEmail,
  validateEthiopianPhone,
  validateFullName,
  validateLoginIdentifier,
  validatePassword,
} from '../utils/validation';

export function LoginPage() {
  const { login } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const location = useLocation();
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (loading) return;
    const idErr = validateLoginIdentifier(identifier);
    const pwdErr = password ? '' : 'Password is required.';
    setFieldErrors({ identifier: idErr, password: pwdErr });
    if (idErr || pwdErr) return;

    setLoading(true);
    setError(null);
    try {
      const user = await login(identifier.trim(), password);
      const from = location.state?.from?.pathname;
      if (from) return navigate(from, { replace: true });
      if (user?.roles?.includes('ADMIN')) return navigate('/admin', { replace: true });
      if (user?.roles?.includes('INSPECTOR')) return navigate('/inspector/inspections', { replace: true });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container page-section" style={{ maxWidth: '460px' }}>
      <form className="card" onSubmit={handleSubmit} noValidate>
        <h1>{t('signInTitle')}</h1>
        <p style={{ color: 'var(--color-text-muted)' }}>{t('signInSub')}</p>
        <ErrorBanner error={error} />
        <div className="form-group">
          <label className="form-label">Email or Phone</label>
          <input
            className={`form-control ${fieldErrors.identifier ? 'is-invalid' : ''}`}
            aria-invalid={Boolean(fieldErrors.identifier)}
            required
            value={identifier}
            onChange={(e) => {
              const val = e.target.value;
              setIdentifier(val);
              setFieldErrors((p) => ({ ...p, identifier: validateLoginIdentifier(val) }));
            }}
          />
          <FieldError error={fieldErrors.identifier} />
        </div>
        <div className="form-group">
          <label className="form-label">Password</label>
          <PasswordInput
            required
            autoComplete="current-password"
            value={password}
            onChange={(e) => {
              const val = e.target.value;
              setPassword(val);
              setFieldErrors((p) => ({ ...p, password: val ? '' : 'Password is required.' }));
            }}
          />
          <FieldError error={fieldErrors.password} />
        </div>
        <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
          {loading ? 'Signing in...' : 'Sign In'}
        </button>
        <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: '14px', fontSize: '0.88rem' }}>
          <Link to="/forgot-password">Forgot password?</Link>
          <Link to="/register">Create account</Link>
        </div>
      </form>
    </div>
  );
}

export function RegisterPage() {
  const navigate = useNavigate();
  const { t } = useLanguage();
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    password: '',
    confirmPassword: '',
    roleSelection: 'BUYER',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const validateField = (name, nextForm = form) => {
    switch (name) {
      case 'fullName': return validateFullName(nextForm.fullName);
      case 'email': return validateEmail(nextForm.email, true);
      case 'phone': return validateEthiopianPhone(nextForm.phone, false);
      case 'password': return validatePassword(nextForm.password);
      case 'confirmPassword': return validateConfirmPassword(nextForm.password, nextForm.confirmPassword);
      default: return '';
    }
  };

  const handleChange = (name, value) => {
    let cleanValue = value;
    if (name === 'fullName') cleanValue = sanitizeNameInput(value);
    else if (name === 'phone') cleanValue = sanitizePhoneInput(value);
    const next = { ...form, [name]: cleanValue };
    setForm(next);
    setFieldErrors((prev) => ({ ...prev, [name]: validateField(name, next) }));
    if (name === 'password' && fieldErrors.confirmPassword) {
      setFieldErrors((prev) => ({ ...prev, confirmPassword: validateConfirmPassword(next.password, next.confirmPassword) }));
    }
  };

  const handleBlur = (name) => {
    setFieldErrors((prev) => ({ ...prev, [name]: validateField(name) }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (loading) return;
    const errors = {
      fullName: validateField('fullName'),
      email: validateField('email'),
      phone: validateField('phone'),
      password: validateField('password'),
      confirmPassword: validateField('confirmPassword'),
    };
    setFieldErrors(errors);
    if (Object.values(errors).some(Boolean)) return;

    setLoading(true);
    setError(null);
    try {
      const payload = {
        ...form,
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim() || null,
      };
      const res = await authApi.register(payload);
      const token = res?.data?.devVerificationToken || '';
      navigate(`/verify-email?email=${encodeURIComponent(payload.email)}${token ? `&token=${encodeURIComponent(token)}` : ''}`);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container page-section" style={{ maxWidth: '540px' }}>
      <form className="card" onSubmit={handleSubmit} noValidate>
        <h1>{t('createAccountTitle')}</h1>
        <p style={{ color: 'var(--color-text-muted)' }}>{t('createAccountSub')}</p>
        <ErrorBanner error={error} />
        <div className="form-group">
          <label className="form-label">{t('fullNameLabel')}</label>
          <input
            className={`form-control ${fieldErrors.fullName ? 'is-invalid' : ''}`}
            aria-invalid={Boolean(fieldErrors.fullName)}
            placeholder="e.g. Abebe Tesfaye or ደረጀ ተስፋዬ"
            required
            value={form.fullName}
            onChange={(e) => handleChange('fullName', e.target.value)}
            onBlur={() => handleBlur('fullName')}
          />
          <FieldError error={fieldErrors.fullName} />
        </div>
        <div className="form-group">
          <label className="form-label">Email Address</label>
          <input
            type="email"
            className={`form-control ${fieldErrors.email ? 'is-invalid' : ''}`}
            aria-invalid={Boolean(fieldErrors.email)}
            placeholder="name@example.com"
            required
            value={form.email}
            onChange={(e) => handleChange('email', e.target.value)}
            onBlur={() => handleBlur('email')}
          />
          <FieldError error={fieldErrors.email} />
        </div>
        <div className="form-group">
          <label className="form-label">Ethiopian Mobile Number (optional)</label>
          <input
            className={`form-control ${fieldErrors.phone ? 'is-invalid' : ''}`}
            aria-invalid={Boolean(fieldErrors.phone)}
            placeholder="09XXXXXXXX, 07XXXXXXXX, or +251..."
            value={form.phone}
            onChange={(e) => handleChange('phone', e.target.value)}
            onBlur={() => handleBlur('phone')}
          />
          <FieldError error={fieldErrors.phone} />
        </div>
        <div className="form-group">
          <label className="form-label">Account Type</label>
          <select className="form-control" value={form.roleSelection} onChange={(e) => handleChange('roleSelection', e.target.value)}>
            <option value="BUYER">Buyer</option>
            <option value="SELLER">Seller</option>
          </select>
        </div>
        <div className="form-group">
          <label className="form-label">Password</label>
          <PasswordInput
            required
            autoComplete="new-password"
            value={form.password}
            onChange={(e) => handleChange('password', e.target.value)}
            onBlur={() => handleBlur('password')}
          />
          <PasswordChecklist password={form.password} />
          <FieldError error={fieldErrors.password} />
        </div>
        <div className="form-group">
          <label className="form-label">Confirm Password</label>
          <PasswordInput
            required
            autoComplete="new-password"
            value={form.confirmPassword}
            onChange={(e) => handleChange('confirmPassword', e.target.value)}
            onBlur={() => handleBlur('confirmPassword')}
          />
          <FieldError error={fieldErrors.confirmPassword} />
        </div>
        <button type="submit" className="btn btn-gold" style={{ width: '100%' }} disabled={loading}>
          {loading ? 'Creating account...' : 'Create Account'}
        </button>
        <div style={{ marginTop: '14px', fontSize: '0.88rem', textAlign: 'center' }}>
          Already have an account? <Link to="/login">Sign In</Link>
        </div>
      </form>
    </div>
  );
}

export function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const [token, setToken] = useState(searchParams.get('token') || '');
  const [identifier, setIdentifier] = useState(searchParams.get('email') || '');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const handleVerify = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    setSuccess('');
    try {
      await authApi.verifyEmail(token.trim());
      setSuccess('Email verified! You may now sign in.');
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    if (!identifier) return;
    setError(null);
    setSuccess('');
    try {
      const res = await authApi.resendVerification(identifier);
      const devTok = res?.data?.devVerificationToken;
      if (devTok) setToken(devTok);
      setSuccess('If that account awaits verification, a fresh code has been sent.');
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="container page-section" style={{ maxWidth: '480px' }}>
      <form className="card" onSubmit={handleVerify}>
        <h1>Verify Your Email</h1>
        <p style={{ color: 'var(--color-text-muted)' }}>Enter the 6-digit verification code or token sent to your email.</p>
        <ErrorBanner error={error} />
        <SuccessBanner message={success} />
        <div className="form-group">
          <label className="form-label">Verification Code / Token</label>
          <input className="form-control" required value={token} onChange={(e) => setToken(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={loading}>
          {loading ? 'Verifying...' : 'Verify Email'}
        </button>
        <div style={{ marginTop: '16px', borderTop: '1px solid var(--color-border)', paddingTop: '14px' }}>
          <div className="form-group" style={{ marginBottom: '8px' }}>
            <input className="form-control" placeholder="Email or phone to resend" value={identifier} onChange={(e) => setIdentifier(e.target.value)} />
          </div>
          <button type="button" className="btn btn-outline btn-sm" onClick={handleResend}>
            Resend Verification Code
          </button>
          {success && (
            <div style={{ marginTop: '12px' }}>
              <Link to="/login" className="btn btn-gold btn-sm">Proceed to Sign In</Link>
            </div>
          )}
        </div>
      </form>
    </div>
  );
}

export function ForgotPasswordPage() {
  const [identifier, setIdentifier] = useState('');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    try {
      await authApi.forgotPassword(identifier);
      setSuccess('If an account matches that identifier, password reset instructions have been issued.');
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="container page-section" style={{ maxWidth: '460px' }}>
      <form className="card" onSubmit={handleSubmit}>
        <h1>Forgot Password</h1>
        <ErrorBanner error={error} />
        <SuccessBanner message={success} />
        <div className="form-group">
          <label className="form-label">Email or Phone</label>
          <input className="form-control" required value={identifier} onChange={(e) => setIdentifier(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary" style={{ width: '100%' }}>Send Reset Link</button>
        <div style={{ marginTop: '12px', fontSize: '0.88rem' }}>
          <Link to="/reset-password">Already have a reset token?</Link>
        </div>
      </form>
    </div>
  );
}

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams();
  const [token, setToken] = useState(searchParams.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [passwordError, setPasswordError] = useState('');
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    const pwdErr = validatePassword(newPassword);
    setPasswordError(pwdErr);
    if (pwdErr) return;
    setError(null);
    try {
      await authApi.resetPassword(token.trim(), newPassword);
      setSuccess('Password updated successfully. You may now sign in.');
    } catch (err) {
      setError(err);
    }
  };

  return (
    <div className="container page-section" style={{ maxWidth: '460px' }}>
      <form className="card" onSubmit={handleSubmit} noValidate>
        <h1>Reset Password</h1>
        <ErrorBanner error={error} />
        <SuccessBanner message={success} />
        <div className="form-group">
          <label className="form-label">Reset Token</label>
          <input className="form-control" required value={token} onChange={(e) => setToken(e.target.value)} />
        </div>
        <div className="form-group">
          <label className="form-label">New Password</label>
          <PasswordInput
            required
            autoComplete="new-password"
            value={newPassword}
            onChange={(e) => {
              setNewPassword(e.target.value);
              if (passwordError) setPasswordError(validatePassword(e.target.value));
            }}
            onBlur={() => setPasswordError(validatePassword(newPassword))}
          />
          <PasswordChecklist password={newPassword} />
          <FieldError error={passwordError} />
        </div>
        <button type="submit" className="btn btn-primary" style={{ width: '100%' }}>Update Password</button>
      </form>
    </div>
  );
}

export function AccessDeniedPage() {
  return (
    <div className="container page-section" style={{ maxWidth: '520px' }}>
      <div className="card" style={{ textAlign: 'center' }}>
        <h1>Access Denied</h1>
        <p style={{ color: 'var(--color-text-muted)' }}>You do not have permission to access this workspace.</p>
        <Link to="/dashboard" className="btn btn-primary">Return to Dashboard</Link>
      </div>
    </div>
  );
}
