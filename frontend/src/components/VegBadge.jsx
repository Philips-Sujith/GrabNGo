import { AlertTriangle, Ban, CheckCircle2 } from 'lucide-react';

export function VegBadge({ category }) {
  const isVeg = category === 'VEG';
  return (
    <span
      title={isVeg ? 'Vegetarian' : 'Non-Vegetarian'}
      className={`inline-flex items-center justify-center w-5 h-5 rounded border-2 ${
        isVeg ? 'border-emerald-600' : 'border-rose-600'
      }`}
    >
      <span
        className={`w-2.5 h-2.5 rounded-full ${
          isVeg ? 'bg-emerald-600' : 'bg-rose-600'
        }`}
      />
    </span>
  );
}

export function AvailabilityBadge({ availability, remainingQuantity }) {
  if (availability === 'FINISHED') {
    return (
      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold bg-rose-100 text-rose-700">
        <Ban className="w-3.5 h-3.5" />
        Finished
      </span>
    );
  }
  if (availability === 'LOW_QUANTITY') {
    return (
      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold bg-amber-100 text-amber-800">
        <AlertTriangle className="w-3.5 h-3.5" />
        Low Quantity{remainingQuantity != null ? ` (${remainingQuantity} est.)` : ''}
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-700">
      <CheckCircle2 className="w-3.5 h-3.5" />
      Available{remainingQuantity != null ? ` (${remainingQuantity})` : ''}
    </span>
  );
}
