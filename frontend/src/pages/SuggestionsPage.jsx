import { useEffect, useState } from 'react';
import {
  MessageSquarePlus,
  Send,
  CheckCircle2,
  AlertCircle,
  Loader2,
  MessageSquare
} from 'lucide-react';
import { apiRequest } from '../api/client';

const CATEGORIES = [
  { value: 'FOOD_QUALITY', label: 'Food Quality Complaint' },
  { value: 'NEW_DISH_SUGGESTION', label: 'Suggestion for New Dish' },
  { value: 'PRICING_SUGGESTION', label: 'Pricing Suggestion' },
  { value: 'SERVICE_GRIEVANCE', label: 'Service-Related Grievance' },
  { value: 'GENERAL_FEEDBACK', label: 'General Feedback' }
];

const STATUS_BADGE = {
  SUBMITTED: 'bg-sky-50 text-sky-700',
  UNDER_REVIEW: 'bg-amber-50 text-amber-800',
  RESOLVED: 'bg-emerald-50 text-emerald-700'
};

export default function SuggestionsPage() {
  const [menuItems, setMenuItems] = useState([]);
  const [suggestions, setSuggestions] = useState([]);
  const [loading, setLoading] = useState(true);

  const [category, setCategory] = useState('FOOD_QUALITY');
  const [relatedDishId, setRelatedDishId] = useState('');
  const [description, setDescription] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const todayFormatted = new Date().toLocaleDateString('en-IN', {
    day: 'numeric',
    month: 'short',
    year: 'numeric'
  });

  useEffect(() => {
    let active = true;
    const loadData = async () => {
      try {
        const [menuData, suggestionData] = await Promise.all([
          apiRequest('/menu'),
          apiRequest('/student/suggestions')
        ]);
        if (!active) return;
        setMenuItems(menuData || []);
        setSuggestions(suggestionData || []);
      } catch (err) {
        if (active) setError(err.message || 'Failed to load suggestions.');
      } finally {
        if (active) setLoading(false);
      }
    };
    loadData();
    return () => {
      active = false;
    };
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (description.trim().length < 5) {
      setError('Please enter at least 5 characters describing your suggestion or grievance.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await apiRequest('/student/suggestions', {
        method: 'POST',
        body: JSON.stringify({
          category,
          relatedDishId: relatedDishId ? Number(relatedDishId) : null,
          description: description.trim()
        })
      });
      setSuggestions((prev) => [created, ...prev]);
      setDescription('');
      setRelatedDishId('');
      setSuccess('Thank you! Your submission has been recorded for canteen review.');
    } catch (err) {
      setError(err.message || 'Could not submit feedback.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="grid gap-6 lg:grid-cols-12">
      <div className="lg:col-span-5">
        <div className="card p-6">
          <div className="mb-4 flex items-center gap-2.5">
            <div className="rounded-xl bg-brand-50 p-2 text-brand-600">
              <MessageSquarePlus className="h-5 w-5" />
            </div>
            <div>
              <h1 className="text-lg font-bold text-slate-900">Suggestions &amp; Grievances</h1>
              <p className="text-xs text-slate-500">Submission Date: {todayFormatted}</p>
            </div>
          </div>

          {success && (
            <div className="mb-4 flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-sm text-emerald-800">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{success}</span>
            </div>
          )}

          {error && (
            <div className="mb-4 flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 p-3.5 text-sm text-rose-700">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700" htmlFor="category">
                Category
              </label>
              <select
                id="category"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="input-field"
              >
                {CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700" htmlFor="relatedDish">
                Related Dish (Optional)
              </label>
              <select
                id="relatedDish"
                value={relatedDishId}
                onChange={(e) => setRelatedDishId(e.target.value)}
                className="input-field"
              >
                <option value="">Not specific to a dish</option>
                {menuItems.map((dish) => (
                  <option key={dish.id} value={dish.id}>
                    {dish.name} ({dish.category})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700" htmlFor="description">
                Description / Message
              </label>
              <textarea
                id="description"
                rows={4}
                value={description}
                onChange={(e) => {
                  setDescription(e.target.value);
                  setError('');
                }}
                placeholder="Share your feedback, dish idea, or issue clearly..."
                className="input-field resize-y"
              />
            </div>

            <button type="submit" disabled={submitting} className="btn-primary w-full">
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
              {submitting ? 'Submitting...' : 'Submit Feedback'}
            </button>
          </form>
        </div>
      </div>

      <div className="lg:col-span-7 space-y-4">
        <div>
          <h2 className="text-lg font-bold text-slate-900">Your Previous Submissions</h2>
          <p className="text-xs text-slate-500">
            Track status updates as canteen administrators review your feedback.
          </p>
        </div>

        {loading ? (
          <div className="card flex min-h-[220px] items-center justify-center">
            <Loader2 className="h-6 w-6 animate-spin text-brand-600" />
          </div>
        ) : suggestions.length === 0 ? (
          <div className="card flex flex-col items-center justify-center px-6 py-12 text-center">
            <div className="mb-3 rounded-2xl bg-slate-100 p-3 text-slate-500">
              <MessageSquare className="h-6 w-6" />
            </div>
            <p className="text-sm font-semibold text-slate-800">No submissions yet</p>
            <p className="mt-1 text-xs text-slate-500">
              Use the form on the left to submit a suggestion or grievance.
            </p>
          </div>
        ) : (
          <div className="space-y-3">
            {suggestions.map((item) => (
              <div key={item.id} className="card p-5 space-y-2.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-sm font-semibold text-slate-900">
                    {item.categoryLabel || item.category}
                  </span>
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                      STATUS_BADGE[item.status] || 'bg-slate-100 text-slate-700'
                    }`}
                  >
                    {item.status.replace('_', ' ')}
                  </span>
                </div>

                {item.relatedDishName && (
                  <p className="text-xs font-medium text-brand-700">
                    Related Dish: {item.relatedDishName}
                  </p>
                )}

                <p className="text-sm text-slate-700 whitespace-pre-line">{item.description}</p>

                {item.adminRemarks && (
                  <div className="rounded-xl bg-slate-50 p-3 text-xs text-slate-600 border border-slate-100">
                    <span className="font-semibold text-slate-800">Admin Response: </span>
                    {item.adminRemarks}
                  </div>
                )}

                <p className="text-xs text-slate-400">
                  Submitted on{' '}
                  {new Date(item.createdAt).toLocaleString('en-IN', {
                    day: 'numeric',
                    month: 'short',
                    year: 'numeric',
                    hour: '2-digit',
                    minute: '2-digit'
                  })}
                </p>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
