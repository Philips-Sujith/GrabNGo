import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ClipboardList,
  Clock,
  CreditCard,
  RotateCcw,
  AlertCircle,
  AlertTriangle,
  Loader2,
  Receipt,
  CheckCircle2,
  X,
} from 'lucide-react';
import { studentApi } from '../api/client';
import { useCart } from '../context/CartContext';

const DELIVERY_BADGE = {
  PLACED: 'bg-sky-50 text-sky-700 border-sky-200',
  CONFIRMED: 'bg-sky-50 text-sky-700 border-sky-200',
  RECEIVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  NOT_DELIVERED: 'bg-amber-50 text-amber-800 border-amber-200',
  CANCELLED: 'bg-rose-50 text-rose-700 border-rose-200',
  PENDING_PAYMENT: 'bg-slate-100 text-slate-700 border-slate-200',
};

const PAYMENT_BADGE = {
  PAID: 'bg-emerald-50 text-emerald-700',
  PENDING: 'bg-amber-50 text-amber-700',
  FAILED: 'bg-rose-50 text-rose-700',
  REFUND_PENDING: 'bg-amber-50 text-amber-800',
  REFUNDED: 'bg-slate-100 text-slate-700',
};

export default function OrderHistoryPage() {
  const navigate = useNavigate();
  const { loadFromOrderAgain } = useCart();

  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [preparingOrderId, setPreparingOrderId] = useState(null);
  const [orderAgainPreview, setOrderAgainPreview] = useState(null);

  useEffect(() => {
    let active = true;
    studentApi
      .getOrders()
      .then((data) => {
        if (active) setOrders(data || []);
      })
      .catch((err) => {
        if (active) setError(err.message || 'Could not load order history.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleOrderAgain = async (orderId) => {
    setPreparingOrderId(orderId);
    setError('');
    try {
      const data = await studentApi.prepareOrderAgain(orderId);
      if (data.unavailableItems?.length > 0 || data.orderableItems?.length === 0) {
        setOrderAgainPreview(data);
      } else {
        loadFromOrderAgain(data);
        navigate('/checkout');
      }
    } catch (err) {
      setError(err.message || 'Unable to prepare Order Again.');
    } finally {
      setPreparingOrderId(null);
    }
  };

  const confirmProceedOrderAgain = () => {
    if (!orderAgainPreview || orderAgainPreview.orderableItems.length === 0) return;
    loadFromOrderAgain(orderAgainPreview);
    setOrderAgainPreview(null);
    navigate('/checkout');
  };

  if (loading) {
    return (
      <div className="flex min-h-[340px] items-center justify-center">
        <Loader2 className="h-7 w-7 animate-spin text-orange-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Order History</h1>
        <p className="mt-1 text-sm text-slate-600">
          Track your previous canteen pre-orders, payment references, and reorder available dishes.
        </p>
      </div>

      {error && (
        <div className="flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {orders.length === 0 ? (
        <div className="rounded-2xl border border-slate-200 bg-white flex flex-col items-center justify-center px-6 py-14 text-center shadow-sm">
          <div className="mb-3 rounded-2xl bg-slate-100 p-3.5 text-slate-500">
            <ClipboardList className="h-7 w-7" />
          </div>
          <h2 className="text-base font-semibold text-slate-900">No orders yet</h2>
          <p className="mt-1 max-w-sm text-sm text-slate-500">
            Your completed and active canteen pre-orders will appear here once you place an order.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((order) => (
            <div key={order.id} className="rounded-2xl border border-slate-200 bg-white shadow-sm overflow-hidden">
              <div className="flex flex-col gap-3 border-b border-slate-100 bg-slate-50/70 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
                  <span className="text-sm font-bold text-slate-900">#{order.orderNumber}</span>
                  <span className="text-xs text-slate-500">
                    {new Date(order.createdAt).toLocaleString('en-IN', {
                      day: 'numeric',
                      month: 'short',
                      year: 'numeric',
                      hour: '2-digit',
                      minute: '2-digit',
                    })}
                  </span>
                  <span className="inline-flex items-center gap-1 text-xs font-medium text-slate-600">
                    <Clock className="h-3.5 w-3.5 text-slate-400" />
                    Slot: {order.timeSlotLabel}
                  </span>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                      PAYMENT_BADGE[order.paymentStatus] || 'bg-slate-100 text-slate-700'
                    }`}
                  >
                    Payment: {order.paymentStatus}
                  </span>
                  <span
                    className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                      DELIVERY_BADGE[order.studentStatus] || 'bg-slate-50 text-slate-700 border-slate-200'
                    }`}
                  >
                    {order.displayStatus || order.studentStatus}
                  </span>
                </div>
              </div>

              <div className="p-5">
                <div className="divide-y divide-slate-100">
                  {order.items.map((item, idx) => (
                    <div key={`${order.id}-${idx}`} className="flex items-center justify-between py-2.5 text-sm">
                      <div>
                        <span className="font-medium text-slate-900">{item.dishName}</span>
                        <span className="ml-2 text-xs text-slate-500">
                          {item.quantity} x ₹{Number(item.unitPrice).toFixed(2)}
                        </span>
                      </div>
                      <span className="font-semibold text-slate-800">
                        ₹{Number(item.subtotal).toFixed(2)}
                      </span>
                    </div>
                  ))}
                </div>

                <div className="mt-4 flex flex-col gap-4 border-t border-slate-100 pt-4 sm:flex-row sm:items-center sm:justify-between">
                  <div className="space-y-1 text-xs text-slate-500">
                    {order.transactionReference || order.razorpayPaymentId ? (
                      <p className="inline-flex items-center gap-1.5">
                        <Receipt className="h-3.5 w-3.5 text-slate-400" />
                        Ref:{' '}
                        <span className="font-mono font-medium text-slate-700">
                          {order.transactionReference || order.razorpayPaymentId}
                        </span>
                      </p>
                    ) : (
                      <p className="inline-flex items-center gap-1.5">
                        <CreditCard className="h-3.5 w-3.5 text-slate-400" />
                        Transaction Ref: Not available
                      </p>
                    )}
                  </div>

                  <div className="flex items-center justify-between gap-4 sm:justify-end">
                    <div className="text-right">
                      <p className="text-xs text-slate-500">Total Amount</p>
                      <p className="text-lg font-bold text-slate-900">
                        ₹{Number(order.totalAmount).toFixed(2)}
                      </p>
                    </div>

                    <button
                      type="button"
                      onClick={() => handleOrderAgain(order.id)}
                      disabled={preparingOrderId === order.id}
                      className="inline-flex items-center gap-2 rounded-xl bg-orange-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-orange-700 disabled:opacity-60"
                    >
                      {preparingOrderId === order.id ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <RotateCcw className="h-4 w-4" />
                      )}
                      Order Again
                    </button>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {orderAgainPreview && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="rounded-2xl bg-white w-full max-w-lg p-6 space-y-4 shadow-xl">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <div className="rounded-xl bg-amber-100 p-2 text-amber-700">
                  <AlertTriangle className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-lg font-bold text-slate-900">
                    Order Again Check (#{orderAgainPreview.sourceOrderNumber})
                  </h2>
                  <p className="text-xs text-slate-500">
                    Current menu prices and availability have been verified.
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setOrderAgainPreview(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {orderAgainPreview.unavailableItems.length > 0 && (
              <div className="rounded-xl border border-rose-200 bg-rose-50 p-3.5 space-y-1.5">
                <p className="text-xs font-semibold uppercase tracking-wider text-rose-700">
                  Unavailable Items (Not Added)
                </p>
                {orderAgainPreview.unavailableItems.map((u, i) => (
                  <div key={i} className="flex items-center justify-between text-sm text-rose-800">
                    <span>
                      {u.dishName} (x{u.requestedQuantity})
                    </span>
                    <span className="text-xs font-medium">{u.reason}</span>
                  </div>
                ))}
              </div>
            )}

            {orderAgainPreview.orderableItems.length > 0 ? (
              <div className="rounded-xl border border-emerald-200 bg-emerald-50/70 p-3.5 space-y-2">
                <p className="text-xs font-semibold uppercase tracking-wider text-emerald-800">
                  Available Items (Current Menu Prices)
                </p>
                {orderAgainPreview.orderableItems.map((item) => (
                  <div
                    key={item.dishId}
                    className="flex items-center justify-between text-sm text-slate-800"
                  >
                    <span className="flex items-center gap-1.5">
                      <CheckCircle2 className="h-4 w-4 text-emerald-600" />
                      {item.dishName} (x{item.quantity})
                    </span>
                    <span className="font-semibold">₹{Number(item.lineTotal).toFixed(2)}</span>
                  </div>
                ))}
                <div className="flex items-center justify-between border-t border-emerald-200 pt-2 text-sm font-bold text-slate-900">
                  <span>Updated Cart Subtotal</span>
                  <span>₹{Number(orderAgainPreview.recalculatedTotal).toFixed(2)}</span>
                </div>
              </div>
            ) : (
              <p className="text-sm text-slate-600">
                None of the dishes from this order are currently available to reorder.
              </p>
            )}

            <p className="text-xs text-slate-500">{orderAgainPreview.note}</p>

            <div className="flex items-center justify-end gap-3 pt-1">
              <button
                type="button"
                onClick={() => setOrderAgainPreview(null)}
                className="rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
              >
                Close
              </button>
              {orderAgainPreview.orderableItems.length > 0 && (
                <button
                  type="button"
                  onClick={confirmProceedOrderAgain}
                  className="rounded-xl bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700"
                >
                  Add Available Items to Cart
                </button>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
