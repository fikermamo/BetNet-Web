import { apiRequest, apiUrl } from './client';

export const authApi = {
  me: () => apiRequest('/api/v1/auth/me'),
  login: (payload) => apiRequest('/api/v1/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  register: (payload) => apiRequest('/api/v1/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  verifyEmail: (token) => apiRequest('/api/v1/auth/verify-email', { method: 'POST', body: JSON.stringify({ token }) }),
  resendVerification: (identifier) =>
    apiRequest('/api/v1/auth/resend-verification', { method: 'POST', body: JSON.stringify({ identifier }) }),
  forgotPassword: (identifier) =>
    apiRequest('/api/v1/auth/forgot-password', { method: 'POST', body: JSON.stringify({ identifier }) }),
  resetPassword: (token, newPassword) =>
    apiRequest('/api/v1/auth/reset-password', { method: 'POST', body: JSON.stringify({ token, newPassword }) }),
  logout: () => apiRequest('/api/v1/auth/logout', { method: 'POST' }),
};

export const userApi = {
  getMe: () => apiRequest('/api/v1/users/me'),
  updateMe: (payload) => apiRequest('/api/v1/users/me', { method: 'PATCH', body: JSON.stringify(payload) }),
  changePassword: (payload) =>
    apiRequest('/api/v1/users/me/change-password', { method: 'POST', body: JSON.stringify(payload) }),
  getPublicUser: (userId) => apiRequest(`/api/v1/users/${userId}`),
  becomeSeller: () => apiRequest('/api/v1/users/me/become-seller', { method: 'POST' }),
  getSellerProfile: () => apiRequest('/api/v1/users/me/seller-profile'),
  createSellerProfile: (payload) =>
    apiRequest('/api/v1/users/me/seller-profile', { method: 'POST', body: JSON.stringify(payload) }),
  updateSellerProfile: (payload) =>
    apiRequest('/api/v1/users/me/seller-profile', { method: 'PATCH', body: JSON.stringify(payload) }),
};

export const sellerVerificationApi = {
  requirements: () => apiRequest('/api/v1/seller-verifications/requirements'),
  myRequirements: () => apiRequest('/api/v1/seller-verifications/me/requirements'),
  me: () => apiRequest('/api/v1/seller-verifications/me'),
  myDocuments: () => apiRequest('/api/v1/seller-verifications/me/documents'),
  myHistory: () => apiRequest('/api/v1/seller-verifications/me/history'),
  uploadDocument: (documentType, file) => {
    const fd = new FormData();
    fd.append('documentType', documentType);
    fd.append('file', file);
    return apiRequest('/api/v1/seller-verifications/documents', { method: 'POST', body: fd });
  },
  deleteDocument: (documentId) =>
    apiRequest(`/api/v1/seller-verifications/documents/${documentId}`, { method: 'DELETE' }),
  submit: () => apiRequest('/api/v1/seller-verifications/submit', { method: 'POST' }),
  documentDownloadUrl: (documentId) => apiUrl(`/api/v1/seller-verifications/documents/${documentId}/download`),
  adminPending: (params = {}) => {
    const q = new URLSearchParams(params).toString();
    return apiRequest(`/api/v1/seller-verifications/admin/pending${q ? `?${q}` : ''}`);
  },
  adminDetail: (sellerId) => apiRequest(`/api/v1/seller-verifications/${sellerId}`),
  adminDecision: (sellerId, payload) =>
    apiRequest(`/api/v1/seller-verifications/${sellerId}/decision`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
};

export const propertyApi = {
  listPublic: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/properties${q ? `?${q}` : ''}`);
  },
  suggestions: (q) => apiRequest(`/api/v1/properties/suggestions?q=${encodeURIComponent(q)}`),
  detail: (id) => apiRequest(`/api/v1/properties/${id}`),
  similar: (id) => apiRequest(`/api/v1/properties/${id}/similar`),
  publicSellerCatalog: (userId, page = 0, size = 12) =>
    apiRequest(`/api/v1/properties/sellers/${userId}?page=${page}&size=${size}`),
  sellerStats: () => apiRequest('/api/v1/properties/seller-stats'),
  myListings: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/properties/my-listings${q ? `?${q}` : ''}`);
  },
  myListingDetail: (id) => apiRequest(`/api/v1/properties/my-listings/${id}`),
  create: (payload) => apiRequest('/api/v1/properties', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id, payload) => apiRequest(`/api/v1/properties/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  remove: (id) => apiRequest(`/api/v1/properties/${id}`, { method: 'DELETE' }),
  submitForVerification: (id) => apiRequest(`/api/v1/properties/${id}/submit`, { method: 'POST' }),
  updateStatus: (id, listingStatus) =>
    apiRequest(`/api/v1/properties/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ listingStatus }),
    }),
  uploadImage: (propertyId, file, primary = false) => {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('primary', String(primary));
    return apiRequest(`/api/v1/properties/${propertyId}/images`, { method: 'POST', body: fd });
  },
  deleteImage: (imageId) => apiRequest(`/api/v1/properties/images/${imageId}`, { method: 'DELETE' }),
  uploadDocument: (propertyId, documentType, file) => {
    const fd = new FormData();
    fd.append('documentType', documentType);
    fd.append('file', file);
    return apiRequest(`/api/v1/properties/${propertyId}/documents`, { method: 'POST', body: fd });
  },
  imageUrl: (imageId) => apiUrl(`/api/v1/properties/images/${imageId}/file`),
  documentDownloadUrl: (docId) => apiUrl(`/api/v1/properties/documents/${docId}/download`),
};

export const favoriteApi = {
  list: (page = 0, size = 20) => apiRequest(`/api/v1/favorites?page=${page}&size=${size}`),
  add: (propertyId) => apiRequest(`/api/v1/favorites/${propertyId}`, { method: 'POST' }),
  remove: (propertyId) => apiRequest(`/api/v1/favorites/${propertyId}`, { method: 'DELETE' }),
};

export const subscriptionApi = {
  plans: () => apiRequest('/api/v1/subscriptions/plans'),
  create: (planId, autoRenew = false) =>
    apiRequest('/api/v1/subscriptions', { method: 'POST', body: JSON.stringify({ planId, autoRenew }) }),
  me: () => apiRequest('/api/v1/subscriptions/me'),
  history: (page = 0, size = 20) => apiRequest(`/api/v1/subscriptions/me/history?page=${page}&size=${size}`),
  renew: (id) => apiRequest(`/api/v1/subscriptions/${id}/renew`, { method: 'POST' }),
  cancel: (id) => apiRequest(`/api/v1/subscriptions/${id}/cancel`, { method: 'POST' }),
};

export const paymentApi = {
  bankAccount: () => apiRequest('/api/v1/payments/bank-account'),
  initiate: (payload) => apiRequest('/api/v1/payments/initiate', { method: 'POST', body: JSON.stringify(payload) }),
  submitManual: (paymentId, { payerName, submittedAmount, paymentDate, bankTransactionId, receiptFile }) => {
    const fd = new FormData();
    fd.append('payerName', payerName);
    fd.append('submittedAmount', String(submittedAmount));
    if (paymentDate) fd.append('paymentDate', paymentDate);
    fd.append('bankTransactionId', bankTransactionId);
    fd.append('receiptFile', receiptFile);
    return apiRequest(`/api/v1/payments/${paymentId}/submit`, { method: 'POST', body: fd });
  },
  retry: (paymentId) => apiRequest(`/api/v1/payments/${paymentId}/retry`, { method: 'POST' }),
  detail: (paymentId) => apiRequest(`/api/v1/payments/${paymentId}`),
  myHistory: (page = 0, size = 20) => apiRequest(`/api/v1/payments/me/history?page=${page}&size=${size}`),
  receiptUrl: (paymentId) => apiUrl(`/api/v1/payments/${paymentId}/receipt`),
};

export const engagementApi = {
  createInquiry: (payload) => apiRequest('/api/v1/inquiries', { method: 'POST', body: JSON.stringify(payload) }),
  myInquiries: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/inquiries/my${q ? `?${q}` : ''}`);
  },
  updateInquiryStatus: (id, status) =>
    apiRequest(`/api/v1/inquiries/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
  conversations: (page = 0, size = 20) => apiRequest(`/api/v1/conversations?page=${page}&size=${size}`),
  messages: (conversationId) => apiRequest(`/api/v1/conversations/${conversationId}/messages`),
  sendMessage: (conversationId, content) =>
    apiRequest(`/api/v1/conversations/${conversationId}/messages`, {
      method: 'POST',
      body: JSON.stringify({ content }),
    }),
  createAppointment: (payload) => apiRequest('/api/v1/appointments', { method: 'POST', body: JSON.stringify(payload) }),
  myAppointments: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/appointments/my${q ? `?${q}` : ''}`);
  },
  respondAppointment: (id, payload) =>
    apiRequest(`/api/v1/appointments/${id}/respond`, { method: 'PATCH', body: JSON.stringify(payload) }),
  cancelAppointment: (id) => apiRequest(`/api/v1/appointments/${id}/cancel`, { method: 'PATCH' }),
  completeAppointment: (id) => apiRequest(`/api/v1/appointments/${id}/complete`, { method: 'PATCH' }),
  notifications: (unreadOnly = false, page = 0, size = 20) =>
    apiRequest(`/api/v1/notifications?unreadOnly=${unreadOnly}&page=${page}&size=${size}`),
  unreadCount: () => apiRequest('/api/v1/notifications/unread-count'),
  markNotificationRead: (id) => apiRequest(`/api/v1/notifications/${id}/read`, { method: 'PATCH' }),
  markAllNotificationsRead: () => apiRequest('/api/v1/notifications/read-all', { method: 'PATCH' }),
  submitReport: (payload) => apiRequest('/api/v1/reports', { method: 'POST', body: JSON.stringify(payload) }),
};

export const inspectionApi = {
  myAssignments: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/inspections/my-assignments${q ? `?${q}` : ''}`);
  },
  detail: (id) => apiRequest(`/api/v1/inspections/${id}`),
  schedule: (id, scheduledAt) =>
    apiRequest(`/api/v1/inspections/${id}/schedule`, { method: 'PATCH', body: JSON.stringify({ scheduledAt }) }),
  submitReport: (id, payload) =>
    apiRequest(`/api/v1/inspections/${id}/report`, { method: 'POST', body: JSON.stringify(payload) }),
  adminList: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/inspections/admin${q ? `?${q}` : ''}`);
  },
  assign: (payload) => apiRequest('/api/v1/inspections', { method: 'POST', body: JSON.stringify(payload) }),
};

export const adminApi = {
  dashboard: () => apiRequest('/api/v1/admin/dashboard'),
  users: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/users${q ? `?${q}` : ''}`);
  },
  updateUserStatus: (userId, status) =>
    apiRequest(`/api/v1/admin/users/${userId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
  assignRole: (userId, roleName) =>
    apiRequest(`/api/v1/admin/users/${userId}/roles`, { method: 'POST', body: JSON.stringify({ roleName }) }),
  revokeRole: (userId, roleName) =>
    apiRequest(`/api/v1/admin/users/${userId}/roles/${roleName}`, { method: 'DELETE' }),
  properties: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/property-verifications/admin/properties${q ? `?${q}` : ''}`);
  },
  updatePropertyStatus: (propertyId, listingStatus) =>
    apiRequest(`/api/v1/property-verifications/admin/properties/${propertyId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ listingStatus }),
    }),
  verifications: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/property-verifications/admin/pending${q ? `?${q}` : ''}`);
  },
  verificationDetail: (verificationId) => apiRequest(`/api/v1/property-verifications/${verificationId}`),
  decidePropertyVerification: (verificationId, payload) =>
    apiRequest(`/api/v1/property-verifications/${verificationId}/decision`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
  plans: () => apiRequest('/api/v1/admin/plans'),
  createPlan: (payload) => apiRequest('/api/v1/admin/plans', { method: 'POST', body: JSON.stringify(payload) }),
  updatePlan: (planId, payload) =>
    apiRequest(`/api/v1/admin/plans/${planId}`, { method: 'PUT', body: JSON.stringify(payload) }),
  subscriptions: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/subscriptions${q ? `?${q}` : ''}`);
  },
  payments: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/payments${q ? `?${q}` : ''}`);
  },
  verifyPayment: (paymentId) => apiRequest(`/api/v1/admin/payments/${paymentId}/verify`, { method: 'POST' }),
  rejectPayment: (paymentId, reason) =>
    apiRequest(`/api/v1/admin/payments/${paymentId}/reject`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    }),
  bankAccount: () => apiRequest('/api/v1/admin/bank-account'),
  updateBankAccount: (payload) =>
    apiRequest('/api/v1/admin/bank-account', { method: 'PUT', body: JSON.stringify(payload) }),
  reports: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/reports${q ? `?${q}` : ''}`);
  },
  resolveReport: (reportId, payload) =>
    apiRequest(`/api/v1/admin/reports/${reportId}/resolve`, { method: 'PATCH', body: JSON.stringify(payload) }),
  inquiries: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/inquiries${q ? `?${q}` : ''}`);
  },
  appointments: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/appointments${q ? `?${q}` : ''}`);
  },
  auditLogs: (page = 0, size = 30) => apiRequest(`/api/v1/admin/audit-logs?page=${page}&size=${size}`),
};

export const landAdminApi = {
  offices: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/land-admin/offices${q ? `?${q}` : ''}`);
  },
  createOffice: (payload) =>
    apiRequest('/api/v1/land-admin/offices', { method: 'POST', body: JSON.stringify(payload) }),
  updateOffice: (officeId, payload) =>
    apiRequest(`/api/v1/land-admin/offices/${officeId}`, { method: 'PUT', body: JSON.stringify(payload) }),
  timeline: (verificationId, params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/land-admin/verifications/${verificationId}/communications${q ? `?${q}` : ''}`);
  },
  sendEmail: (verificationId, requestPayload, files = []) => {
    const fd = new FormData();
    fd.append('request', new Blob([JSON.stringify(requestPayload)], { type: 'application/json' }));
    for (const f of files) fd.append('files', f);
    return apiRequest(`/api/v1/land-admin/verifications/${verificationId}/email`, { method: 'POST', body: fd });
  },
  recordManual: (verificationId, requestPayload, files = []) => {
    const fd = new FormData();
    fd.append('request', new Blob([JSON.stringify(requestPayload)], { type: 'application/json' }));
    for (const f of files) fd.append('files', f);
    return apiRequest(`/api/v1/land-admin/verifications/${verificationId}/manual`, { method: 'POST', body: fd });
  },
  attachmentUrl: (communicationId, index) =>
    apiUrl(`/api/v1/land-admin/communications/${communicationId}/attachments/${index}`),
};

export const saleApi = {
  createPurchaseRequest: (payload) =>
    apiRequest('/api/v1/purchase-requests', { method: 'POST', body: JSON.stringify(payload) }),
  myBuyerRequests: () => apiRequest('/api/v1/purchase-requests/buyer'),
  mySellerRequests: () => apiRequest('/api/v1/purchase-requests/seller'),
  acceptRequest: (id, note) =>
    apiRequest(`/api/v1/purchase-requests/${id}/accept`, { method: 'POST', body: JSON.stringify({ note }) }),
  rejectRequest: (id, note) =>
    apiRequest(`/api/v1/purchase-requests/${id}/reject`, { method: 'POST', body: JSON.stringify({ note }) }),
  buyerTransactions: () => apiRequest('/api/v1/transactions/buyer'),
  sellerTransactions: () => apiRequest('/api/v1/transactions/seller'),
  initiatePayment: (id, providerName = 'DEMO_GATEWAY', reference = '') =>
    apiRequest(`/api/v1/transactions/${id}/pay`, { method: 'POST', body: JSON.stringify({ providerName, reference }) }),
  transactionEvents: (id) => apiRequest(`/api/v1/transactions/${id}/events`),
  adminTransactions: () => apiRequest('/api/v1/admin/transactions'),
  adminUpdatePaymentStatus: (id, confirmed, note) =>
    apiRequest(`/api/v1/admin/transactions/${id}/payment-status`, {
      method: 'POST',
      body: JSON.stringify({ confirmed, note }),
    }),
  adminSettle: (id, settledAmount, note) =>
    apiRequest(`/api/v1/admin/transactions/${id}/settle`, {
      method: 'POST',
      body: JSON.stringify({ settledAmount, note }),
    }),
  getCommissionRate: () => apiRequest('/api/v1/admin/commission-rate'),
  updateCommissionRate: (rate) =>
    apiRequest('/api/v1/admin/commission-rate', { method: 'PUT', body: JSON.stringify({ rate }) }),
  commissionBreakdown: (id) => apiRequest(`/api/v1/transactions/${id}/commission`),
  proposePrice: (id, proposedPrice, confirm = false) =>
    apiRequest(`/api/v1/transactions/${id}/price-proposals`, {
      method: 'POST',
      body: JSON.stringify({ proposedPrice, confirm }),
    }),
  listDocuments: (id) => apiRequest(`/api/v1/transactions/${id}/documents`),
  uploadDocument: (id, documentType, file) => {
    const fd = new FormData();
    fd.append('documentType', documentType);
    fd.append('file', file);
    return apiRequest(`/api/v1/transactions/${id}/documents`, { method: 'POST', body: fd });
  },
  documentDownloadUrl: (docId) => apiUrl(`/api/v1/transactions/documents/${docId}/file`),
  listCommissionPayments: (id) => apiRequest(`/api/v1/transactions/${id}/commission-payments`),
  submitCommissionPayment: (id, { partyRole, paymentMethod, referenceNumber, file }) => {
    const fd = new FormData();
    if (partyRole) fd.append('partyRole', partyRole);
    fd.append('paymentMethod', paymentMethod);
    fd.append('referenceNumber', referenceNumber);
    if (file) fd.append('file', file);
    return apiRequest(`/api/v1/transactions/${id}/commission-payments`, { method: 'POST', body: fd });
  },
  adminVerifyCommission: (paymentId, note = '') =>
    apiRequest(`/api/v1/admin/commission-payments/${paymentId}/verify`, { method: 'POST', body: JSON.stringify({ note }) }),
  adminRejectCommission: (paymentId, note) =>
    apiRequest(`/api/v1/admin/commission-payments/${paymentId}/reject`, { method: 'POST', body: JSON.stringify({ note }) }),
  confirmHandover: (id) => apiRequest(`/api/v1/transactions/${id}/handover-confirmations`, { method: 'POST' }),
  listDisputes: (id) => apiRequest(`/api/v1/transactions/${id}/disputes`),
  openDispute: (id, reason, description) =>
    apiRequest(`/api/v1/transactions/${id}/disputes`, { method: 'POST', body: JSON.stringify({ reason, description }) }),
  adminCompleteSale: (id, note = '') =>
    apiRequest(`/api/v1/admin/transactions/${id}/complete`, { method: 'POST', body: JSON.stringify({ note }) }),
};

export const agreementApi = {
  current: (type) => apiRequest(`/api/v1/agreements/${type}/current`),
  versions: (type) => apiRequest(`/api/v1/agreements/${type}/versions`),
  status: (type) => apiRequest(`/api/v1/agreements/${type}/status`),
  accept: (agreementType, propertyId = null, transactionId = null) =>
    apiRequest('/api/v1/agreements/acceptances', {
      method: 'POST',
      body: JSON.stringify({ agreementType, propertyId, transactionId }),
    }),
  myAcceptances: () => apiRequest('/api/v1/agreements/acceptances/my'),
  adminCreateDraft: (payload) => apiRequest('/api/v1/admin/agreements', { method: 'POST', body: JSON.stringify(payload) }),
  adminPublish: (id) => apiRequest(`/api/v1/admin/agreements/${id}/publish`, { method: 'POST', body: JSON.stringify({}) }),
};

export const contactApi = {
  submit: (payload) => apiRequest('/api/v1/contact', { method: 'POST', body: JSON.stringify(payload) }),
  adminList: (params = {}) => {
    const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
    const q = new URLSearchParams(clean).toString();
    return apiRequest(`/api/v1/admin/contact-messages${q ? `?${q}` : ''}`);
  },
  adminUpdate: (id, status, adminNote = '') =>
    apiRequest(`/api/v1/admin/contact-messages/${id}`, {
      method: 'PATCH',
      body: JSON.stringify({ status, adminNote }),
    }),
};
