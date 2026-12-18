import { useCallback, useEffect, useState } from 'react';
import { MessageSquare, RefreshCw, Save } from 'lucide-react';
import api from '../../api/client';
import { formatDateTime } from '../../components/StatusBadges';

const STATUS_BADGE = {
  SUBMITTED: 'bg-sky-50 text-sky-700 border-sky-200',
  REVIEWED: 'bg-amber-50 text-amber-800 border-amber-200',
  RESOLVED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
};

export default function AdminSuggestionsPage() {
  const [suggestions, setSuggestions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [drafts, setDrafts] = useState({});
  const [savingId, setSavingId] = useState(null);

  const loadSuggestions = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/admin/suggestions');
      setSuggestions(data || []);
      const nextDrafts = {};
      (data || []).forEach((s) => {
        nextDrafts[s.id] = { status: s.status, adminRemarks: s.adminRemarks || '' };
      });
      setDrafts(nextDrafts);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load suggestions');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadSuggestions();
  }, [loadSuggestions]);

  const handleSave = async (id) => {
    const draft = drafts[id];
    if (!draft) return;
    setSavingId(id);
    setError('');
    try {
      const { data } = await api.patch(`/admin/suggestions/${id}`, draft);
      setSuggestions((prev) => prev.map((s) => (s.id === id ? data : s)));
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to update suggestion');
    } finally {
      setSavingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Student Suggestions &amp; Grievances</h1>
          <p className="text-sm text-slate-500">
            Review student feedback, update resolution status, and post counter remarks.
          </p>
        </div>
        <button type="button" onClick={loadSuggestions} className="btn-secondary text-xs">
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="h-40 animate-pulse rounded-2xl border border-slate-200 bg-white" />
      ) : suggestions.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <MessageSquare className="mx-auto h-10 w-10 text-slate-300" />
          <h3 className="mt-3 text-base font-semibold text-slate-900">No student feedback yet</h3>
        </div>
      ) : (
        <div className="space-y-4">
          {suggestions.map((item) => {
            const draft = drafts[item.id] || { status: item.status, adminRemarks: '' };
            return (
              <div key={item.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="font-semibold text-slate-900">{item.categoryLabel || item.category}</span>
                    <span className="ml-2 text-xs text-slate-500">
                      by {item.studentName} ({item.studentRegistrationNumber}) · {formatDateTime(item.createdAt)}
                    </span>
                  </div>
                  <span
                    className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                      STATUS_BADGE[item.status] || 'bg-slate-100 text-slate-700'
                    }`}
                  >
                    {item.status}
                  </span>
                </div>

                {item.relatedDishName && (
                  <p className="text-xs font-semibold text-brand-700">Related Dish: {item.relatedDishName}</p>
                )}

                <p className="text-sm text-slate-700 whitespace-pre-line">{item.message}</p>

                <div className="pt-3 border-t border-slate-100 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center">
                  <select
                    value={draft.status}
                    onChange={(e) =>
                      setDrafts((prev) => ({
                        ...prev,
                        [item.id]: { ...draft, status: e.target.value },
                      }))
                    }
                    className="rounded-xl border border-slate-200 px-3 py-2 text-xs font-semibold bg-white"
                  >
                    <option value="SUBMITTED">SUBMITTED</option>
                    <option value="REVIEWED">REVIEWED</option>
                    <option value="RESOLVED">RESOLVED</option>
                  </select>

                  <input
                    type="text"
                    placeholder="Add admin response / remarks..."
                    value={draft.adminRemarks}
                    onChange={(e) =>
                      setDrafts((prev) => ({
                        ...prev,
                        [item.id]: { ...draft, adminRemarks: e.target.value },
                      }))
                    }
                    className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-xs"
                  />

                  <button
                    type="button"
                    disabled={savingId === item.id}
                    onClick={() => handleSave(item.id)}
                    className="btn-primary py-2 text-xs"
                  >
                    <Save className="h-3.5 w-3.5" />
                    {savingId === item.id ? 'Saving...' : 'Update'}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
