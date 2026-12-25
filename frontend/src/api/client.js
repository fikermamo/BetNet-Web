const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '');

function readCookie(name) {
  const match = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
  return match ? decodeURIComponent(match[1]) : null;
}

export function apiUrl(path) {
  return `${API_BASE}${path}`;
}

export async function ensureCsrfToken() {
  let token = readCookie('XSRF-TOKEN');
  if (token) return token;
  const res = await fetch(apiUrl('/api/v1/auth/csrf'), {
    method: 'GET',
    credentials: 'include',
  });
  if (res.ok) {
    const body = await res.json().catch(() => null);
    token = readCookie('XSRF-TOKEN') || body?.data?.token || null;
  }
  return token;
}

export class ApiError extends Error {
  constructor(message, status, fieldErrors = []) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export async function apiRequest(path, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = new Headers(options.headers || {});
  const isFormData = options.body instanceof FormData;

  if (!isFormData && options.body !== undefined && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
    const csrf = await ensureCsrfToken();
    if (csrf) {
      headers.set('X-XSRF-TOKEN', csrf);
    }
  }

  const res = await fetch(apiUrl(path), {
    ...options,
    method,
    headers,
    credentials: 'include',
  });

  if (options.rawResponse) {
    if (!res.ok) {
      throw new ApiError(`Request failed (${res.status})`, res.status);
    }
    return res;
  }

  const text = await res.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = null;
  }

  if (!res.ok) {
    const msg = json?.message || `Request failed with status ${res.status}`;
    throw new ApiError(msg, res.status, json?.errors || []);
  }

  return json;
}
