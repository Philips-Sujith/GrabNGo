import React, { createContext, useContext, useState } from 'react';
import api, { clearStoredAuth, getStoredAuth, setStoredAuth } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => {
    const stored = getStoredAuth();
    return stored && stored.role === 'ADMIN' ? stored : null;
  });

  const login = async (adminUniqueId, password) => {
    const { data } = await api.post('/auth/admin/login', { adminUniqueId, password });
    if (data.role !== 'ADMIN') {
      throw new Error('Access denied: Admin privileges required');
    }
    setStoredAuth(data);
    setAuth(data);
    return data;
  };

  const logout = () => {
    clearStoredAuth();
    setAuth(null);
  };

  const updateSessionUser = (updates) => {
    setAuth((prev) => {
      if (!prev) return prev;
      const next = { ...prev, ...updates };
      setStoredAuth(next);
      return next;
    });
  };

  return (
    <AuthContext.Provider value={{ auth, isAuthenticated: Boolean(auth?.token), login, logout, updateSessionUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
