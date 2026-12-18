import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { CartProvider } from './context/CartContext';
import AdminLayout from './components/AdminLayout';
import StudentLayout from './components/StudentLayout';
import HomePage from './pages/HomePage';
import AdminLoginPage from './pages/AdminLoginPage';
import DashboardPage from './pages/DashboardPage';
import ManageMenuPage from './pages/ManageMenuPage';
import ManageOrdersPage from './pages/ManageOrdersPage';
import TransactionHistoryPage from './pages/TransactionHistoryPage';
import VotingPage from './pages/VotingPage';
import ProfilePage from './pages/ProfilePage';
import StudentLoginPage from './pages/StudentLoginPage';
import StudentRegisterPage from './pages/StudentRegisterPage';
import StudentDashboardPage from './pages/StudentDashboardPage';
import MenuPage from './pages/MenuPage';
import CartCheckoutPage from './pages/CartCheckoutPage';
import OrderHistoryPage from './pages/OrderHistoryPage';
import SuggestionsPage from './pages/SuggestionsPage';
import StudentProfilePage from './pages/StudentProfilePage';

function RequireAdmin({ children }) {
  const { isAuthenticated, auth } = useAuth();
  if (!isAuthenticated || auth?.role !== 'ADMIN') {
    return <Navigate to="/admin/login" replace />;
  }
  return children;
}

function RequireStudent({ children }) {
  const { isStudentAuthenticated, studentAuth } = useAuth();
  if (!isStudentAuthenticated || studentAuth?.role !== 'STUDENT') {
    return <Navigate to="/login" replace />;
  }
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <CartProvider>
        <BrowserRouter>
          <Routes>
            {/* Public Homepage & Auth Entry */}
            <Route path="/" element={<HomePage />} />
            <Route path="/login" element={<StudentLoginPage />} />
            <Route path="/register" element={<StudentRegisterPage />} />
            <Route path="/admin/login" element={<AdminLoginPage />} />

            {/* Student Portal Routes */}
            <Route
              element={
                <RequireStudent>
                  <StudentLayout />
                </RequireStudent>
              }
            >
              <Route path="/dashboard" element={<StudentDashboardPage />} />
              <Route path="/menu" element={<MenuPage />} />
              <Route path="/checkout" element={<CartCheckoutPage />} />
              <Route path="/cart" element={<Navigate to="/checkout" replace />} />
              <Route path="/orders" element={<OrderHistoryPage />} />
              <Route path="/suggestions" element={<SuggestionsPage />} />
              <Route path="/profile" element={<StudentProfilePage />} />
            </Route>

            {/* Admin Portal Routes */}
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

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </CartProvider>
    </AuthProvider>
  );
}
