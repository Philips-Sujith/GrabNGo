import React from 'react';
import { Link } from 'react-router-dom';
import { UtensilsCrossed, UserCheck, ShieldCheck, Clock, ArrowRight, Sparkles } from 'lucide-react';

export default function HomePage() {
  return (
    <div className="min-h-screen bg-gradient-to-br from-orange-50 via-white to-slate-50 flex flex-col">
      <header className="border-b border-slate-200/80 bg-white/90 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-orange-600 text-white shadow-sm">
              <UtensilsCrossed className="h-5 w-5" />
            </div>
            <div>
              <span className="text-lg font-bold tracking-tight text-slate-900">GrabNGo</span>
              <span className="hidden sm:inline-block ml-2 text-xs font-medium text-orange-700 bg-orange-50 px-2 py-0.5 rounded-full">
                University Canteen
              </span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Link
              to="/login"
              className="rounded-xl px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100 transition-colors"
            >
              Student Login
            </Link>
            <Link
              to="/admin/login"
              className="inline-flex items-center gap-1.5 rounded-xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 transition-colors"
            >
              <ShieldCheck className="h-4 w-4" />
              Admin Portal
            </Link>
          </div>
        </div>
      </header>

      <main className="mx-auto flex w-full max-w-6xl flex-1 flex-col justify-center px-4 py-12 sm:px-6">
        <div className="grid gap-10 lg:grid-cols-2 lg:items-center">
          <div className="space-y-6">
            <div className="inline-flex items-center gap-2 rounded-full border border-orange-200 bg-orange-50 px-3.5 py-1 text-xs font-semibold text-orange-700">
              <Sparkles className="h-3.5 w-3.5" />
              Canteen Pre-Order &amp; Queue Management
            </div>
            <h1 className="text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl">
              Skip the canteen queue. Pre-order your meal in seconds.
            </h1>
            <p className="text-base text-slate-600 leading-relaxed">
              Browse today&apos;s live canteen menu, reserve a 15-minute pickup slot, pay securely
              with Razorpay, track your order token in real time, and reorder your favorites anytime.
            </p>
            <div className="flex flex-wrap items-center gap-3 pt-2">
              <Link
                to="/login"
                className="inline-flex items-center gap-2 rounded-xl bg-orange-600 px-5 py-3 text-sm font-semibold text-white shadow-sm hover:bg-orange-700 transition-colors"
              >
                <UserCheck className="h-4 w-4" />
                Student Sign In
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link
                to="/register"
                className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-5 py-3 text-sm font-semibold text-slate-700 shadow-sm hover:bg-slate-50 transition-colors"
              >
                Register Student Account
              </Link>
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <Clock className="h-6 w-6 text-orange-600 mb-3" />
              <h2 className="font-bold text-slate-900">15-Minute Pickup Slots</h2>
              <p className="mt-1 text-sm text-slate-600">
                Real-time slot capacity enforcement with instant 8-digit pickup tokens.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <UtensilsCrossed className="h-6 w-6 text-emerald-600 mb-3" />
              <h2 className="font-bold text-slate-900">Live Menu &amp; Voting</h2>
              <p className="mt-1 text-sm text-slate-600">
                Filter Veg/Non-Veg dishes, check live availability, and vote on new dishes.
              </p>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:col-span-2">
              <ShieldCheck className="h-6 w-6 text-slate-800 mb-2" />
              <h2 className="font-bold text-slate-900">Unified Operations</h2>
              <p className="mt-1 text-sm text-slate-600">
                Seamless synchronization between Student ordering, Razorpay payments, and Admin counter delivery.
              </p>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
