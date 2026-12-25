const EMAIL_RE = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const ETHIOPIAN_PHONE_RE = /^(0[79]\d{8}|\+251[79]\d{8})$/;
const FULL_NAME_RE = /^[A-Za-z\u1200-\u137F\u1380-\u139F\u2D80-\u2DDF\uAB00-\uAB2F\s'-]{2,100}$/;
const LOCATION_RE = /^[A-Za-z\u1200-\u137F\u1380-\u139F\u2D80-\u2DDF\uAB00-\uAB2F\s'./-]{2,100}$/;
const HAS_LETTER_RE = /[A-Za-z\u1200-\u137F\u1380-\u139F\u2D80-\u2DDF\uAB00-\uAB2F]/;
const HAS_UPPER_RE = /[A-Z]/;
const HAS_LOWER_RE = /[a-z]/;
const HAS_SPECIAL_RE = /[^A-Za-z0-9\s]/;

export const MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
export const MAX_PROPERTY_IMAGES = 12;
export const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
export const ALLOWED_DOCUMENT_TYPES = ['application/pdf', 'image/png', 'image/jpeg'];

export function sanitizeNameInput(value = '') {
  return String(value).replace(/[^A-Za-z\u1200-\u137F\u1380-\u139F\u2D80-\u2DDF\uAB00-\uAB2F\s'-]/g, '');
}

export function sanitizePhoneInput(value = '') {
  const str = String(value);
  const hasLeadingPlus = str.startsWith('+');
  const digits = str.replace(/\D/g, '');
  const maxDigits = hasLeadingPlus ? 12 : 10;
  return (hasLeadingPlus ? '+' : '') + digits.slice(0, maxDigits);
}

export function validateFullName(value) {
  const trimmed = (value || '').trim().replace(/\s+/g, ' ');
  if (!trimmed || !FULL_NAME_RE.test(trimmed) || !HAS_LETTER_RE.test(trimmed)) {
    return 'Full name must contain letters and valid name separators only.';
  }
  return '';
}

export function validateEmail(value, required = true) {
  const trimmed = (value || '').trim();
  if (!trimmed) {
    return required ? 'Please enter a valid email address.' : '';
  }
  if (!EMAIL_RE.test(trimmed)) {
    return 'Please enter a valid email address.';
  }
  return '';
}

export function validateEthiopianPhone(value, required = false) {
  const trimmed = (value || '').trim();
  if (!trimmed) {
    return required ? 'Enter a valid Ethiopian mobile number: 09XXXXXXXX, 07XXXXXXXX, +2519XXXXXXXX, or +2517XXXXXXXX.' : '';
  }
  if (!ETHIOPIAN_PHONE_RE.test(trimmed)) {
    return 'Enter a valid Ethiopian mobile number: 09XXXXXXXX, 07XXXXXXXX, +2519XXXXXXXX, or +2517XXXXXXXX.';
  }
  return '';
}

export function validateLoginIdentifier(value) {
  const trimmed = (value || '').trim();
  if (!trimmed) return 'Please enter your email address or Ethiopian mobile number.';
  if (EMAIL_RE.test(trimmed) || ETHIOPIAN_PHONE_RE.test(trimmed)) return '';
  return 'Enter a valid email address or Ethiopian mobile number (09/07/+251).';
}

export function validateFutureDateTime(value, label = 'Date & time', required = false) {
  const trimmed = (value || '').trim();
  if (!trimmed) {
    return required ? `${label} is required.` : '';
  }
  const parsed = new Date(trimmed);
  if (Number.isNaN(parsed.getTime())) {
    return `Please enter a valid ${label.toLowerCase()}.`;
  }
  if (parsed.getTime() <= Date.now()) {
    return `${label} must be in the future.`;
  }
  return '';
}

export function validateRequiredText(value, label, { min = 2, max = 2000 } = {}) {
  const trimmed = (value || '').trim();
  if (!trimmed) return `${label} is required.`;
  if (trimmed.length < min || trimmed.length > max) {
    return `${label} must be between ${min} and ${max} characters.`;
  }
  return '';
}

export function validateTransactionRef(value) {
  const trimmed = (value || '').trim();
  if (!trimmed) return 'Transaction reference ID is required.';
  if (!/^[A-Za-z0-9._/-]{4,80}$/.test(trimmed)) {
    return 'Transaction ID must be 4–80 characters using letters, numbers, -, _, ., or /.';
  }
  return '';
}

export function getPasswordChecklist(password = '') {
  return [
    { key: 'length', label: 'At least 8 characters', met: password.length >= 8 && password.length <= 128 },
    { key: 'upper', label: 'At least one uppercase letter (A-Z)', met: HAS_UPPER_RE.test(password) },
    { key: 'lower', label: 'At least one lowercase letter (a-z)', met: HAS_LOWER_RE.test(password) },
    { key: 'special', label: 'At least one special character (!, @, #, $, %, &)', met: HAS_SPECIAL_RE.test(password) },
    { key: 'notBlank', label: 'Not spaces only', met: password.trim().length > 0 },
  ];
}

export function validatePassword(password) {
  if (!password || !password.trim() || password.length < 8 || password.length > 128) {
    return 'Password must contain at least 8 characters, one uppercase letter, one lowercase letter, and one special character.';
  }
  if (!HAS_UPPER_RE.test(password) || !HAS_LOWER_RE.test(password) || !HAS_SPECIAL_RE.test(password)) {
    return 'Password must contain at least 8 characters, one uppercase letter, one lowercase letter, and one special character.';
  }
  return '';
}

export function validateConfirmPassword(password, confirmPassword) {
  if (!confirmPassword || password !== confirmPassword) {
    return 'Passwords do not match.';
  }
  return '';
}

export function validateLocation(value, required = true) {
  const trimmed = (value || '').trim().replace(/\s+/g, ' ');
  if (!trimmed) {
    return required ? 'Enter a valid location using letters and spaces.' : '';
  }
  if (!LOCATION_RE.test(trimmed) || !HAS_LETTER_RE.test(trimmed)) {
    return 'Enter a valid location using letters and spaces.';
  }
  return '';
}

export function validateSearchKeyword(value) {
  const trimmed = (value || '').trim().replace(/\s+/g, ' ');
  if (!trimmed) return '';
  if (!LOCATION_RE.test(trimmed) || !HAS_LETTER_RE.test(trimmed)) {
    return 'Enter a valid property name or keyword using letters and spaces.';
  }
  return '';
}

export function validatePropertyTitle(value) {
  const trimmed = (value || '').trim().replace(/\s+/g, ' ');
  if (!trimmed || trimmed.length < 3 || trimmed.length > 140) {
    return 'Property title must be between 3 and 140 characters.';
  }
  if (!HAS_LETTER_RE.test(trimmed) || /\d/.test(trimmed)) {
    return 'Property title must contain descriptive letters and cannot contain digits.';
  }
  return '';
}

export function validatePropertyDescription(value) {
  const trimmed = (value || '').trim();
  if (!trimmed || trimmed.length < 10 || trimmed.length > 4000) {
    return 'Property description must be between 10 and 4000 characters.';
  }
  return '';
}

export function validatePositivePrice(value, label = 'Sale price') {
  const raw = String(value ?? '').trim();
  if (!raw) return `${label} is required.`;
  if (!/^\d+(\.\d{1,2})?$/.test(raw)) {
    return `${label} must be a valid positive number (up to 2 decimal places).`;
  }
  const num = Number(raw);
  if (!Number.isFinite(num) || num <= 0 || num > 10000000000) {
    return `${label} must be greater than 0.`;
  }
  return '';
}

export function validatePriceRange(minPrice, maxPrice) {
  const minRaw = String(minPrice ?? '').trim();
  const maxRaw = String(maxPrice ?? '').trim();
  if (minRaw && (!/^\d+(\.\d{1,2})?$/.test(minRaw) || Number(minRaw) < 0)) {
    return 'Minimum price must be a valid non-negative number.';
  }
  if (maxRaw && (!/^\d+(\.\d{1,2})?$/.test(maxRaw) || Number(maxRaw) < 0)) {
    return 'Maximum price must be a valid non-negative number.';
  }
  if (minRaw && maxRaw && Number(maxRaw) < Number(minRaw)) {
    return 'Maximum price must be greater than or equal to minimum price.';
  }
  return '';
}

export function validateNonNegativeInt(value, label, { required = false, max = 50 } = {}) {
  const raw = String(value ?? '').trim();
  if (!raw) return required ? `${label} is required.` : '';
  if (!/^\d+$/.test(raw)) return `${label} must be a whole non-negative number.`;
  const num = Number(raw);
  if (num < 0 || num > max) return `${label} must be between 0 and ${max}.`;
  return '';
}

export function validateAreaSize(value) {
  const raw = String(value ?? '').trim();
  if (!raw) return 'Property area is required.';
  if (!/^\d+(\.\d{1,2})?$/.test(raw)) return 'Property area must be a valid positive number.';
  const num = Number(raw);
  if (!Number.isFinite(num) || num <= 0 || num > 1000000) {
    return 'Property area must be greater than 0 and up to 1,000,000 sqm.';
  }
  return '';
}

export function validateImageFile(file, currentCount = 0) {
  if (!file) return 'Please choose an image file.';
  if (currentCount >= MAX_PROPERTY_IMAGES) {
    return `Maximum of ${MAX_PROPERTY_IMAGES} property images allowed.`;
  }
  if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
    return 'Only JPEG, PNG, and WebP images are supported.';
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    return 'Image file size must be 10 MB or smaller.';
  }
  return '';
}

export function validateDocumentFile(file) {
  if (!file) return 'Please choose a document file.';
  if (!ALLOWED_DOCUMENT_TYPES.includes(file.type)) {
    return 'Only PDF, PNG, and JPEG documents are supported.';
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    return 'Document file size must be 10 MB or smaller.';
  }
  return '';
}
