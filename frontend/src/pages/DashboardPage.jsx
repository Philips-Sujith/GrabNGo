import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Calendar,
  Clock,
  RefreshCw,
  ShoppingBag,
  UtensilsCrossed,
} from 'lucide-react';
import { studentApi } from '../api/client';
import { useCart } from '../context/CartContext';
import OrderTracker from '../components/OrderTracker';

export default function DashboardPage() {
  const { items, totalAmount, itemCount } = useCart();
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const loadDashboard = useCallback(async (isRefresh = false) => {
    if (isRefresh) setRefreshing(true);
    try {
      const data = await studentApi.getDashboard();
      setDashboard(data);
      setError('');
    } catch (err) {
      setError(err.message || 'Failed to load dashboard');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard(false);
    const timer = setInterval(() => loadDashboard(false), 15000);
    return () => clearInterval(timer);
  }, [loadDashboard]);

  if (loading) {
    return (
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="h-72 bg-white rounded-2xl border border-slate-200 animate-pulse" />
        <div className="lg:col-span-2 h-72 bg-white rounded-2xl border border-slate-200 animate-pulse" />
      </div>
    );
  }

  const activeOrder = dashboard?.activeOrder;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Welcome back, {dashboard?.student?.name || 'Student'}
          </h1>
          <p className="text-sm text-slate-500">
            Reg. No: <span className="font-semibold text-slate-700">{dashboard?.student?.registrationNumber}</span>
          </p>
        </div>
        <Link
          to="/menu"
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold shadow-sm transition-colors"
        >
          <UtensilsCrossed className="w-4 h-4" />
          Browse Canteen Menu
        </Link>
      </div>

      {error && (
        <div className="rounded-xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-start">
        {/* Left column: Cart Summary */}
        <aside className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <ShoppingBag className="w-5 h-5 text-orange-600" />
              Cart Summary
            </h2>
            <span
              className={`text-xs font-semibold px-2.5 py-1 rounded-full ${
                itemCount > 0
                  ? 'bg-orange-50 text-orange-700'
                  : 'bg-slate-100 text-slate-500'
              }`}
            >
              {itemCount > 0 ? `${itemCount} item${itemCount > 1 ? 's' : ''} ready` : 'Empty'}
            </span>
          </div>

          {items.length === 0 ? (
            <div className="py-8 text-center space-y-3">
              <div className="w-12 h-12 rounded-2xl bg-slate-100 text-slate-400 flex items-center justify-center mx-auto">
                <ShoppingBag className="w-6 h-6" />
              </div>
              <p className="text-sm text-slate-600">Your cart is currently empty.</p>
              <Link
                to="/menu"
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-slate-900 hover:bg-orange-600 text-white text-sm font-semibold transition-colors"
              >
                Browse Menu
                <ArrowRight className="w-4 h-4" />
              </Link>
            </div>
          ) : (
            <>
              <ul className="divide-y divide-slate-100">
                {items.map((item) => (
                  <li key={item.dishId} className="py-2.5 flex items-center justify-between gap-2 text-sm">
                    <div>
                      <p className="font-medium text-slate-900">{item.dishName}</p>
                      <p className="text-xs text-slate-500">
                        {item.quantity} × ₹{Number(item.unitPrice).toFixed(2)}
                      </p>
                    </div>
                    <span className="font-semibold text-slate-900">
                      ₹{(Number(item.unitPrice) * item.quantity).toFixed(2)}
                    </span>
                  </li>
                ))}
              </ul>

              <div className="pt-3 border-t border-slate-200 flex items-center justify-between">
                <span className="text-sm font-medium text-slate-600">Cart Total</span>
                <span className="text-lg font-bold text-slate-900">₹{totalAmount.toFixed(2)}</span>
              </div>

              <Link
                to="/checkout"
                className="w-full py-2.5 px-4 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold flex items-center justify-center gap-2 transition-colors"
              >
                View Cart &amp; Checkout
                <ArrowRight className="w-4 h-4" />
              </Link>
            </>
          )}
        </aside>

        {/* Main content: Current Order Status & Visual Tracking */}
        <section className="lg:col-span-2 bg-white rounded-2xl border border-slate-200 shadow-sm p-6">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-5">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Current Order Status</h2>
              <p className="text-xs text-slate-500">
                Live status synced with canteen counter
              </p>
            </div>
            <button
              type="button"
              onClick={() => loadDashboard(true)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50 cursor-pointer"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${refreshing ? 'animate-spin' : ''}`} />
              Refresh
            </button>
          </div>

          {!activeOrder ? (
            <div className="py-12 text-center space-y-3 bg-slate-50 rounded-2xl border border-dashed border-slate-200">
              <UtensilsCrossed className="w-10 h-10 text-slate-400 mx-auto" />
              <h3 className="font-semibold text-slate-900">No active order right now</h3>
              <p className="text-sm text-slate-500 max-w-md mx-auto">
                Pre-order your meal, pick a 15-minute collection slot, and skip the canteen queue.
              </p>
              <Link
                to="/menu"
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold transition-colors"
              >
                Browse Menu
                <ArrowRight className="w-4 h-4" />
              </Link>
            </div>
          ) : (
            <div className="space-y-6">
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 bg-slate-50 rounded-2xl p-4 border border-slate-100">
                <div>
                  <p className="text-xs text-slate-500">Order Token ID</p>
                  <p className="text-xl font-extrabold text-orange-600 tracking-wide">
                    #{activeOrder.orderNumber}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-slate-500 flex items-center gap-1">
                    <Calendar className="w-3.5 h-3.5" /> Date
                  </p>
                  <p className="text-sm font-semibold text-slate-900 mt-0.5">
                    {activeOrder.orderDate}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-slate-500 flex items-center gap-1">
                    <Clock className="w-3.5 h-3.5" /> Time Slot
                  </p>
                  <p className="text-sm font-semibold text-slate-900 mt-0.5">
                    {activeOrder.timeSlotLabel}
                  </p>
                </div>
                <div>
                  <p className="text-xs text-slate-500">Status</p>
                  <p className="text-sm font-bold text-slate-900 mt-0.5">
                    {activeOrder.displayStatus}
                  </p>
                </div>
              </div>

              <OrderTracker
                status={activeOrder.status}
                paymentStatus={activeOrder.paymentStatus}
              />

              <div>
                <h3 className="text-sm font-semibold text-slate-700 mb-2">Ordered Dishes</h3>
                <div className="rounded-xl border border-slate-200 divide-y divide-slate-100">
                  {activeOrder.items.map((item) => (
                    <div
                      key={item.dishId}
                      className="px-4 py-2.5 flex items-center justify-between text-sm"
                    >
                      <span className="text-slate-800 font-medium">
                        {item.dishName}{' '}
                        <span className="text-slate-400 font-normal">× {item.quantity}</span>
                      </span>
                      <span className="font-semibold text-slate-900">
                        ₹{Number(item.subtotal).toFixed(2)}
                      </span>
                    </div>
                  ))}
                  <div className="px-4 py-3 bg-slate-50 flex items-center justify-between text-sm font-bold text-slate-900 rounded-b-xl">
                    <span>Total ({activeOrder.paymentStatus})</span>
                    <span>₹{Number(activeOrder.totalAmount).toFixed(2)}</span>
                  </div>
                </div>
              </div>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
