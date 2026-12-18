import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { CartProvider } from './context/CartContext';
import Layout from './components/Layout';
import AdminLayout from './components/AdminLayout';
import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import DashboardPage from './pages/DashboardPage';
import MenuPage from './pages/MenuPage';
import CartCheckoutPage from './pages/CartCheckoutPage';
import OrderHistoryPage from './pages/OrderHistoryPage';
import SuggestionsPage from './pages/SuggestionsPage';
import ProfilePage from './pages/ProfilePage';
import AdminLoginPage from './pages/admin/AdminLoginPage';
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import ManageMenuPage from './pages/admin/ManageMenuPage';
import ManageOrdersPage from './pages/admin/ManageOrdersPage';
import TransactionHistoryPage from './pages/admin/TransactionHistoryPage';
import VotingPage from './pages/admin/VotingPage';
import AdminSuggestionsPage from './pages/admin/AdminSuggestionsPage';
import AdminProfilePage from './pages/admin/AdminProfilePage';

function LoadingScreen() {
  return (
    <div className="min-h-screen flex items-center justify-center text-slate-500 text-sm">
      Loading GrabNGo...
    </div>
  );
}

function RequireStudent({ children }) {
  const { isAuthenticated, role, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (role === 'ADMIN') return <Navigate to="/admin/dashboard" replace />;
  return children;
}

function RequireAdmin({ children }) {
  const { isAuthenticated, role, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (!isAuthenticated) return <Navigate to="/admin/login" replace />;
  if (role !== 'ADMIN') return <Navigate to="/dashboard" replace />;
  return children;
}

function PublicAuthOnly({ children }) {
  const { isAuthenticated, role, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (isAuthenticated) {
    return <Navigate to={role === 'ADMIN' ? '/admin/dashboard' : '/dashboard'} replace />;
  }
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <CartProvider>
        <BrowserRouter>
          <Routes>
            {/* Public Homepage & Auth */}
            <Route path="/" element={<LandingPage />} />
            <Route
              path="/login"
              element={
                <PublicAuthOnly>
                  <LoginPage />
                </PublicAuthOnly>
              }
            />
            <Route
              path="/register"
              element={
                <PublicAuthOnly>
                  <RegisterPage />
                </PublicAuthOnly>
              }
            />
            <Route path="/admin/login" element={<AdminLoginPage />} />

            {/* Protected Student Portal */}
            <Route
              element={
                <RequireStudent>
                  <Layout />
                </RequireStudent>
              }
            >
              <Route path="/dashboard" element={<DashboardPage />} />
              <Route path="/menu" element={<MenuPage />} />
              <Route path="/checkout" element={<CartCheckoutPage />} />
              <Route path="/cart" element={<CartCheckoutPage />} />
              <Route path="/orders" element={<OrderHistoryPage />} />
              <Route path="/suggestions" element={<SuggestionsPage />} />
              <Route path="/profile" element={<ProfilePage />} />
            </Route>

            {/* Protected Admin Portal */}
            <Route
              path="/admin"
              element={
                <RequireAdmin>
                  <AdminLayout />
                </RequireAdmin>
              }
            >
              <Route index element={<Navigate to="/admin/dashboard" replace />} />
              <Route path="dashboard" element={<AdminDashboardPage />} />
              <Route path="menu" element={<ManageMenuPage />} />
              <Route path="orders" element={<ManageOrdersPage />} />
              <Route path="transactions" element={<TransactionHistoryPage />} />
              <Route path="polls" element={<VotingPage />} />
              <Route path="suggestions" element={<AdminSuggestionsPage />} />
              <Route path="profile" element={<AdminProfilePage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </CartProvider>
    </AuthProvider>
  );
}
