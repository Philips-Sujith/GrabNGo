import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ShoppingBag,
  Clock,
  Minus,
  Plus,
  Trash2,
  AlertTriangle,
  ArrowRight,
  Info
} from 'lucide-react';
import { apiRequest } from '../api/client';
import { useCart } from '../context/CartContext';

/**
 * Shared Cart integration view for Module A -> Module B/C handoff.
 * Module B/C developer can replace or extend this component with full checkout & Razorpay integration
 * while reading the exact same CartContext state.
 */
export default function CartIntegrationPage() {
  const {
    items,
    selectedSlotId,
    orderAgainMeta,
    cartTotal,
    setSelectedSlotId,
    updateItemQuantity,
    clearCart
  } = useCart();

  const [slots, setSlots] = useState([]);
  const [checkoutNotice, setCheckoutNotice] = useState('');

  useEffect(() => {
    let active = true;
    apiRequest('/slots')
      .then((data) => {
        if (active) setSlots(data || []);
      })
      .catch(() => {
        if (active) setSlots([]);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleCheckoutHandoff = () => {
    if (!selectedSlotId) {
      setCheckoutNotice('Please select a new available pickup time slot before proceeding.');
      return;
    }
    setCheckoutNotice(
      `Ready for Module C (Razorpay Checkout): ${items.length} item(s), Slot ID #${selectedSlotId}, Total ₹${cartTotal.toFixed(
        2
      )}.`
    );
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Your Cart</h1>
          <p className="text-sm text-slate-600">
            Select a fresh pickup time slot and proceed to payment.
          </p>
        </div>

        {items.length > 0 && (
          <button type="button" onClick={clearCart} className="btn-secondary text-rose-600">
            <Trash2 className="h-4 w-4" />
            Clear Cart
          </button>
        )}
      </div>

      {orderAgainMeta && (
        <div className="rounded-2xl border border-amber-200 bg-amber-50 p-4 space-y-2">
          <div className="flex items-center gap-2 text-sm font-semibold text-amber-900">
            <Info className="h-4 w-4" />
            Reordered from {orderAgainMeta.sourceOrderNumber} (Current Menu Prices Applied)
          </div>
          <p className="text-xs text-amber-800">{orderAgainMeta.note}</p>
          {orderAgainMeta.unavailableItems?.length > 0 && (
            <div className="pt-1 text-xs text-rose-700 flex items-start gap-1.5">
              <AlertTriangle className="h-4 w-4 shrink-0" />
              <span>
                Excluded unavailable items:{' '}
                {orderAgainMeta.unavailableItems.map((u) => u.dishName).join(', ')}
              </span>
            </div>
          )}
        </div>
      )}

      {items.length === 0 ? (
        <div className="card flex flex-col items-center justify-center px-6 py-14 text-center">
          <div className="mb-3 rounded-2xl bg-slate-100 p-3.5 text-slate-500">
            <ShoppingBag className="h-7 w-7" />
          </div>
          <h2 className="text-base font-semibold text-slate-900">Your cart is empty</h2>
          <p className="mt-1 max-w-sm text-sm text-slate-500">
            Use &ldquo;Order Again&rdquo; from your Order History or add dishes from the canteen menu.
          </p>
          <Link to="/orders" className="btn-primary mt-5">
            Go to Order History
          </Link>
        </div>
      ) : (
        <div className="space-y-4">
          <div className="card divide-y divide-slate-100">
            {items.map((item) => (
              <div key={item.menuItemId} className="flex items-center justify-between gap-4 p-4 sm:p-5">
                <div>
                  <p className="font-semibold text-slate-900">{item.name}</p>
                  <p className="text-xs text-slate-500">
                    {item.category} &bull; ₹{Number(item.price).toFixed(2)} each
                  </p>
                </div>

                <div className="flex items-center gap-4">
                  <div className="flex items-center rounded-xl border border-slate-200 bg-slate-50">
                    <button
                      type="button"
                      onClick={() => updateItemQuantity(item.menuItemId, -1)}
                      className="p-2 text-slate-600 hover:text-slate-900"
                      aria-label="Decrease quantity"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <span className="min-w-[28px] text-center text-sm font-semibold text-slate-900">
                      {item.quantity}
                    </span>
                    <button
                      type="button"
                      onClick={() => updateItemQuantity(item.menuItemId, 1)}
                      className="p-2 text-slate-600 hover:text-slate-900"
                      aria-label="Increase quantity"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <span className="w-20 text-right text-sm font-bold text-slate-900">
                    ₹{(item.price * item.quantity).toFixed(2)}
                  </span>
                </div>
              </div>
            ))}
          </div>

          <div className="card p-5 space-y-4">
            <div>
              <label
                htmlFor="pickupSlot"
                className="mb-1.5 flex items-center gap-2 text-sm font-semibold text-slate-800"
              >
                <Clock className="h-4 w-4 text-brand-600" />
                Select New Pickup Time Slot
              </label>
              <select
                id="pickupSlot"
                value={selectedSlotId || ''}
                onChange={(e) => {
                  setSelectedSlotId(e.target.value ? Number(e.target.value) : null);
                  setCheckoutNotice('');
                }}
                className="input-field"
              >
                <option value="">Choose an available slot...</option>
                {slots.map((slot) => (
                  <option key={slot.id} value={slot.id}>
                    {slot.label}
                  </option>
                ))}
              </select>
            </div>

            {checkoutNotice && (
              <div className="rounded-xl border border-sky-200 bg-sky-50 p-3.5 text-sm text-sky-800">
                {checkoutNotice}
              </div>
            )}

            <div className="flex flex-col gap-3 border-t border-slate-100 pt-4 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <p className="text-xs text-slate-500">Total Payable</p>
                <p className="text-xl font-bold text-slate-900">₹{cartTotal.toFixed(2)}</p>
              </div>
              <button type="button" onClick={handleCheckoutHandoff} className="btn-primary">
                Proceed to Payment
                <ArrowRight className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
