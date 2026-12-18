import axios from 'axios';

const ADMIN_AUTH_KEY = 'grabngo_admin_auth';
const STUDENT_AUTH_KEY = 'grabngo_student_auth';

export const getStoredAuth = () => {
  try {
    const raw = localStorage.getItem(ADMIN_AUTH_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
};

export const setStoredAuth = (authData) => {
  localStorage.setItem(ADMIN_AUTH_KEY, JSON.stringify(authData));
};

export const clearStoredAuth = () => {
  localStorage.removeItem(ADMIN_AUTH_KEY);
};

export const getStoredStudentAuth = () => {
  try {
    const raw = localStorage.getItem(STUDENT_AUTH_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
};

export const setStoredStudentAuth = (authData) => {
  localStorage.setItem(STUDENT_AUTH_KEY, JSON.stringify(authData));
};

export const clearStoredStudentAuth = () => {
  localStorage.removeItem(STUDENT_AUTH_KEY);
};

const api = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const auth = getStoredAuth();
  if (auth?.token) {
    config.headers.Authorization = `Bearer ${auth.token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/')) {
      clearStoredAuth();
      if (window.location.pathname.startsWith('/admin') && window.location.pathname !== '/admin/login') {
        window.location.href = '/admin/login';
      }
    }
    return Promise.reject(error);
  }
);

export default api;

export async function studentRequest(path, options = {}) {
  const studentAuth = getStoredStudentAuth();
  const headers = {
    'Content-Type': 'application/json',
    ...(studentAuth?.token ? { Authorization: `Bearer ${studentAuth.token}` } : {}),
    ...options.headers,
  };

  const res = await fetch(path, {
    ...options,
    headers,
  });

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
    if (res.status === 401 && !path.startsWith('/api/auth/')) {
      clearStoredStudentAuth();
      window.dispatchEvent(new Event('grabngo:student-unauthorized'));
    }
    const err = new Error(data?.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.fieldErrors = data?.fieldErrors || data?.errors || null;
    throw err;
  }

  return data;
}

export const authApi = {
  studentLogin: (payload) =>
    studentRequest('/api/auth/student/login', { method: 'POST', body: JSON.stringify(payload) }),
  studentRegister: (payload) =>
    studentRequest('/api/auth/student/register', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => studentRequest('/api/auth/me'),
};

export const studentApi = {
  getDashboard: () => studentRequest('/api/student/dashboard'),
  getProfile: () => studentRequest('/api/student/profile'),
  updateProfile: (payload) =>
    studentRequest('/api/student/profile', { method: 'PUT', body: JSON.stringify(payload) }),
  getMenu: ({ category, search, sort } = {}) => {
    const params = new URLSearchParams();
    if (category && category !== 'ALL') params.set('category', category);
    if (search) params.set('search', search);
    if (sort) params.set('sort', sort);
    const qs = params.toString();
    return studentRequest(`/api/student/menu${qs ? `?${qs}` : ''}`);
  },
  getDish: (id) => studentRequest(`/api/student/menu/${id}`),
  validateCart: (items) =>
    studentRequest('/api/student/cart/validate', {
      method: 'POST',
      body: JSON.stringify({ items }),
    }),
  getSlots: (date) => studentRequest(`/api/student/slots${date ? `?date=${date}` : ''}`),
  createOrder: (payload) =>
    studentRequest('/api/student/orders', { method: 'POST', body: JSON.stringify(payload) }),
  getOrders: () => studentRequest('/api/student/orders/history'),
  getOrder: (id) => studentRequest(`/api/student/orders/${id}`),
  prepareOrderAgain: (orderId) =>
    studentRequest(`/api/student/orders/${orderId}/order-again`, { method: 'POST' }),
  getActivePolls: () => studentRequest('/api/student/polls/active'),
  voteInPoll: (pollId, optionId) =>
    studentRequest(`/api/student/polls/${pollId}/vote`, {
      method: 'POST',
      body: JSON.stringify({ optionId }),
    }),
  createSuggestion: (payload) =>
    studentRequest('/api/student/suggestions', { method: 'POST', body: JSON.stringify(payload) }),
  getMySuggestions: () => studentRequest('/api/student/suggestions'),
};

export const paymentApi = {
  createOrder: (orderId) =>
    studentRequest('/api/payments/create-order', {
      method: 'POST',
      body: JSON.stringify({ orderId }),
    }),
  verify: (payload) =>
    studentRequest('/api/payments/verify', { method: 'POST', body: JSON.stringify(payload) }),
  reportFailure: (payload) =>
    studentRequest('/api/payments/fail', { method: 'POST', body: JSON.stringify(payload) }),
  getStatus: (orderId) => studentRequest(`/api/payments/${orderId}/status`),
};
