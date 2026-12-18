import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Clock,
  ShieldCheck,
  Sparkles,
  Store,
  UserCheck,
  UtensilsCrossed,
} from 'lucide-react';
import { publicApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { AvailabilityBadge, VegBadge } from '../components/VegBadge';

export default function LandingPage() {
  const { isAuthenticated, role } = useAuth();
  const [menuPreview, setMenuPreview] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    publicApi
      .getMenu()
      .then((data) => setMenuPreview((data || []).slice(0, 6)))
      .catch(() => setMenuPreview([]))
      .finally(() => setLoading(false));
  }, []);

  const primaryCtaTo = isAuthenticated
    ? role === 'ADMIN'
      ? '/admin/dashboard'
      : '/dashboard'
    : '/login';

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      {/* Top Bar */}
      <header className="sticky top-0 z-30 bg-white/95 backdrop-blur border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-orange-600 text-white flex items-center justify-center font-bold shadow-sm">
              G
            </div>
            <span className="font-bold text-slate-900 text-lg tracking-tight">GrabNGo</span>
          </div>

          <div className="flex items-center gap-2.5">
            <Link
              to="/admin/login"
              className="hidden sm:inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100"
            >
              <Store className="w-3.5 h-3.5" />
              Admin Portal
            </Link>
            {isAuthenticated ? (
              <Link
                to={primaryCtaTo}
                className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold shadow-sm"
              >
                Go to {role === 'ADMIN' ? 'Admin Console' : 'Dashboard'}
                <ArrowRight className="w-4 h-4" />
              </Link>
            ) : (
              <>
                <Link
                  to="/login"
                  className="px-3.5 py-2 rounded-xl text-sm font-semibold text-slate-700 hover:bg-slate-100"
                >
                  Student Login
                </Link>
                <Link
                  to="/register"
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold shadow-sm"
                >
                  Register
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="bg-gradient-to-br from-orange-50 via-white to-amber-50 border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 sm:py-20 grid lg:grid-cols-12 gap-10 items-center">
          <div className="lg:col-span-7 space-y-5">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-orange-100 text-orange-800 text-xs font-bold uppercase tracking-wider">
              <Sparkles className="w-3.5 h-3.5" />
              University Canteen Pre-Order &amp; Queue System
            </span>
            <h1 className="text-4xl sm:text-5xl font-extrabold text-slate-900 tracking-tight leading-tight">
              Skip the canteen queue. Order ahead &amp; pick up in your slot.
            </h1>
            <p className="text-base sm:text-lg text-slate-600 max-w-2xl">
              Browse live daily dishes, reserve a 15-minute pickup window, pay securely via Razorpay, and track your token from kitchen confirmation to counter pickup.
            </p>
            <div className="flex flex-wrap items-center gap-3 pt-2">
              <Link
                to={primaryCtaTo}
                className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl bg-orange-600 hover:bg-orange-700 text-white font-semibold shadow-md shadow-orange-200 transition-colors"
              >
                {isAuthenticated ? 'Open Portal' : 'Order as Student'}
                <ArrowRight className="w-4 h-4" />
              </Link>
              {!isAuthenticated && (
                <Link
                  to="/register"
                  className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 text-slate-800 font-semibold"
                >
                  Create Student Account
                </Link>
              )}
              <Link
                to="/admin/login"
                className="inline-flex items-center gap-2 px-5 py-3.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-semibold"
              >
                <Store className="w-4 h-4" />
                Canteen Admin
              </Link>
            </div>
          </div>

          <div className="lg:col-span-5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-1 gap-4">
            <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex items-start gap-3.5">
              <div className="p-2.5 rounded-xl bg-orange-50 text-orange-600">
                <Clock className="w-5 h-5" />
              </div>
              <div>
                <h3 className="font-bold text-slate-900 text-sm">15-Minute Pickup Slots</h3>
                <p className="text-xs text-slate-500 mt-1">
                  Capacity-capped slots (50 orders max) prevent counter crowding during peak breaks.
                </p>
              </div>
            </div>
            <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex items-start gap-3.5">
              <div className="p-2.5 rounded-xl bg-emerald-50 text-emerald-600">
                <ShieldCheck className="w-5 h-5" />
              </div>
              <div>
                <h3 className="font-bold text-slate-900 text-sm">Verified Online Payments</h3>
                <p className="text-xs text-slate-500 mt-1">
                  Razorpay Test Mode checkout with server-side HMAC signature verification &amp; instant tokens.
                </p>
              </div>
            </div>
            <div className="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm flex items-start gap-3.5">
              <div className="p-2.5 rounded-xl bg-blue-50 text-blue-600">
                <UserCheck className="w-5 h-5" />
              </div>
              <div>
                <h3 className="font-bold text-slate-900 text-sm">Live Menu &amp; Dish Polls</h3>
                <p className="text-xs text-slate-500 mt-1">
                  Real-time kitchen availability updates and student voting for upcoming specials.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Live Menu Preview */}
      <section className="max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-12 flex-1">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
          <div>
            <h2 className="text-2xl font-bold text-slate-900 flex items-center gap-2">
              <UtensilsCrossed className="w-5 h-5 text-orange-600" />
              Today&apos;s Canteen Menu Preview
            </h2>
            <p className="text-sm text-slate-500">Live availability synced directly from the kitchen</p>
          </div>
          <Link
            to={isAuthenticated && role === 'STUDENT' ? '/menu' : '/login'}
            className="text-sm font-semibold text-orange-600 hover:text-orange-700 inline-flex items-center gap-1"
          >
            Full Menu &amp; Ordering <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {[1, 2, 3].map((n) => (
              <div key={n} className="h-64 bg-white rounded-2xl border border-slate-200 animate-pulse" />
            ))}
          </div>
        ) : menuPreview.length === 0 ? (
          <div className="bg-white rounded-2xl border border-slate-200 p-8 text-center text-sm text-slate-500">
            Menu items will appear here once the canteen opens today&apos;s menu.
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {menuPreview.map((dish) => (
              <div
                key={dish.id}
                className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden flex flex-col"
              >
                <div className="relative h-40 bg-slate-100">
                  {dish.imageUrl ? (
                    <img src={dish.imageUrl} alt={dish.dishName} className="w-full h-full object-cover" />
                  ) : (
                    <div className="w-full h-full flex items-center justify-center text-slate-400 text-xs">
                      No Image
                    </div>
                  )}
                  <div className="absolute top-3 left-3 bg-white/95 p-1 rounded-lg shadow-sm">
                    <VegBadge category={dish.category} />
                  </div>
                  <div className="absolute top-3 right-3">
                    <AvailabilityBadge
                      availability={dish.availabilityStatus}
                      remainingQuantity={dish.remainingQuantity}
                    />
                  </div>
                </div>
                <div className="p-4 flex-1 flex flex-col justify-between">
                  <div>
                    <div className="flex items-start justify-between gap-2">
                      <h3 className="font-bold text-slate-900">{dish.dishName}</h3>
                      <span className="font-extrabold text-slate-900">₹{Number(dish.price).toFixed(2)}</span>
                    </div>
                    {dish.description && (
                      <p className="text-xs text-slate-500 mt-1 line-clamp-2">{dish.description}</p>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
