import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  ClipboardList,
  Clock,
  CreditCard,
  Loader2,
  Receipt,
  RotateCcw,
  X,
} from 'lucide-react';
import { studentApi } from '../api/client';
import { useCart } from '../context/CartContext';

const STATUS_BADGE = {
  PENDING_PAYMENT: 'bg-amber-50 text-amber-800 border-amber-200',
  CONFIRMED: 'bg-sky-50 text-sky-700 border-sky-200',
  DELIVERED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  NOT_DELIVERED: 'bg-rose-50 text-rose-700 border-rose-200',
  CANCELLED: 'bg-slate-100 text-slate-600 border-slate-200',
};

const PAYMENT_BADGE = {
  PAID: 'bg-emerald-50 text-emerald-700',
  PENDING: 'bg-amber-50 text-amber-700',
  FAILED: 'bg-rose-50 text-rose-700',
  REFUND_PENDING: 'bg-amber-50 text-amber-700',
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
      .getOrderHistory()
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
      const data = await studentApi.orderAgain(orderId);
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
        <Loader2 className="h-7 w-7 animate-spin text-brand-600" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Order History</h1>
        <p className="mt-1 text-sm text-slate-600">
          Track your canteen pre-orders, payment references, and reorder available dishes.
        </p>
      </div>

      {error && (
        <div className="flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {orders.length === 0 ? (
        <div className="card flex flex-col items-center justify-center px-6 py-14 text-center">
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
            <div key={order.id} className="card overflow-hidden">
              <div className="flex flex-col gap-3 border-b border-slate-100 bg-slate-50/70 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                <div className="flex flex-wrap items-center gap-x-4 gap-y-1">
                  <span className="text-sm font-bold text-slate-900">Token #{order.orderNumber}</span>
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
                      STATUS_BADGE[order.status] || 'bg-slate-100 text-slate-700 border-slate-200'
                    }`}
                  >
                    {order.displayStatus}
                  </span>
                </div>
              </div>

              <div className="p-5 space-y-4">
                <div className="divide-y divide-slate-100 rounded-xl border border-slate-100">
                  {order.items.map((item, idx) => (
                    <div key={idx} className="flex items-center justify-between px-4 py-2.5 text-sm">
                      <div>
                        <span className="font-medium text-slate-800">{item.dishName}</span>
                        <span className="ml-2 text-xs text-slate-500">
                          × {item.quantity} (₹{Number(item.unitPrice).toFixed(2)} each)
                        </span>
                      </div>
                      <span className="font-semibold text-slate-900">
                        ₹{Number(item.subtotal).toFixed(2)}
                      </span>
                    </div>
                  ))}
                </div>

                <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500">
                    <span className="inline-flex items-center gap-1.5">
                      <CreditCard className="h-3.5 w-3.5" />
                      Ref: <span className="font-mono text-slate-700">{order.transactionReference || '—'}</span>
                    </span>
                    <span className="inline-flex items-center gap-1.5 text-sm font-bold text-slate-900">
                      <Receipt className="h-4 w-4 text-brand-600" />
                      Total: ₹{Number(order.totalAmount).toFixed(2)}
                    </span>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleOrderAgain(order.id)}
                    disabled={preparingOrderId === order.id}
                    className="btn-secondary text-xs"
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
          ))}
        </div>
      )}

      {orderAgainPreview && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="card w-full max-w-lg p-6 space-y-4">
            <div className="flex items-start justify-between">
              <div>
                <h3 className="text-lg font-bold text-slate-900">
                  Order Again — #{orderAgainPreview.sourceOrderNumber}
                </h3>
                <p className="mt-0.5 text-xs text-slate-500">{orderAgainPreview.note}</p>
              </div>
              <button
                type="button"
                onClick={() => setOrderAgainPreview(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {orderAgainPreview.unavailableItems?.length > 0 && (
              <div className="rounded-xl border border-amber-200 bg-amber-50 p-3.5 space-y-1.5">
                <div className="flex items-center gap-1.5 text-xs font-semibold text-amber-800">
                  <AlertTriangle className="h-4 w-4" />
                  Unavailable Items Excluded
                </div>
                {orderAgainPreview.unavailableItems.map((u, idx) => (
                  <p key={idx} className="text-xs text-amber-700">
                    • {u.dishName} ({u.reason})
                  </p>
                ))}
              </div>
            )}

            {orderAgainPreview.orderableItems?.length > 0 && (
              <div className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-3.5 space-y-1.5">
                <div className="flex items-center gap-1.5 text-xs font-semibold text-emerald-800">
                  <CheckCircle2 className="h-4 w-4" />
                  Available at Current Prices
                </div>
                {orderAgainPreview.orderableItems.map((a, idx) => (
                  <div key={idx} className="flex justify-between text-xs text-slate-700">
                    <span>
                      {a.dishName} × {a.quantity}
                    </span>
                    <span className="font-semibold">₹{Number(a.subtotal).toFixed(2)}</span>
                  </div>
                ))}
              </div>
            )}

            <div className="flex justify-end gap-2.5 pt-2">
              <button type="button" onClick={() => setOrderAgainPreview(null)} className="btn-secondary">
                Cancel
              </button>
              <button
                type="button"
                disabled={!orderAgainPreview.orderableItems?.length}
                onClick={confirmProceedOrderAgain}
                className="btn-primary"
              >
                Load Into Cart
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
