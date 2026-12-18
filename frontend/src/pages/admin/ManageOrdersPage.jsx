import React, { useCallback, useEffect, useState } from 'react';
import {
  CheckCircle2,
  Clock,
  Eye,
  Search,
  Settings2,
  ShieldCheck,
  SlidersHorizontal,
  XCircle,
} from 'lucide-react';
import api from '../../api/client';
import { ConfirmModal, Modal } from '../../components/Modal';
import {
  OrderStatusBadge,
  PaymentStatusBadge,
  VegBadge,
  formatCurrency,
  formatDateTime,
} from '../../components/StatusBadges';

const TABS = [
  { id: 'current', label: 'Current Slot' },
  { id: 'previous', label: 'Previous Slots' },
  { id: 'upcoming', label: 'Upcoming Slots' },
];

export default function ManageOrdersPage() {
  const [activeTab, setActiveTab] = useState('current');
  const [ordersPage, setOrdersPage] = useState({ content: [], page: 0, totalElements: 0, totalPages: 0 });
  const [slots, setSlots] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Delivery verification search
  const [verifyQuery, setVerifyQuery] = useState('');
  const [verifyResults, setVerifyResults] = useState(null);
  const [verifying, setVerifying] = useState(false);

  // Modals
  const [inspectOrder, setInspectOrder] = useState(null);
  const [cancelTarget, setCancelTarget] = useState(null);
  const [cancelReason, setCancelReason] = useState('');
  const [deliverTarget, setDeliverTarget] = useState(null);
  const [actionLoading, setActionLoading] = useState(false);

  // Slot Orders inspection + Slot Config
  const [selectedSlot, setSelectedSlot] = useState(null);
  const [slotOrders, setSlotOrders] = useState([]);
  const [configOpen, setConfigOpen] = useState(false);
  const [slotConfig, setSlotConfig] = useState({
    openingTime: '09:00',
    closingTime: '18:00',
    slotDurationMinutes: 15,
    maxSlotCapacity: 50,
  });

  const loadData = useCallback(
    async (page = 0) => {
      setLoading(true);
      setError('');
      try {
        const [ordersRes, slotsRes] = await Promise.all([
          api.get(`/admin/orders/${activeTab}`, { params: { page, size: 20 } }),
          api.get('/admin/slots'),
        ]);
        setOrdersPage(ordersRes.data);
        setSlots(slotsRes.data);
      } catch (err) {
        setError(err.response?.data?.message || 'Failed to load orders and time slots');
      } finally {
        setLoading(false);
      }
    },
    [activeTab]
  );

  useEffect(() => {
    loadData(0);
  }, [loadData]);

  const handleVerifySearch = async (e) => {
    e.preventDefault();
    if (!verifyQuery.trim()) {
      setVerifyResults(null);
      return;
    }
    setVerifying(true);
    try {
      const { data } = await api.get('/admin/orders/search', { params: { q: verifyQuery.trim() } });
      setVerifyResults(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Search failed');
    } finally {
      setVerifying(false);
    }
  };

  const handleMarkDelivered = async (order) => {
    setActionLoading(true);
    try {
      const { data } = await api.patch(`/admin/orders/${order.id}/deliver`);
      setDeliverTarget(null);
      if (inspectOrder?.id === order.id) setInspectOrder(data);
      if (verifyResults) {
        setVerifyResults((prev) => prev.map((o) => (o.id === data.id ? data : o)));
      }
      await loadData(ordersPage.page);
    } catch (err) {
      setError(err.response?.data?.message || 'Could not mark order as delivered');
    } finally {
      setActionLoading(false);
    }
  };

  const handleCancelOrder = async () => {
    if (!cancelTarget) return;
    setActionLoading(true);
    try {
      const { data } = await api.patch(`/admin/orders/${cancelTarget.id}/cancel`, {
        reason: cancelReason.trim(),
      });
      setCancelTarget(null);
      setCancelReason('');
      if (inspectOrder?.id === data.id) setInspectOrder(data);
      await loadData(ordersPage.page);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to cancel order');
    } finally {
      setActionLoading(false);
    }
  };

  const openSlotOrders = async (slot) => {
    setSelectedSlot(slot);
    try {
      const { data } = await api.get(`/admin/slots/${slot.id}/orders`);
      setSlotOrders(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load slot orders');
    }
  };

  const openConfigModal = async () => {
    try {
      const { data } = await api.get('/admin/slots/config');
      setSlotConfig({
        openingTime: (data.openingTime || '09:00:00').slice(0, 5),
        closingTime: (data.closingTime || '18:00:00').slice(0, 5),
        slotDurationMinutes: data.slotDurationMinutes || 15,
        maxSlotCapacity: data.maxSlotCapacity || 50,
      });
      setConfigOpen(true);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load slot config');
    }
  };

  const saveSlotConfig = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    try {
      await api.put('/admin/slots/config', slotConfig);
      setConfigOpen(false);
      await loadData(0);
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid slot configuration');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Manage Orders &amp; Queue Slots</h1>
          <p className="text-sm text-slate-500">
            Verify counter pickups, monitor 15-minute slot capacity, and manage upcoming orders.
          </p>
        </div>
        <button
          type="button"
          onClick={openConfigModal}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          <Settings2 className="h-4 w-4" />
          <span>Slot Settings</span>
        </button>
      </div>

      {/* Counter Delivery Verification Panel */}
      <div className="rounded-2xl border border-brand-200 bg-gradient-to-r from-brand-50/80 to-white p-5 shadow-sm">
        <div className="flex items-center gap-2 text-sm font-bold text-slate-900 mb-3">
          <ShieldCheck className="h-5 w-5 text-brand-600" />
          <span>Counter Delivery Verification</span>
        </div>
        <form onSubmit={handleVerifySearch} className="flex flex-col gap-2.5 sm:flex-row">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={verifyQuery}
              onChange={(e) => setVerifyQuery(e.target.value)}
              placeholder="Search by Order Token ID (e.g. 18120001) or Student Registration No (e.g. 22BCE1001)..."
              className="w-full rounded-xl border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-sm focus:border-brand-500 focus:outline-none"
            />
          </div>
          <button
            type="submit"
            disabled={verifying}
            className="rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
          >
            {verifying ? 'Searching...' : 'Verify Order'}
          </button>
          {verifyResults !== null && (
            <button
              type="button"
              onClick={() => {
                setVerifyQuery('');
                setVerifyResults(null);
              }}
              className="rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-50"
            >
              Clear
            </button>
          )}
        </form>

        {verifyResults !== null && (
          <div className="mt-4 space-y-3">
            {verifyResults.length === 0 ? (
              <div className="rounded-xl border border-slate-200 bg-white p-4 text-sm text-slate-500">
                No matching orders found for “{verifyQuery}”.
              </div>
            ) : (
              verifyResults.map((order) => (
                <div
                  key={order.id}
                  className="flex flex-col gap-4 rounded-xl border border-slate-200 bg-white p-4 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-sm font-bold text-slate-900">{order.orderTokenId}</span>
                      <OrderStatusBadge status={order.adminStatus} />
                      <PaymentStatusBadge status={order.paymentStatus} />
                    </div>
                    <div className="text-sm text-slate-700">
                      <strong>{order.studentName}</strong> ({order.studentRegistrationNumber}) · Slot:{' '}
                      <span className="font-medium">{order.slotLabel}</span>
                    </div>
                    <div className="text-xs text-slate-500">
                      {order.items.map((it) => `${it.dishName} × ${it.quantity}`).join(', ')} ·{' '}
                      <strong className="text-slate-800">{formatCurrency(order.totalAmount)}</strong>
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setInspectOrder(order)}
                      className="rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                    >
                      Inspect
                    </button>
                    {order.adminStatus === 'CONFIRMED' && order.paymentStatus === 'PAID' && (
                      <button
                        type="button"
                        onClick={() => setDeliverTarget(order)}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700"
                      >
                        <CheckCircle2 className="h-4 w-4" />
                        <span>Mark as Delivered</span>
                      </button>
                    )}
                  </div>
                </div>
              ))
            )}
          </div>
        )}
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {/* Time Slot Capacity Strip */}
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="mb-3 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <SlidersHorizontal className="h-4 w-4 text-brand-600" />
            <h2 className="text-sm font-bold text-slate-900">Today’s Time Slots Queue Capacity</h2>
          </div>
          <span className="text-xs text-slate-500">Click any slot to view enrolled orders</span>
        </div>

        <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
          {slots.map((slot) => {
            const pct = Math.min(100, Math.round((slot.enrolledCount / Math.max(1, slot.maxCapacity)) * 100));
            const isFull = slot.slotStatus === 'FULL';
            const isCurrent = slot.currentSlot;
            return (
              <button
                key={slot.id}
                type="button"
                onClick={() => openSlotOrders(slot)}
                className={`rounded-xl border p-3 text-left transition-all hover:shadow-sm ${
                  isCurrent
                    ? 'border-brand-500 bg-brand-50/50 ring-1 ring-brand-500/30'
                    : slot.slotStatus === 'EXPIRED'
                    ? 'border-slate-200 bg-slate-50/70 opacity-75'
                    : 'border-slate-200 bg-white hover:border-slate-300'
                }`}
              >
                <div className="flex items-center justify-between gap-1">
                  <span className="text-[11px] font-bold text-slate-800 truncate">{slot.label}</span>
                  {isFull && (
                    <span className="rounded bg-rose-100 px-1.5 py-0.5 text-[10px] font-bold text-rose-700">
                      FULL
                    </span>
                  )}
                  {isCurrent && !isFull && (
                    <span className="rounded bg-brand-100 px-1.5 py-0.5 text-[10px] font-bold text-brand-700">
                      NOW
                    </span>
                  )}
                </div>
                <div className="mt-2 flex items-center justify-between text-xs tabular-nums">
                  <span className="font-semibold text-slate-900">
                    {slot.enrolledCount}/{slot.maxCapacity}
                  </span>
                  <span className="text-[11px] text-slate-500">{slot.remainingCapacity} left</span>
                </div>
                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-100">
                  <div
                    className={`h-full rounded-full ${
                      isFull ? 'bg-rose-500' : pct > 75 ? 'bg-amber-500' : 'bg-emerald-500'
                    }`}
                    style={{ width: `${pct}%` }}
                  />
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Three Order Tabs */}
      <div className="rounded-2xl border border-slate-200 bg-white shadow-sm overflow-hidden">
        <div className="flex items-center justify-between border-b border-slate-200 px-4 sm:px-6">
          <div className="flex gap-1">
            {TABS.map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setActiveTab(tab.id)}
                className={`border-b-2 px-4 py-3.5 text-sm font-semibold transition-colors ${
                  activeTab === tab.id
                    ? 'border-brand-600 text-brand-600'
                    : 'border-transparent text-slate-500 hover:text-slate-800'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
          <span className="text-xs font-medium text-slate-500 hidden sm:inline">
            {ordersPage.totalElements} orders
          </span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-sm text-slate-500">Loading orders...</div>
        ) : ordersPage.content.length === 0 ? (
          <div className="p-12 text-center">
            <Clock className="mx-auto h-10 w-10 text-slate-300" />
            <h3 className="mt-3 text-base font-semibold text-slate-900">No orders in this tab</h3>
            <p className="mt-1 text-sm text-slate-500">
              {activeTab === 'current'
                ? 'There are no orders assigned to the active 15-minute slot right now.'
                : activeTab === 'previous'
                ? 'No expired slot orders have been recorded yet.'
                : 'No confirmed orders are queued for upcoming time slots.'}
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-5 py-3">Order Token</th>
                  <th className="px-5 py-3">Student</th>
                  <th className="px-5 py-3">Ordered Items</th>
                  <th className="px-5 py-3">Slot Time</th>
                  <th className="px-5 py-3 text-right">Total</th>
                  <th className="px-5 py-3">Payment</th>
                  <th className="px-5 py-3">Delivery Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {ordersPage.content.map((order) => (
                  <tr key={order.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-3.5 font-mono text-xs font-bold text-slate-900">
                      {order.orderTokenId}
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="font-medium text-slate-900">{order.studentName}</div>
                      <div className="text-xs font-mono text-slate-500">{order.studentRegistrationNumber}</div>
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="space-y-0.5 text-xs text-slate-700">
                        {order.items.map((item) => (
                          <div key={item.id}>
                            {item.dishName} × <strong>{item.quantity}</strong>
                          </div>
                        ))}
                      </div>
                    </td>
                    <td className="px-5 py-3.5 text-xs text-slate-600 whitespace-nowrap">
                      <div>{order.slotLabel}</div>
                      <div className="text-[11px] text-slate-400">{order.orderDate}</div>
                    </td>
                    <td className="px-5 py-3.5 text-right font-semibold text-slate-900 tabular-nums">
                      {formatCurrency(order.totalAmount)}
                    </td>
                    <td className="px-5 py-3.5">
                      <PaymentStatusBadge status={order.paymentStatus} />
                    </td>
                    <td className="px-5 py-3.5">
                      <OrderStatusBadge status={order.adminStatus} />
                    </td>
                    <td className="px-5 py-3.5 text-right whitespace-nowrap">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => setInspectOrder(order)}
                          title="Inspect Details"
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                        {order.adminStatus === 'CONFIRMED' && order.paymentStatus === 'PAID' && (
                          <button
                            type="button"
                            onClick={() => setDeliverTarget(order)}
                            title="Mark as Delivered"
                            className="rounded-lg bg-emerald-600 p-1.5 text-white hover:bg-emerald-700"
                          >
                            <CheckCircle2 className="h-4 w-4" />
                          </button>
                        )}
                        {order.adminStatus !== 'DELIVERED' && order.adminStatus !== 'CANCELLED' && (
                          <button
                            type="button"
                            onClick={() => setCancelTarget(order)}
                            title="Cancel Order"
                            className="rounded-lg border border-rose-200 p-1.5 text-rose-600 hover:bg-rose-50"
                          >
                            <XCircle className="h-4 w-4" />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {ordersPage.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-slate-100 px-6 py-3 text-xs text-slate-600">
            <span>
              Page {ordersPage.page + 1} of {ordersPage.totalPages}
            </span>
            <div className="flex gap-2">
              <button
                type="button"
                disabled={ordersPage.page === 0}
                onClick={() => loadData(ordersPage.page - 1)}
                className="rounded-lg border border-slate-200 px-3 py-1.5 disabled:opacity-40"
              >
                Previous
              </button>
              <button
                type="button"
                disabled={ordersPage.last}
                onClick={() => loadData(ordersPage.page + 1)}
                className="rounded-lg border border-slate-200 px-3 py-1.5 disabled:opacity-40"
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Inspect Order Modal */}
      <Modal
        open={Boolean(inspectOrder)}
        onClose={() => setInspectOrder(null)}
        title={`Order Token ${inspectOrder?.orderTokenId || ''}`}
        subtitle={`Placed at ${formatDateTime(inspectOrder?.createdAt)}`}
        maxWidth="max-w-xl"
      >
        {inspectOrder && (
          <div className="space-y-4">
            <div className="grid grid-cols-2 gap-3 rounded-xl bg-slate-50 p-4 text-xs border border-slate-100">
              <div>
                <span className="text-slate-500">Student Name</span>
                <div className="mt-0.5 font-semibold text-slate-900">{inspectOrder.studentName}</div>
              </div>
              <div>
                <span className="text-slate-500">Registration No.</span>
                <div className="mt-0.5 font-mono font-semibold text-slate-900">
                  {inspectOrder.studentRegistrationNumber}
                </div>
              </div>
              <div>
                <span className="text-slate-500">Pickup Slot</span>
                <div className="mt-0.5 font-semibold text-slate-900">
                  {inspectOrder.orderDate} · {inspectOrder.slotLabel}
                </div>
              </div>
              <div>
                <span className="text-slate-500">Razorpay Payment ID</span>
                <div className="mt-0.5 font-mono text-slate-800">
                  {inspectOrder.razorpayPaymentId || 'Not available'}
                </div>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <span className="text-xs text-slate-500">Admin Status:</span>
              <OrderStatusBadge status={inspectOrder.adminStatus} />
              <span className="text-xs text-slate-500 ml-2">Student Portal Status:</span>
              <OrderStatusBadge status={inspectOrder.studentStatus} />
              <span className="text-xs text-slate-500 ml-2">Payment:</span>
              <PaymentStatusBadge status={inspectOrder.paymentStatus} />
            </div>

            {inspectOrder.deliveredAt && (
              <div className="rounded-xl bg-emerald-50 border border-emerald-200 px-3.5 py-2.5 text-xs text-emerald-800">
                Delivered at: <strong>{formatDateTime(inspectOrder.deliveredAt)}</strong>
              </div>
            )}
            {inspectOrder.cancelledAt && (
              <div className="rounded-xl bg-slate-100 border border-slate-200 px-3.5 py-2.5 text-xs text-slate-700">
                Cancelled at <strong>{formatDateTime(inspectOrder.cancelledAt)}</strong> —{' '}
                {inspectOrder.cancellationReason}
              </div>
            )}

            <div className="rounded-xl border border-slate-200 overflow-hidden">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 text-slate-500 uppercase">
                  <tr>
                    <th className="px-4 py-2.5">Item</th>
                    <th className="px-4 py-2.5 text-right">Unit Price</th>
                    <th className="px-4 py-2.5 text-right">Qty</th>
                    <th className="px-4 py-2.5 text-right">Subtotal</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {inspectOrder.items.map((it) => (
                    <tr key={it.id}>
                      <td className="px-4 py-2.5 flex items-center gap-2 font-medium text-slate-800">
                        <VegBadge category={it.category} showLabel={false} />
                        <span>{it.dishName}</span>
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums">
                        {formatCurrency(it.unitPriceAtOrder)}
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums">{it.quantity}</td>
                      <td className="px-4 py-2.5 text-right font-semibold tabular-nums">
                        {formatCurrency(it.lineTotal)}
                      </td>
                    </tr>
                  ))}
                </tbody>
                <tfoot className="bg-slate-50 font-bold text-slate-900">
                  <tr>
                    <td colSpan={3} className="px-4 py-2.5 text-right">
                      Total Amount
                    </td>
                    <td className="px-4 py-2.5 text-right tabular-nums">
                      {formatCurrency(inspectOrder.totalAmount)}
                    </td>
                  </tr>
                </tfoot>
              </table>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              {inspectOrder.adminStatus === 'CONFIRMED' && inspectOrder.paymentStatus === 'PAID' && (
                <button
                  type="button"
                  onClick={() => setDeliverTarget(inspectOrder)}
                  className="rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700"
                >
                  Mark as Delivered
                </button>
              )}
              {inspectOrder.adminStatus !== 'DELIVERED' && inspectOrder.adminStatus !== 'CANCELLED' && (
                <button
                  type="button"
                  onClick={() => setCancelTarget(inspectOrder)}
                  className="rounded-xl border border-rose-200 px-4 py-2 text-xs font-semibold text-rose-600 hover:bg-rose-50"
                >
                  Cancel Order
                </button>
              )}
            </div>
          </div>
        )}
      </Modal>

      {/* Slot Orders Modal */}
      <Modal
        open={Boolean(selectedSlot)}
        onClose={() => setSelectedSlot(null)}
        title={`Slot ${selectedSlot?.label || ''}`}
        subtitle={`${selectedSlot?.enrolledCount || 0} / ${selectedSlot?.maxCapacity || 50} enrolled orders`}
        maxWidth="max-w-xl"
      >
        {slotOrders.length === 0 ? (
          <p className="text-sm text-slate-500 py-6 text-center">No orders placed in this time slot.</p>
        ) : (
          <div className="space-y-2.5">
            {slotOrders.map((o) => (
              <div
                key={o.id}
                className="flex items-center justify-between rounded-xl border border-slate-200 p-3 text-xs"
              >
                <div>
                  <div className="font-mono font-bold text-slate-900">{o.orderTokenId}</div>
                  <div className="text-slate-600">
                    {o.studentName} ({o.studentRegistrationNumber})
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <OrderStatusBadge status={o.adminStatus} />
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedSlot(null);
                      setInspectOrder(o);
                    }}
                    className="rounded-lg border border-slate-200 px-2.5 py-1 font-medium text-slate-700 hover:bg-slate-50"
                  >
                    View
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Modal>

      {/* Slot Config Modal */}
      <Modal
        open={configOpen}
        onClose={() => setConfigOpen(false)}
        title="Configure Canteen Time Slots"
        subtitle="Automatically generates slots between opening and closing hours."
      >
        <form onSubmit={saveSlotConfig} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Opening Time</label>
              <input
                type="time"
                value={slotConfig.openingTime}
                onChange={(e) => setSlotConfig({ ...slotConfig, openingTime: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Closing Time</label>
              <input
                type="time"
                value={slotConfig.closingTime}
                onChange={(e) => setSlotConfig({ ...slotConfig, closingTime: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">
                Slot Duration (mins)
              </label>
              <input
                type="number"
                min="5"
                max="120"
                value={slotConfig.slotDurationMinutes}
                onChange={(e) =>
                  setSlotConfig({ ...slotConfig, slotDurationMinutes: Number(e.target.value) })
                }
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">
                Max Capacity / Slot
              </label>
              <input
                type="number"
                min="1"
                max="500"
                value={slotConfig.maxSlotCapacity}
                onChange={(e) => setSlotConfig({ ...slotConfig, maxSlotCapacity: Number(e.target.value) })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setConfigOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={actionLoading}
              className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
            >
              {actionLoading ? 'Saving...' : 'Save Configuration'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Mark Delivered Confirm */}
      <ConfirmModal
        open={Boolean(deliverTarget)}
        onClose={() => setDeliverTarget(null)}
        onConfirm={() => handleMarkDelivered(deliverTarget)}
        title="Confirm Counter Delivery"
        message={`Confirm handover for order token ${deliverTarget?.orderTokenId} (${deliverTarget?.studentName}, ${deliverTarget?.studentRegistrationNumber})? This updates Admin status to DELIVERED and Student status to RECEIVED.`}
        confirmLabel="Confirm Delivered"
        confirmTone="primary"
        loading={actionLoading}
      />

      {/* Cancel Order Confirm */}
      <ConfirmModal
        open={Boolean(cancelTarget)}
        onClose={() => {
          setCancelTarget(null);
          setCancelReason('');
        }}
        onConfirm={handleCancelOrder}
        title="Cancel Order"
        message={`Cancel order token ${cancelTarget?.orderTokenId}? This preserves payment history (refund handled separately) and releases slot capacity if the slot has not expired.`}
        confirmLabel="Confirm Cancellation"
        loading={actionLoading}
      >
        <input
          type="text"
          value={cancelReason}
          onChange={(e) => setCancelReason(e.target.value)}
          placeholder="Optional cancellation reason..."
          className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-brand-500 focus:outline-none"
        />
      </ConfirmModal>
    </div>
  );
}
