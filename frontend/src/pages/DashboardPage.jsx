import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Calendar,
  Clock,
  MessageSquarePlus,
  RefreshCw,
  Send,
  ShoppingBag,
  UtensilsCrossed,
} from 'lucide-react';
import { studentApi } from '../api/client';
import { useCart } from '../context/CartContext';
import OrderTracker from '../components/OrderTracker';

const SUGGESTION_CATEGORIES = [
  { value: 'FOOD_QUALITY', label: 'Food Quality' },
  { value: 'NEW_DISHES', label: 'New Dishes' },
  { value: 'PRICING', label: 'Pricing' },
  { value: 'CANTEEN_SERVICES', label: 'Canteen Services' },
  { value: 'GENERAL_GRIEVANCES', label: 'General Grievances' },
];

export default function DashboardPage() {
  const { items, totalAmount, itemCount } = useCart();
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const [suggestionCat, setSuggestionCat] = useState('FOOD_QUALITY');
  const [suggestionMsg, setSuggestionMsg] = useState('');
  const [submittingSuggestion, setSubmittingSuggestion] = useState(false);
  const [suggestionFeedback, setSuggestionFeedback] = useState('');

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

  const handleSuggestionSubmit = async (e) => {
    e.preventDefault();
    if (!suggestionMsg.trim()) return;
    setSubmittingSuggestion(true);
    setSuggestionFeedback('');
    try {
      const created = await studentApi.createSuggestion({
        category: suggestionCat,
        message: suggestionMsg.trim(),
      });
      setSuggestionMsg('');
      setSuggestionFeedback('Thank you! Your feedback has been submitted.');
      setDashboard((prev) =>
        prev
          ? {
              ...prev,
              recentSuggestions: [created, ...(prev.recentSuggestions || [])].slice(0, 5),
            }
          : prev
      );
    } catch (err) {
      setSuggestionFeedback(err.message || 'Failed to submit suggestion.');
    } finally {
      setSubmittingSuggestion(false);
    }
  };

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
        {/* Left-side section: Cart Summary */}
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
        <div className="lg:col-span-2 space-y-6">
          <section className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6">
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
              <div className="py-10 text-center space-y-3 bg-slate-50 rounded-2xl border border-dashed border-slate-200">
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
                      <span>
                        Total ({activeOrder.paymentStatus})
                      </span>
                      <span>₹{Number(activeOrder.totalAmount).toFixed(2)}</span>
                    </div>
                  </div>
                </div>
              </div>
            )}
          </section>

          {/* Suggestion / Grievance Box */}
          <section className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6">
            <div className="flex items-center gap-2 mb-4">
              <MessageSquarePlus className="w-5 h-5 text-orange-600" />
              <div>
                <h2 className="text-lg font-bold text-slate-900">Suggestion &amp; Grievance Box</h2>
                <p className="text-xs text-slate-500">
                  Share feedback on food quality, new dishes, pricing, or canteen services
                </p>
              </div>
            </div>

            <form onSubmit={handleSuggestionSubmit} className="space-y-3">
              <div className="flex flex-wrap gap-2">
                {SUGGESTION_CATEGORIES.map((cat) => (
                  <button
                    key={cat.value}
                    type="button"
                    onClick={() => setSuggestionCat(cat.value)}
                    className={`px-3 py-1.5 rounded-full text-xs font-semibold transition-colors cursor-pointer ${
                      suggestionCat === cat.value
                        ? 'bg-slate-900 text-white'
                        : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                    }`}
                  >
                    {cat.label}
                  </button>
                ))}
              </div>

              <textarea
                rows={3}
                required
                value={suggestionMsg}
                onChange={(e) => setSuggestionMsg(e.target.value)}
                placeholder="Write your suggestion or grievance here..."
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-orange-500"
              />

              <div className="flex items-center justify-between gap-3">
                <span className="text-xs text-emerald-700 font-medium">{suggestionFeedback}</span>
                <button
                  type="submit"
                  disabled={submittingSuggestion}
                  className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold transition-colors cursor-pointer disabled:opacity-60"
                >
                  <Send className="w-4 h-4" />
                  {submittingSuggestion ? 'Sending...' : 'Submit Feedback'}
                </button>
              </div>
            </form>

            {dashboard?.recentSuggestions?.length > 0 && (
              <div className="mt-5 pt-4 border-t border-slate-100">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2">
                  Your Recent Submissions
                </h3>
                <ul className="space-y-2">
                  {dashboard.recentSuggestions.map((s) => (
                    <li
                      key={s.id}
                      className="text-xs bg-slate-50 rounded-xl px-3 py-2 border border-slate-100 flex items-center justify-between gap-2"
                    >
                      <span className="text-slate-700 truncate">{s.message}</span>
                      <span className="shrink-0 font-semibold text-slate-500">
                        {s.category.replace('_', ' ')}
                      </span>
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  );
}
