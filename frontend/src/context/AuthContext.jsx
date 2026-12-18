import { createContext, useContext, useEffect, useState } from 'react';
import { apiRequest } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('grabngo_token'));
  const [student, setStudent] = useState(() => {
    const raw = localStorage.getItem('grabngo_student');
    if (!raw) return null;
    try {
      return JSON.parse(raw);
    } catch {
      return null;
    }
  });

  useEffect(() => {
    const handleUnauthorized = () => {
      setToken(null);
      setStudent(null);
    };
    window.addEventListener('grabngo:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('grabngo:unauthorized', handleUnauthorized);
  }, []);

  const login = async (registrationNumber, password) => {
    const data = await apiRequest('/auth/student/login', {
      method: 'POST',
      body: JSON.stringify({ registrationNumber, password })
    });
    localStorage.setItem('grabngo_token', data.token);
    localStorage.setItem('grabngo_student', JSON.stringify(data.student));
    setToken(data.token);
    setStudent(data.student);
    return data.student;
  };

  const register = async (payload) => {
    return apiRequest('/auth/student/register', {
      method: 'POST',
      body: JSON.stringify(payload)
    });
  };

  const updateStoredStudent = (updatedStudent) => {
    localStorage.setItem('grabngo_student', JSON.stringify(updatedStudent));
    setStudent(updatedStudent);
  };

  const logout = () => {
    localStorage.removeItem('grabngo_token');
    localStorage.removeItem('grabngo_student');
    setToken(null);
    setStudent(null);
  };

  return (
    <AuthContext.Provider
      value={{
        token,
        student,
        isAuthenticated: Boolean(token && student),
        login,
        register,
        logout,
        updateStoredStudent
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
