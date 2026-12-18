import { AlertCircle, Check, Clock, PackageCheck, Receipt, XCircle } from 'lucide-react';

const STAGES = [
  { key: 'PLACED', label: 'Order Placed', icon: Receipt },
  { key: 'PAID', label: 'Payment Confirmed', icon: Check },
  { key: 'WAITING', label: 'Waiting for Collection', icon: Clock },
  { key: 'RECEIVED', label: 'Received', icon: PackageCheck },
];

export default function OrderTracker({ status, paymentStatus }) {
  if (status === 'NOT_DELIVERED') {
    return (
      <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 flex items-start gap-3">
        <AlertCircle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
        <div>
          <p className="font-semibold text-amber-900">Not Delivered</p>
          <p className="text-sm text-amber-700 mt-0.5">
            Your assigned collection time slot expired before the order was collected.
          </p>
        </div>
      </div>
    );
  }

  if (status === 'CANCELLED') {
    return (
      <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 flex items-start gap-3">
        <XCircle className="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
        <div>
          <p className="font-semibold text-rose-900">Cancelled</p>
          <p className="text-sm text-rose-700 mt-0.5">
            This order was cancelled or payment was not completed in time.
          </p>
        </div>
      </div>
    );
  }

  // Stage index: 0 = Placed, 1 = Payment Confirmed, 2 = Waiting for Collection, 3 = Received
  let activeStep = 0;
  if (status === 'DELIVERED') {
    activeStep = 3;
  } else if (status === 'CONFIRMED' && paymentStatus === 'PAID') {
    activeStep = 2;
  } else if (paymentStatus === 'PAID') {
    activeStep = 1;
  }

  return (
    <div className="py-2">
      <div className="grid grid-cols-4 gap-2 relative">
        {STAGES.map((stage, idx) => {
          const Icon = stage.icon;
          const completed = idx <= activeStep;
          const isCurrent = idx === activeStep && status !== 'DELIVERED';
          return (
            <div key={stage.key} className="flex flex-col items-center text-center relative">
              <div
                className={`w-9 h-9 rounded-full flex items-center justify-center border-2 transition-colors z-10 ${
                  completed
                    ? 'bg-orange-600 border-orange-600 text-white'
                    : 'bg-white border-slate-200 text-slate-400'
                } ${isCurrent ? 'ring-4 ring-orange-100' : ''}`}
              >
                <Icon className="w-4 h-4" />
              </div>
              <span
                className={`mt-2 text-xs font-medium leading-tight ${
                  completed ? 'text-slate-900' : 'text-slate-400'
                }`}
              >
                {stage.label}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
