export function VegBadge({ category, showLabel = true }) {
  const isVeg = category === 'VEG';
  return (
    <span className="inline-flex items-center gap-1.5 text-xs font-medium">
      <span
        className={`inline-flex h-4 w-4 items-center justify-center rounded-sm border-2 ${
          isVeg ? 'border-emerald-600' : 'border-rose-600'
        }`}
        title={isVeg ? 'Vegetarian' : 'Non-Vegetarian'}
      >
        <span className={`h-2 w-2 rounded-full ${isVeg ? 'bg-emerald-600' : 'bg-rose-600'}`} />
      </span>
      {showLabel && (
        <span className={isVeg ? 'text-emerald-700' : 'text-rose-700'}>
          {isVeg ? 'VEG' : 'NON-VEG'}
        </span>
      )}
    </span>
  );
}

const MENU_STATUS_STYLES = {
  AVAILABLE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  LOW_QUANTITY: 'bg-amber-50 text-amber-700 border-amber-200',
  FINISHED: 'bg-rose-50 text-rose-700 border-rose-200',
  REMOVED: 'bg-slate-100 text-slate-600 border-slate-200',
};

const MENU_STATUS_LABELS = {
  AVAILABLE: 'Available',
  LOW_QUANTITY: 'Low Quantity',
  FINISHED: 'Finished',
  REMOVED: 'Removed',
};

export function MenuStatusBadge({ status }) {
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
        MENU_STATUS_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200'
      }`}
    >
      {MENU_STATUS_LABELS[status] || status}
    </span>
  );
}

const ORDER_STATUS_STYLES = {
  CONFIRMED: 'bg-blue-50 text-blue-700 border-blue-200',
  DELIVERED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  RECEIVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  NOT_DELIVERED: 'bg-rose-50 text-rose-700 border-rose-200',
  CANCELLED: 'bg-slate-100 text-slate-600 border-slate-200',
  PLACED: 'bg-blue-50 text-blue-700 border-blue-200',
};

export function OrderStatusBadge({ status }) {
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
        ORDER_STATUS_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200'
      }`}
    >
      {status?.replace(/_/g, ' ')}
    </span>
  );
}

const PAYMENT_STATUS_STYLES = {
  PAID: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  SUCCESS: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  INITIATED: 'bg-amber-50 text-amber-700 border-amber-200',
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  REFUND_PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  FAILED: 'bg-rose-50 text-rose-700 border-rose-200',
};

export function PaymentStatusBadge({ status }) {
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
        PAYMENT_STATUS_STYLES[status] || 'bg-slate-100 text-slate-700 border-slate-200'
      }`}
    >
      {status?.replace(/_/g, ' ')}
    </span>
  );
}

export function formatCurrency(value) {
  const num = Number(value || 0);
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
  }).format(num);
}

export function formatDateTime(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return new Intl.DateTimeFormat('en-IN', {
    timeZone: 'Asia/Kolkata',
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(d);
}
