import React, { useCallback, useEffect, useState } from 'react';
import { Download, IndianRupee, ReceiptIndianRupee, Search } from 'lucide-react';
import api from '../api/client';
import { PaymentStatusBadge, formatCurrency, formatDateTime } from '../components/StatusBadges';

export default function TransactionHistoryPage() {
  const [data, setData] = useState({
    content: [],
    page: 0,
    totalElements: 0,
    totalPages: 0,
    last: true,
    totalSuccessfulAmount: 0,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  const fetchTransactions = useCallback(
    async (page = 0) => {
      setLoading(true);
      setError('');
      try {
        const params = { page, size: 20 };
        if (search.trim()) params.search = search.trim();
        if (status !== 'ALL') params.status = status;
        if (fromDate) params.fromDate = fromDate;
        if (toDate) params.toDate = toDate;

        const res = await api.get('/admin/transactions', { params });
        setData(res.data);
      } catch (err) {
        setError(err.response?.data?.message || 'Failed to load transaction history');
      } finally {
        setLoading(false);
      }
    },
    [search, status, fromDate, toDate]
  );

  useEffect(() => {
    fetchTransactions(0);
  }, [fetchTransactions]);

  const exportCsv = () => {
    const header = [
      'Transaction ID',
      'Razorpay Payment ID',
      'Order Token ID',
      'Student Reg No',
      'Student Name',
      'Amount',
      'Date Time',
      'Status',
    ];
    const rows = data.content.map((t) => [
      t.transactionReference,
      t.razorpayPaymentId || '',
      t.orderTokenId,
      t.studentRegistrationNumber,
      t.studentName,
      t.amount,
      t.transactionTime,
      t.status,
    ]);
    const csv = [header, ...rows]
      .map((r) => r.map((v) => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `grabngo-transactions-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Transaction History</h1>
          <p className="text-sm text-slate-500">
            Persisted payment records from the shared Razorpay payment module.
          </p>
        </div>
        <button
          type="button"
          onClick={exportCsv}
          disabled={data.content.length === 0}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40"
        >
          <Download className="h-4 w-4" />
          <span>Export Page CSV</span>
        </button>
      </div>

      {/* Period Summary Card */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <div className="flex items-center justify-between rounded-2xl border border-emerald-200 bg-emerald-50/70 p-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-emerald-700">
              Total Successful Amount (Selected Filters)
            </p>
            <p className="mt-1.5 text-2xl font-bold text-emerald-900 tabular-nums">
              {formatCurrency(data.totalSuccessfulAmount)}
            </p>
          </div>
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-100 text-emerald-700">
            <IndianRupee className="h-5 w-5" />
          </div>
        </div>

        <div className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
              Matching Transactions
            </p>
            <p className="mt-1.5 text-2xl font-bold text-slate-900 tabular-nums">
              {data.totalElements}
            </p>
          </div>
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-slate-100 text-slate-600">
            <ReceiptIndianRupee className="h-5 w-5" />
          </div>
        </div>
      </div>

      {/* Search & Filters */}
      <div className="grid grid-cols-1 gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm md:grid-cols-4">
        <div className="relative md:col-span-2">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search Transaction ID, Razorpay ID, Order ID, or Reg No..."
            className="w-full rounded-xl border border-slate-200 py-2 pl-9 pr-4 text-sm focus:border-brand-500 focus:outline-none"
          />
        </div>

        <select
          value={status}
          onChange={(e) => setStatus(e.target.value)}
          className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700 focus:border-brand-500 focus:outline-none"
        >
          <option value="ALL">All Statuses</option>
          <option value="SUCCESS">Success</option>
          <option value="FAILED">Failed</option>
          <option value="PENDING">Pending</option>
          <option value="REFUNDED">Refunded</option>
        </select>

        <div className="flex items-center gap-2">
          <input
            type="date"
            value={fromDate}
            onChange={(e) => setFromDate(e.target.value)}
            title="From Date"
            className="w-full rounded-xl border border-slate-200 px-2.5 py-2 text-xs text-slate-700"
          />
          <input
            type="date"
            value={toDate}
            onChange={(e) => setToDate(e.target.value)}
            title="To Date"
            className="w-full rounded-xl border border-slate-200 px-2.5 py-2 text-xs text-slate-700"
          />
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {/* Table */}
      <div className="rounded-2xl border border-slate-200 bg-white shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-8 text-center text-sm text-slate-500">Loading transactions...</div>
        ) : data.content.length === 0 ? (
          <div className="p-12 text-center">
            <ReceiptIndianRupee className="mx-auto h-10 w-10 text-slate-300" />
            <h3 className="mt-3 text-base font-semibold text-slate-900">No transactions found</h3>
            <p className="mt-1 text-sm text-slate-500">
              Try clearing your search or adjusting the date/status filters.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-5 py-3">Transaction ID</th>
                  <th className="px-5 py-3">Razorpay Payment ID</th>
                  <th className="px-5 py-3">Order Token</th>
                  <th className="px-5 py-3">Student</th>
                  <th className="px-5 py-3 text-right">Amount</th>
                  <th className="px-5 py-3">Date &amp; Time</th>
                  <th className="px-5 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((tx) => (
                  <tr key={tx.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-3.5 font-mono text-xs font-bold text-slate-900">
                      {tx.transactionReference}
                    </td>
                    <td className="px-5 py-3.5 font-mono text-xs text-slate-600">
                      {tx.razorpayPaymentId || '—'}
                    </td>
                    <td className="px-5 py-3.5 font-mono text-xs font-semibold text-slate-800">
                      {tx.orderTokenId}
                    </td>
                    <td className="px-5 py-3.5">
                      <div className="font-medium text-slate-900">{tx.studentName}</div>
                      <div className="text-xs font-mono text-slate-500">{tx.studentRegistrationNumber}</div>
                    </td>
                    <td className="px-5 py-3.5 text-right font-semibold text-slate-900 tabular-nums">
                      {formatCurrency(tx.amount)}
                    </td>
                    <td className="px-5 py-3.5 text-xs text-slate-600 whitespace-nowrap">
                      {formatDateTime(tx.transactionTime)}
                    </td>
                    <td className="px-5 py-3.5">
                      <PaymentStatusBadge status={tx.status} />
                      {tx.failureReason && (
                        <div className="mt-1 text-[11px] text-rose-600">{tx.failureReason}</div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {data.totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-slate-100 px-6 py-3 text-xs text-slate-600">
            <span>
              Page {data.page + 1} of {data.totalPages}
            </span>
            <div className="flex gap-2">
              <button
                type="button"
                disabled={data.page === 0}
                onClick={() => fetchTransactions(data.page - 1)}
                className="rounded-lg border border-slate-200 px-3 py-1.5 disabled:opacity-40"
              >
                Previous
              </button>
              <button
                type="button"
                disabled={data.last}
                onClick={() => fetchTransactions(data.page + 1)}
                className="rounded-lg border border-slate-200 px-3 py-1.5 disabled:opacity-40"
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
