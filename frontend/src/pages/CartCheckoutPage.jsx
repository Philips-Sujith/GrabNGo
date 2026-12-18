import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowRight,
  CheckCircle2,
  Clock,
  CreditCard,
  Minus,
  Plus,
  RefreshCw,
  ShieldCheck,
  Trash2,
  XCircle,
} from 'lucide-react';
import { paymentApi, studentApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';

export default function CartCheckoutPage() {
  const { studentAuth: user } = useAuth();
  const {
    items,
    totalAmount,
    validationWarnings,
    validForCheckout,
    orderAgainMeta,
    updateQuantity,
    removeItem,
    clearCart,
    syncWithBackend,
  } = useCart();
  const navigate = useNavigate();

  const [slots, setSlots] = useState([]);
  const [selectedSlotId, setSelectedSlotId] = useState(null);
  const [loadingSlots, setLoadingSlots] = useState(true);
  const [error, setError] = useState('');
  const [processing, setProcessing] = useState(false);

  // Order confirmation & payment state
  const [confirmedOrder, setConfirmedOrder] = useState(null);
  const [sandboxModal, setSandboxModal] = useState(null);

  const loadSlots = useCallback(async () => {
    try {
      const data = await studentApi.getSlots();
      setSlots(data);
    } catch (err) {
      setError(err.message || 'Failed to load time slots');
    } finally {
      setLoadingSlots(false);
    }
  }, []);

  useEffect(() => {
    loadSlots();
    const interval = setInterval(loadSlots, 10000);
    return () => clearInterval(interval);
  }, [loadSlots]);

  useEffect(() => {
    if (items.length > 0) {
      syncWithBackend().catch(() => {});
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const selectedSlot = slots.find((s) => s.id === selectedSlotId);

  const handleCheckoutAndPay = async () => {
    setError('');
    if (!selectedSlotId) {
      setError('Please select an available 15-minute collection time slot.');
      return;
    }

    setProcessing(true);
    try {
      const validation = await syncWithBackend();
      if (!validation.validForCheckout) {
        setError('Some items in your cart are unavailable. Please review your cart.');
        setProcessing(false);
        return;
      }

      // 1. Create PENDING_PAYMENT order & reserve slot
      const order = await studentApi.createOrder({
        timeSlotId: selectedSlotId,
        items: items.map((i) => ({ dishId: i.dishId, quantity: i.quantity })),
      });

      // 2. Request Razorpay order from Spring Boot
      const rzpInit = await paymentApi.createOrder(order.id);

      if (rzpInit.testSandboxFallback || !window.Razorpay) {
        // Placeholder test keys: show interactive Razorpay Test Mode Simulator
        setSandboxModal({ order, rzpInit });
        setProcessing(false);
        return;
      }

      // 3. Open official Razorpay Checkout
      const options = {
        key: rzpInit.keyId,
        amount: rzpInit.amountInPaise,
        currency: rzpInit.currency,
        name: 'GrabNGo University Canteen',
        description: `Order #${rzpInit.orderNumber}`,
        order_id: rzpInit.razorpayOrderId,
        prefill: {
          name: rzpInit.studentName,
          email: rzpInit.studentEmail,
          contact: rzpInit.studentPhone || '',
        },
        theme: { color: '#ea580c' },
        handler: async (response) => {
          try {
            const verified = await paymentApi.verify({
              orderId: order.id,
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            clearCart();
            setConfirmedOrder({ ...order, ...verified });
          } catch (err) {
            setError(err.message || 'Payment verification failed.');
          } finally {
            setProcessing(false);
            loadSlots();
          }
        },
        modal: {
          ondismiss: async () => {
            await paymentApi
              .reportFailure({
                orderId: order.id,
                razorpayOrderId: rzpInit.razorpayOrderId,
                reason: 'Checkout dismissed by student',
              })
              .catch(() => {});
            setError('Payment was cancelled. Your slot reservation has been released.');
            setProcessing(false);
            loadSlots();
          },
        },
      };

      const rzp = new window.Razorpay(options);
      rzp.on('payment.failed', async (resp) => {
        await paymentApi
          .reportFailure({
            orderId: order.id,
            razorpayOrderId: rzpInit.razorpayOrderId,
            reason: resp?.error?.description || 'Payment failed',
          })
          .catch(() => {});
        setError(resp?.error?.description || 'Payment failed. Please retry or choose another slot.');
        setProcessing(false);
        loadSlots();
      });
      rzp.open();
    } catch (err) {
      setError(err.message || 'Unable to place order');
      setProcessing(false);
      loadSlots();
    }
  };

  const handleSandboxFail = async () => {
    if (!sandboxModal) return;
    setProcessing(true);
    try {
      await paymentApi.reportFailure({
        orderId: sandboxModal.order.id,
        razorpayOrderId: sandboxModal.rzpInit.razorpayOrderId,
        reason: 'Simulated payment failure',
      });
      setSandboxModal(null);
      setError('Payment failed (Test Mode). Order was not confirmed and slot capacity was released.');
      loadSlots();
    } finally {
      setProcessing(false);
    }
  };

  if (confirmedOrder) {
    return (
      <div className="max-w-xl mx-auto bg-white rounded-3xl border border-emerald-200 shadow-sm p-8 text-center space-y-5">
        <div className="w-16 h-16 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto">
          <CheckCircle2 className="w-9 h-9" />
        </div>
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-emerald-600">
            Payment Verified &amp; Order Confirmed
          </p>
          <h1 className="text-3xl font-extrabold text-slate-900 mt-1">
            Token #{confirmedOrder.orderNumber}
          </h1>
          <p className="text-sm text-slate-500 mt-2">
            Transaction ID: <span className="font-mono">{confirmedOrder.internalTransactionId}</span>
          </p>
        </div>

        <div className="bg-slate-50 rounded-2xl p-4 text-left text-sm space-y-2 border border-slate-100">
          <div className="flex justify-between">
            <span className="text-slate-500">Time Slot</span>
            <span className="font-semibold text-slate-900">{confirmedOrder.timeSlotLabel}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-slate-500">Amount Paid</span>
            <span className="font-semibold text-slate-900">
              ₹{Number(confirmedOrder.totalAmount).toFixed(2)}
            </span>
          </div>
          <div className="flex justify-between">
            <span className="text-slate-500">Status</span>
            <span className="font-semibold text-emerald-700">Order Confirmed</span>
          </div>
        </div>

        <button
          type="button"
          onClick={() => navigate('/dashboard')}
          className="w-full py-3 rounded-xl bg-orange-600 hover:bg-orange-700 text-white font-semibold text-sm cursor-pointer"
        >
          Track Order on Dashboard
        </button>
      </div>
    );
  }

  if (items.length === 0) {
    return (
      <div className="max-w-lg mx-auto bg-white rounded-3xl border border-slate-200 p-10 text-center space-y-4">
        <h1 className="text-xl font-bold text-slate-900">Your Cart is Empty</h1>
        <p className="text-sm text-slate-500">
          Add dishes from the canteen menu before selecting a collection slot.
        </p>
        <Link
          to="/menu"
          className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-orange-600 hover:bg-orange-700 text-white text-sm font-semibold"
        >
          Browse Menu
          <ArrowRight className="w-4 h-4" />
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Cart &amp; Checkout</h1>
          <p className="text-sm text-slate-500">
            Review items, pick a 15-minute collection slot, and pay securely via Razorpay
          </p>
        </div>
        <button
          type="button"
          onClick={clearCart}
          className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-semibold text-rose-600 hover:bg-rose-50 cursor-pointer"
        >
          <Trash2 className="w-4 h-4" />
          Clear Cart
        </button>
      </div>

      {error && (
        <div className="rounded-xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm text-rose-700 flex items-start gap-2">
          <XCircle className="w-5 h-5 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      {validationWarnings.length > 0 && (
        <div className="rounded-xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 flex items-start gap-2">
          <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5" />
          <div>
            {validationWarnings.map((w, idx) => (
              <p key={idx}>{w}</p>
            ))}
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-start">
        {/* Left 2 cols: Cart Items + Time Slot Selection */}
        <div className="lg:col-span-2 space-y-6">
          <section className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6">
            <h2 className="text-lg font-bold text-slate-900 mb-4">Your Dishes</h2>
            <div className="divide-y divide-slate-100">
              {items.map((item) => (
                <div
                  key={item.dishId}
                  className="py-4 flex flex-wrap items-center justify-between gap-4"
                >
                  <div>
                    <h3 className="font-semibold text-slate-900">{item.dishName}</h3>
                    <p className="text-xs text-slate-500">
                      ₹{Number(item.unitPrice).toFixed(2)} each
                    </p>
                    {item.warning && (
                      <p className="text-xs text-amber-700 font-medium mt-1">{item.warning}</p>
                    )}
                  </div>

                  <div className="flex items-center gap-4">
                    <div className="flex items-center gap-2 bg-slate-100 rounded-xl p-1">
                      <button
                        type="button"
                        onClick={() => updateQuantity(item.dishId, -1)}
                        className="w-7 h-7 rounded-lg bg-white flex items-center justify-center shadow-sm cursor-pointer"
                      >
                        <Minus className="w-3.5 h-3.5" />
                      </button>
                      <span className="w-6 text-center text-sm font-bold">{item.quantity}</span>
                      <button
                        type="button"
                        onClick={() => updateQuantity(item.dishId, 1)}
                        className="w-7 h-7 rounded-lg bg-white flex items-center justify-center shadow-sm cursor-pointer"
                      >
                        <Plus className="w-3.5 h-3.5" />
                      </button>
                    </div>

                    <span className="w-20 text-right font-bold text-slate-900">
                      ₹{(Number(item.unitPrice) * item.quantity).toFixed(2)}
                    </span>

                    <button
                      type="button"
                      onClick={() => removeItem(item.dishId)}
                      className="p-1.5 text-slate-400 hover:text-rose-600 cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </section>

          {/* Time Slot Selection */}
          <section className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6">
            <div className="flex items-center justify-between mb-4">
              <div>
                <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
                  <Clock className="w-5 h-5 text-orange-600" />
                  Select Collection Time Slot
                </h2>
                <p className="text-xs text-slate-500">
                  15-minute windows · Max 50 confirmed orders per slot
                </p>
              </div>
              <button
                type="button"
                onClick={loadSlots}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-semibold text-slate-600 hover:bg-slate-50 cursor-pointer"
              >
                <RefreshCw className="w-3.5 h-3.5" />
                Refresh Counts
              </button>
            </div>

            {loadingSlots ? (
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {[1, 2, 3, 4, 5, 6].map((n) => (
                  <div key={n} className="h-20 rounded-xl bg-slate-100 animate-pulse" />
                ))}
              </div>
            ) : (
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {slots.map((slot) => {
                  const isSelected = selectedSlotId === slot.id;
                  return (
                    <button
                      key={slot.id}
                      type="button"
                      disabled={slot.full}
                      onClick={() => setSelectedSlotId(slot.id)}
                      className={`p-3 rounded-xl border text-left transition-all ${
                        slot.full
                          ? 'bg-slate-50 border-slate-200 text-slate-400 cursor-not-allowed'
                          : isSelected
                          ? 'bg-orange-50 border-orange-600 ring-2 ring-orange-200 cursor-pointer'
                          : 'bg-white border-slate-200 hover:border-orange-400 cursor-pointer'
                      }`}
                    >
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-sm text-slate-900">{slot.label}</span>
                        {slot.full && (
                          <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-rose-100 text-rose-700">
                            FULL
                          </span>
                        )}
                      </div>
                      <p className="text-xs mt-1 text-slate-600">
                        {slot.occupiedCount}/{slot.maxCapacity}{' '}
                        <span className="text-slate-400">
                          ({slot.remainingCapacity} left)
                        </span>
                      </p>
                    </button>
                  );
                })}
              </div>
            )}
          </section>
        </div>

        {/* Right col: Order Summary & Razorpay Checkout */}
        <aside className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6 space-y-5 sticky top-24">
          <h2 className="text-lg font-bold text-slate-900">Order Summary</h2>

          <div className="space-y-2 text-sm">
            <div className="flex justify-between text-slate-600">
              <span>Student Reg. No.</span>
              <span className="font-semibold text-slate-900">{user?.registrationNumber}</span>
            </div>
            <div className="flex justify-between text-slate-600">
              <span>Selected Slot</span>
              <span className="font-semibold text-slate-900">
                {selectedSlot ? selectedSlot.label : 'Not selected'}
              </span>
            </div>
            <div className="flex justify-between text-slate-600">
              <span>Items</span>
              <span className="font-semibold text-slate-900">{items.length}</span>
            </div>
          </div>

          <div className="pt-4 border-t border-slate-200 flex items-center justify-between">
            <span className="font-semibold text-slate-700">Total Payable</span>
            <span className="text-2xl font-extrabold text-slate-900">
              ₹{totalAmount.toFixed(2)}
            </span>
          </div>

          <button
            type="button"
            disabled={processing || !validForCheckout || !selectedSlotId}
            onClick={handleCheckoutAndPay}
            className="w-full py-3.5 px-4 rounded-xl bg-orange-600 hover:bg-orange-700 text-white font-semibold text-sm flex items-center justify-center gap-2 shadow-sm transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <CreditCard className="w-4 h-4" />
            {processing ? 'Initiating Payment...' : 'Confirm & Pay with Razorpay'}
          </button>

          <p className="text-[11px] text-slate-400 flex items-center justify-center gap-1.5">
            <ShieldCheck className="w-4 h-4 text-emerald-600" />
            Razorpay Test Mode · Backend-verified signatures
          </p>
        </aside>
      </div>

      {/* Fallback modal only when placeholder Razorpay keys are active in local dev */}
      {sandboxModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">
              Razorpay Test Keys Not Configured
            </h3>
            <p className="text-sm text-slate-600">
              Backend is running with placeholder Razorpay credentials. Set{' '}
              <code className="bg-slate-100 px-1.5 py-0.5 rounded text-xs">RAZORPAY_KEY_ID</code>{' '}
              and{' '}
              <code className="bg-slate-100 px-1.5 py-0.5 rounded text-xs">RAZORPAY_KEY_SECRET</code>{' '}
              to launch the live Razorpay Test Checkout modal.
            </p>
            <div className="bg-slate-50 rounded-xl p-3 text-xs space-y-1">
              <p>
                Order Token: <strong>#{sandboxModal.order.orderNumber}</strong>
              </p>
              <p>
                Razorpay Order: <span className="font-mono">{sandboxModal.rzpInit.razorpayOrderId}</span>
              </p>
              <p>
                Amount: <strong>₹{Number(sandboxModal.rzpInit.amount).toFixed(2)}</strong>
              </p>
            </div>
            <div className="flex gap-3">
              <button
                type="button"
                onClick={handleSandboxFail}
                className="flex-1 py-2.5 rounded-xl border border-rose-200 text-rose-700 font-semibold text-sm hover:bg-rose-50 cursor-pointer"
              >
                Simulate Failure &amp; Release Slot
              </button>
              <button
                type="button"
                onClick={() => setSandboxModal(null)}
                className="flex-1 py-2.5 rounded-xl bg-slate-900 text-white font-semibold text-sm cursor-pointer"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
