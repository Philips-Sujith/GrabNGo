import React, { useCallback, useEffect, useState } from 'react';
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
import api from '../api/client';
import { VegBadge, formatCurrency } from '../components/StatusBadges';

export default function DashboardPage() {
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
      {/* Header */}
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
          {/* 6 Main KPI Cards */}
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
              value={formatCurrency(analytics?.highestSellingDish?.totalRevenue || 0)}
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

          {/* Spotlight + Chart */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
            {/* Highest Selling Dish Spotlight */}
            <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="mb-4 flex items-center justify-between">
                <h2 className="text-base font-semibold text-slate-900">Top Dish Spotlight</h2>
                <span className="rounded-full bg-brand-50 px-2.5 py-1 text-xs font-semibold text-brand-700">
                  #1 Best Seller
                </span>
              </div>

              {analytics?.highestSellingDish ? (
                <div className="space-y-4">
                  <div className="overflow-hidden rounded-xl border border-slate-100 bg-slate-100 aspect-video flex items-center justify-center">
                    {analytics.highestSellingDish.imageUrl ? (
                      <img
                        src={analytics.highestSellingDish.imageUrl}
                        alt={analytics.highestSellingDish.dishName}
                        className="h-full w-full object-cover"
                      />
                    ) : (
                      <Utensils className="h-12 w-12 text-slate-300" />
                    )}
                  </div>
                  <div>
                    <div className="flex items-center justify-between gap-2">
                      <h3 className="text-lg font-bold text-slate-900">
                        {analytics.highestSellingDish.dishName}
                      </h3>
                      <VegBadge category={analytics.highestSellingDish.category} />
                    </div>
                    <div className="mt-4 grid grid-cols-2 gap-3">
                      <div className="rounded-xl bg-slate-50 p-3 border border-slate-100">
                        <div className="text-xs text-slate-500">Quantity Sold</div>
                        <div className="mt-1 text-xl font-bold text-slate-900 tabular-nums">
                          {analytics.highestSellingDish.quantitySold}
                        </div>
                      </div>
                      <div className="rounded-xl bg-emerald-50 p-3 border border-emerald-100">
                        <div className="text-xs text-emerald-700">Dish Revenue</div>
                        <div className="mt-1 text-xl font-bold text-emerald-800 tabular-nums">
                          {formatCurrency(analytics.highestSellingDish.totalRevenue)}
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              ) : (
                <div className="flex flex-col items-center justify-center py-12 text-center">
                  <Utensils className="h-10 w-10 text-slate-300 mb-3" />
                  <p className="text-sm font-medium text-slate-600">No dish sales recorded</p>
                  <p className="mt-1 text-xs text-slate-400">
                    Paid orders for {selectedDate} will automatically populate the top seller here.
                  </p>
                </div>
              )}
            </div>

            {/* Slot Sales Visualization */}
            <div className="lg:col-span-2 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="mb-4 flex items-center justify-between">
                <div>
                  <h2 className="text-base font-semibold text-slate-900">Slot-Wise Sales Distribution</h2>
                  <p className="text-xs text-slate-500">Paid order revenue across pickup windows</p>
                </div>
                <TrendingUp className="h-5 w-5 text-brand-600" />
              </div>

              {analytics?.slotSalesChart?.length > 0 ? (
                <div className="space-y-3.5 mt-2">
                  {analytics.slotSalesChart.map((point) => {
                    const pct = Math.max(6, Math.round((Number(point.revenue) / maxSlotRevenue) * 100));
                    return (
                      <div key={point.slotLabel} className="space-y-1.5">
                        <div className="flex items-center justify-between text-xs">
                          <span className="font-semibold text-slate-700">{point.slotLabel}</span>
                          <span className="text-slate-500 tabular-nums">
                            {point.ordersCount} {point.ordersCount === 1 ? 'order' : 'orders'} ·{' '}
                            <strong className="text-slate-900">{formatCurrency(point.revenue)}</strong>
                          </span>
                        </div>
                        <div className="h-3 w-full overflow-hidden rounded-full bg-slate-100">
                          <div
                            className="h-full rounded-full bg-gradient-to-r from-brand-500 to-brand-600 transition-all"
                            style={{ width: `${pct}%` }}
                          />
                        </div>
                      </div>
                    );
                  })}
                </div>
              ) : (
                <div className="flex flex-col items-center justify-center py-16 text-center">
                  <TrendingUp className="h-10 w-10 text-slate-300 mb-3" />
                  <p className="text-sm font-medium text-slate-600">No sales chart data for {selectedDate}</p>
                  <p className="mt-1 text-xs text-slate-400">
                    Once students complete payments for time slots, sales bars appear here.
                  </p>
                </div>
              )}
            </div>
          </div>

          {/* Dish-by-dish Revenue Breakdown */}
          <div className="rounded-2xl border border-slate-200 bg-white shadow-sm overflow-hidden">
            <div className="border-b border-slate-100 px-6 py-4">
              <h2 className="text-base font-semibold text-slate-900">Dish Sales Breakdown</h2>
              <p className="text-xs text-slate-500">
                Historical order-time unit prices preserved even if current menu prices are edited.
              </p>
            </div>
            {analytics?.topDishes?.length > 0 ? (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
                    <tr>
                      <th className="px-6 py-3">Dish</th>
                      <th className="px-6 py-3">Category</th>
                      <th className="px-6 py-3 text-right">Quantity Sold</th>
                      <th className="px-6 py-3 text-right">Revenue Generated</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {analytics.topDishes.map((dish) => (
                      <tr key={dish.dishId} className="hover:bg-slate-50/70">
                        <td className="px-6 py-3.5 font-medium text-slate-900">{dish.dishName}</td>
                        <td className="px-6 py-3.5">
                          <VegBadge category={dish.category} />
                        </td>
                        <td className="px-6 py-3.5 text-right font-semibold text-slate-800 tabular-nums">
                          {dish.quantitySold}
                        </td>
                        <td className="px-6 py-3.5 text-right font-semibold text-emerald-700 tabular-nums">
                          {formatCurrency(dish.totalRevenue)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="p-8 text-center text-sm text-slate-500">
                No dish-level revenue recorded for {selectedDate}.
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}

const TONE_MAP = {
  brand: 'bg-brand-50 text-brand-600',
  emerald: 'bg-emerald-50 text-emerald-600',
  amber: 'bg-amber-50 text-amber-600',
  blue: 'bg-blue-50 text-blue-600',
  rose: 'bg-rose-50 text-rose-600',
};

function KpiCard({ title, value, subtitle, icon: Icon, tone = 'brand' }) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">{title}</p>
          <p className="mt-2 truncate text-2xl font-bold text-slate-900 tabular-nums">{value}</p>
          <p className="mt-1 text-xs text-slate-500">{subtitle}</p>
        </div>
        <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${TONE_MAP[tone]}`}>
          <Icon className="h-5 w-5" />
        </div>
      </div>
    </div>
  );
}
