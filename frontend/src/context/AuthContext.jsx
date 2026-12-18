import { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/client';

const AuthContext = createContext(null);
const TOKEN_KEY = 'grabngo_token';
const USER_KEY = 'grabngo_user';

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const stored = localStorage.getItem(USER_KEY);
      return stored ? JSON.parse(stored) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY));
  const [loading, setLoading] = useState(Boolean(localStorage.getItem(TOKEN_KEY)));

  useEffect(() => {
    const handleUnauthorized = () => {
      setUser(null);
      setToken(null);
    };
    window.addEventListener('grabngo:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('grabngo:unauthorized', handleUnauthorized);
  }, []);

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    authApi
      .me()
      .then((profile) => {
        const normalized =
          profile.role === 'ADMIN'
            ? { role: 'ADMIN', userId: profile.userId, name: profile.name }
            : { ...profile, role: profile.role || 'STUDENT' };
        setUser(normalized);
        localStorage.setItem(USER_KEY, JSON.stringify(normalized));
      })
      .catch(() => {
        setUser(null);
        setToken(null);
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
      })
      .finally(() => setLoading(false));
  }, [token]);

  const login = async (identifier, password) => {
    const payload = identifier.includes('@')
      ? { email: identifier, password }
      : { registrationNumber: identifier, password };
    const res = await authApi.login(payload);
    const profile = { ...res.user, role: res.user?.role || 'STUDENT' };
    localStorage.setItem(TOKEN_KEY, res.token);
    localStorage.setItem(USER_KEY, JSON.stringify(profile));
    setToken(res.token);
    setUser(profile);
    return profile;
  };

  const register = async (payload) => {
    const res = await authApi.register({
      registrationNumber: payload.registrationNumber,
      name: payload.name || payload.fullName,
      email: payload.email,
      password: payload.password,
      confirmPassword: payload.confirmPassword,
      phone: payload.phone || payload.mobileNumber,
    });
    const profile = { ...res.user, role: res.user?.role || 'STUDENT' };
    localStorage.setItem(TOKEN_KEY, res.token);
    localStorage.setItem(USER_KEY, JSON.stringify(profile));
    setToken(res.token);
    setUser(profile);
    return profile;
  };

  const adminLogin = async (adminUniqueId, password) => {
    const data = await authApi.adminLogin({ adminUniqueId, password });
    if (data.role !== 'ADMIN') {
      throw new Error('Access denied: Admin privileges required');
    }
    const adminUser = { role: 'ADMIN', userId: data.userId, name: data.name };
    localStorage.setItem(TOKEN_KEY, data.token);
    localStorage.setItem(USER_KEY, JSON.stringify(adminUser));
    setToken(data.token);
    setUser(adminUser);
    return adminUser;
  };

  const updateStoredUser = (updates) => {
    setUser((prev) => {
      if (!prev) return prev;
      const next = { ...prev, ...updates };
      localStorage.setItem(USER_KEY, JSON.stringify(next));
      return next;
    });
  };

  const logout = () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    setToken(null);
    setUser(null);
  };

  const role = user?.role || null;
  const isAuthenticated = Boolean(token && user);

  return (
    <AuthContext.Provider
      value={{
        user,
        student: role === 'STUDENT' ? user : null,
        auth: role === 'ADMIN' ? { ...user, token } : null,
        token,
        role,
        isAuthenticated,
        loading,
        login,
        register,
        adminLogin,
        updateStoredUser,
        updateStoredStudent: updateStoredUser,
        updateSessionUser: updateStoredUser,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
