import axios from 'axios';

const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '');
const TOKEN_KEY = 'grabngo_token';
const USER_KEY = 'grabngo_user';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export class ApiError extends Error {
  constructor(message, status, code = null, fieldErrors = null) {
    super(message);
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

export async function apiRequest(path, options = {}) {
  const normalizedPath = path.startsWith('/api') ? path : `/api${path.startsWith('/') ? '' : '/'}${path}`;
  const token = getToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {}),
  };

  const res = await fetch(`${API_BASE}${normalizedPath}`, {
    ...options,
    headers,
  });

  if (res.status === 401 && !normalizedPath.startsWith('/api/auth/')) {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    window.dispatchEvent(new Event('grabngo:unauthorized'));
  }

  const text = await res.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!res.ok) {
    throw new ApiError(
      data?.message || `Request failed (${res.status})`,
      res.status,
      data?.code || null,
      data?.errors || null
    );
  }

  return data;
}

export const authApi = {
  login: (payload) => apiRequest('/api/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  register: (payload) => apiRequest('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  adminLogin: (payload) => apiRequest('/api/auth/admin/login', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => apiRequest('/api/auth/me'),
};

export const publicApi = {
  getMenu: (category) => {
    const qs = category && category !== 'ALL' ? `?category=${category}` : '';
    return apiRequest(`/api/public/menu${qs}`);
  },
  getSlots: () => apiRequest('/api/public/slots'),
  getPolls: () => apiRequest('/api/public/polls'),
};

export const studentApi = {
  getDashboard: () => apiRequest('/api/student/dashboard'),
  getMenu: ({ category, search, sort } = {}) => {
    const params = new URLSearchParams();
    if (category && category !== 'ALL') params.set('category', category);
    if (search) params.set('search', search);
    if (sort) params.set('sort', sort);
    const qs = params.toString();
    return apiRequest(`/api/student/menu${qs ? `?${qs}` : ''}`);
  },
  getDish: (id) => apiRequest(`/api/student/menu/${id}`),
  validateCart: (items) =>
    apiRequest('/api/student/cart/validate', {
      method: 'POST',
      body: JSON.stringify({ items }),
    }),
  getSlots: (date) => apiRequest(`/api/student/slots${date ? `?date=${date}` : ''}`),
  createOrder: (payload) =>
    apiRequest('/api/student/orders', { method: 'POST', body: JSON.stringify(payload) }),
  getOrder: (id) => apiRequest(`/api/student/orders/${id}`),
  getOrderHistory: () => apiRequest('/api/student/orders/history'),
  orderAgain: (id) => apiRequest(`/api/student/orders/${id}/order-again`, { method: 'POST' }),
  getProfile: () => apiRequest('/api/student/profile'),
  updateProfile: (payload) =>
    apiRequest('/api/student/profile', { method: 'PUT', body: JSON.stringify(payload) }),
  getActivePolls: () => apiRequest('/api/student/polls/active'),
  voteInPoll: (pollId, optionId) =>
    apiRequest(`/api/student/polls/${pollId}/vote`, {
      method: 'POST',
      body: JSON.stringify({ optionId }),
    }),
  createSuggestion: (payload) =>
    apiRequest('/api/student/suggestions', { method: 'POST', body: JSON.stringify(payload) }),
  getMySuggestions: () => apiRequest('/api/student/suggestions'),
};

export const paymentApi = {
  createOrder: (orderId) =>
    apiRequest('/api/payments/create-order', {
      method: 'POST',
      body: JSON.stringify({ orderId }),
    }),
  verify: (payload) =>
    apiRequest('/api/payments/verify', { method: 'POST', body: JSON.stringify(payload) }),
  reportFailure: (payload) =>
    apiRequest('/api/payments/fail', { method: 'POST', body: JSON.stringify(payload) }),
  getStatus: (orderId) => apiRequest(`/api/payments/${orderId}/status`),
};

// Axios client used by Admin Portal pages
const api = axios.create({
  baseURL: `${API_BASE}/api`,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/')) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      window.dispatchEvent(new Event('grabngo:unauthorized'));
    }
    return Promise.reject(error);
  }
);

export default api;
