import React, { createContext, useContext, useEffect, useState } from 'react';
import api, {
  authApi,
  clearStoredAuth,
  clearStoredStudentAuth,
  getStoredAuth,
  getStoredStudentAuth,
  setStoredAuth,
  setStoredStudentAuth,
} from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => {
    const stored = getStoredAuth();
    return stored && stored.role === 'ADMIN' ? stored : null;
  });

  const [studentAuth, setStudentAuth] = useState(() => {
    const stored = getStoredStudentAuth();
    return stored && stored.role === 'STUDENT' ? stored : null;
  });

  useEffect(() => {
    const onStudentUnauthorized = () => {
      clearStoredStudentAuth();
      setStudentAuth(null);
    };
    window.addEventListener('grabngo:student-unauthorized', onStudentUnauthorized);
    return () => window.removeEventListener('grabngo:student-unauthorized', onStudentUnauthorized);
  }, []);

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

  const studentLogin = async (registrationNumber, password) => {
    const data = await authApi.studentLogin({ registrationNumber, password });
    if (data.role !== 'STUDENT') {
      throw new Error('Access denied: Student account required');
    }
    setStoredStudentAuth(data);
    setStudentAuth(data);
    return data;
  };

  const studentRegister = async (payload) => {
    return authApi.studentRegister(payload);
  };

  const studentLogout = () => {
    clearStoredStudentAuth();
    setStudentAuth(null);
  };

  const updateStudentSession = (profile) => {
    setStudentAuth((prev) => {
      if (!prev) return prev;
      const next = {
        ...prev,
        name: profile.fullName || profile.name || prev.name,
        mobileNumber: profile.mobileNumber ?? prev.mobileNumber,
        email: profile.email ?? prev.email,
      };
      setStoredStudentAuth(next);
      return next;
    });
  };

  return (
    <AuthContext.Provider
      value={{
        auth,
        isAuthenticated: Boolean(auth?.token),
        login,
        logout,
        updateSessionUser,
        studentAuth,
        isStudentAuthenticated: Boolean(studentAuth?.token),
        studentLogin,
        studentRegister,
        studentLogout,
        updateStudentSession,
      }}
    >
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
