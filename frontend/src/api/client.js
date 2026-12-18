const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

function getToken() {
  return localStorage.getItem('grabngo_token');
}

async function request(path, options = {}) {
  const token = getToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  if (res.status === 401) {
    localStorage.removeItem('grabngo_token');
    localStorage.removeItem('grabngo_user');
  }

  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    const err = new Error(data?.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.code = data?.code;
    throw err;
  }

  return data;
}

export const authApi = {
  login: (payload) => request('/api/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  register: (payload) => request('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => request('/api/auth/me'),
};

export const studentApi = {
  getDashboard: () => request('/api/student/dashboard'),
  getMenu: ({ category, search, sort } = {}) => {
    const params = new URLSearchParams();
    if (category && category !== 'ALL') params.set('category', category);
    if (search) params.set('search', search);
    if (sort) params.set('sort', sort);
    const qs = params.toString();
    return request(`/api/student/menu${qs ? `?${qs}` : ''}`);
  },
  getDish: (id) => request(`/api/student/menu/${id}`),
  validateCart: (items) =>
    request('/api/student/cart/validate', {
      method: 'POST',
      body: JSON.stringify({ items }),
    }),
  getSlots: (date) => request(`/api/student/slots${date ? `?date=${date}` : ''}`),
  createOrder: (payload) =>
    request('/api/student/orders', { method: 'POST', body: JSON.stringify(payload) }),
  getOrder: (id) => request(`/api/student/orders/${id}`),
  getActivePolls: () => request('/api/student/polls/active'),
  voteInPoll: (pollId, optionId) =>
    request(`/api/student/polls/${pollId}/vote`, {
      method: 'POST',
      body: JSON.stringify({ optionId }),
    }),
  createSuggestion: (payload) =>
    request('/api/student/suggestions', { method: 'POST', body: JSON.stringify(payload) }),
  getMySuggestions: () => request('/api/student/suggestions/my'),
};

export const paymentApi = {
  createOrder: (orderId) =>
    request('/api/payments/create-order', {
      method: 'POST',
      body: JSON.stringify({ orderId }),
    }),
  verify: (payload) =>
    request('/api/payments/verify', { method: 'POST', body: JSON.stringify(payload) }),
  reportFailure: (payload) =>
    request('/api/payments/fail', { method: 'POST', body: JSON.stringify(payload) }),
  getStatus: (orderId) => request(`/api/payments/${orderId}/status`),
};
