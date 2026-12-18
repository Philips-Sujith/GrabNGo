import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import AdminLayout from './components/AdminLayout';
import AdminLoginPage from './pages/AdminLoginPage';
import DashboardPage from './pages/DashboardPage';
import ManageMenuPage from './pages/ManageMenuPage';
import ManageOrdersPage from './pages/ManageOrdersPage';
import TransactionHistoryPage from './pages/TransactionHistoryPage';
import VotingPage from './pages/VotingPage';
import ProfilePage from './pages/ProfilePage';

function RequireAdmin({ children }) {
  const { isAuthenticated, auth } = useAuth();
  if (!isAuthenticated || auth?.role !== 'ADMIN') {
    return <Navigate to="/admin/login" replace />;
  }
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/admin/login" element={<AdminLoginPage />} />
          <Route
            path="/admin"
            element={
              <RequireAdmin>
                <AdminLayout />
              </RequireAdmin>
            }
          >
            <Route index element={<Navigate to="/admin/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="menu" element={<ManageMenuPage />} />
            <Route path="orders" element={<ManageOrdersPage />} />
            <Route path="transactions" element={<TransactionHistoryPage />} />
            <Route path="polls" element={<VotingPage />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>
          <Route path="*" element={<Navigate to="/admin/login" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
