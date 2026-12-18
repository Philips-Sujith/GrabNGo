import { useCallback, useEffect, useState } from 'react';
import {
  AlertTriangle,
  Award,
  CheckCircle2,
  Flame,
  IndianRupee,
  RefreshCw,
  ShoppingBag,
  TrendingUp,
  Utensils,
} from 'lucide-react';
import api from '../../api/client';
import { VegBadge, formatCurrency } from '../../components/StatusBadges';

export default function AdminDashboardPage() {
  const [selectedDate, setSelectedDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchAnalytics = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/admin/dashboard/analytics', {
        params: { date: selectedDate },
      });
      setAnalytics(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load dashboard analytics');
    } finally {
      setLoading(false);
    }
  }, [selectedDate]);

  useEffect(() => {
    fetchAnalytics();
  }, [fetchAnalytics]);

  const maxSlotRevenue = Math.max(
    1,
    ...(analytics?.slotSalesChart?.map((s) => Number(s.revenue || 0)) || [0])
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Daily Sales Dashboard</h1>
          <p className="text-sm text-slate-500">
            Real-time revenue, top-selling dishes, and fulfillment overview based on paid orders.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <input
            type="date"
            value={selectedDate}
            onChange={(e) => setSelectedDate(e.target.value)}
            className="rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm text-slate-700 focus:border-brand-500 focus:outline-none"
          />
          <button
            type="button"
            onClick={fetchAnalytics}
            disabled={loading}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </button>
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {loading && !analytics ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {Array.from({ length: 6 }).map((_, idx) => (
            <div key={idx} className="h-32 animate-pulse rounded-2xl border border-slate-200 bg-white p-5" />
          ))}
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
            <KpiCard
              title="Total Revenue Today"
              value={formatCurrency(analytics?.totalRevenueToday)}
              subtitle="Calculated from successfully paid orders"
              icon={IndianRupee}
              tone="emerald"
            />
            <KpiCard
              title="Highest Selling Dish Today"
              value={analytics?.highestSellingDish?.dishName || 'No sales yet'}
              subtitle={
                analytics?.highestSellingDish
                  ? `${analytics.highestSellingDish.quantitySold} servings sold`
                  : 'Waiting for today’s first paid order'
              }
              icon={Flame}
              tone="brand"
            />
            <KpiCard
              title="Revenue by Top Dish"
              value={formatCurrency(analytics?.highestSellingDish?.revenue || 0)}
              subtitle="Order-time unit price × sold qty"
              icon={Award}
              tone="amber"
            />
            <KpiCard
              title="Total Orders Today"
              value={analytics?.totalOrdersToday ?? 0}
              subtitle={`${analytics?.confirmedPendingOrders ?? 0} awaiting pickup`}
              icon={ShoppingBag}
              tone="blue"
            />
            <KpiCard
              title="Completed Orders"
              value={analytics?.completedOrders ?? 0}
              subtitle="Marked as DELIVERED at counter"
              icon={CheckCircle2}
              tone="emerald"
            />
            <KpiCard
              title="Not Delivered Orders"
              value={analytics?.notDeliveredOrders ?? 0}
              subtitle="Uncollected after slot expiration"
              icon={AlertTriangle}
              tone="rose"
            />
          </div>

          <div className="grid grid-cols-1 gap-6 xl:grid-cols-5">
            <div className="xl:col-span-3 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-slate-900">Slot-wise Order &amp; Revenue Distribution</h2>
                  <p className="text-xs text-slate-500">Orders grouped by 15-minute pickup slots</p>
                </div>
                <TrendingUp className="h-5 w-5 text-brand-500" />
              </div>

              {!analytics?.slotSalesChart?.length ? (
                <div className="flex h-52 flex-col items-center justify-center rounded-xl border border-dashed border-slate-200 bg-slate-50/50 text-center">
                  <Utensils className="h-8 w-8 text-slate-300" />
                  <p className="mt-2 text-sm font-medium text-slate-500">No paid orders recorded for {selectedDate}</p>
                </div>
              ) : (
                <div className="space-y-3">
                  {analytics.slotSalesChart.map((point) => {
                    const widthPct = Math.max(8, Math.round((Number(point.revenue || 0) / maxSlotRevenue) * 100));
                    return (
                      <div key={point.slotLabel} className="space-y-1">
                        <div className="flex items-center justify-between text-xs font-medium">
                          <span className="font-mono text-slate-700">{point.slotLabel}</span>
                          <span className="text-slate-600">
                            {point.orderCount} orders · <strong className="text-slate-900">{formatCurrency(point.revenue)}</strong>
                          </span>
                        </div>
                        <div className="h-3 w-full overflow-hidden rounded-full bg-slate-100">
                          <div
                            className="h-full rounded-full bg-gradient-to-r from-brand-500 to-brand-600 transition-all"
                            style={{ width: `${widthPct}%` }}
                          />
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            <div className="xl:col-span-2 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <h2 className="text-base font-bold text-slate-900">Top Selling Dishes</h2>
              <p className="mb-4 text-xs text-slate-500">Ranked by servings sold on {selectedDate}</p>

              {!analytics?.topDishes?.length ? (
                <div className="flex h-52 items-center justify-center rounded-xl border border-dashed border-slate-200 text-sm text-slate-400">
                  No dish sales yet
                </div>
              ) : (
                <div className="divide-y divide-slate-100">
                  {analytics.topDishes.slice(0, 6).map((d, idx) => (
                    <div key={d.dishId} className="flex items-center justify-between py-3">
                      <div className="flex items-center gap-3 min-w-0">
                        <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-slate-100 text-xs font-bold text-slate-700">
                          #{idx + 1}
                        </span>
                        <div className="min-w-0">
                          <p className="truncate text-sm font-semibold text-slate-900">{d.dishName}</p>
                          <div className="mt-0.5 flex items-center gap-2">
                            <VegBadge category={d.category} showLabel={false} />
                            <span className="text-xs text-slate-500">{d.quantitySold} sold</span>
                          </div>
                        </div>
                      </div>
                      <span className="text-sm font-bold text-slate-900 tabular-nums">
                        {formatCurrency(d.revenue)}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );
}

const TONE_MAP = {
  emerald: 'bg-emerald-50 text-emerald-600',
  brand: 'bg-brand-50 text-brand-600',
  amber: 'bg-amber-50 text-amber-600',
  blue: 'bg-blue-50 text-blue-600',
  rose: 'bg-rose-50 text-rose-600',
};

function KpiCard({ title, value, subtitle, icon: Icon, tone }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm flex items-start justify-between gap-4">
      <div className="min-w-0">
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">{title}</p>
        <p className="mt-2 truncate text-2xl font-extrabold text-slate-900">{value}</p>
        <p className="mt-1 text-xs text-slate-500">{subtitle}</p>
      </div>
      <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${TONE_MAP[tone] || ''}`}>
        <Icon className="h-5 w-5" />
      </div>
    </div>
  );
}
