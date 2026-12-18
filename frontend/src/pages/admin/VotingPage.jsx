import React, { useCallback, useEffect, useState } from 'react';
import {
  Award,
  CheckCircle2,
  Lock,
  Plus,
  Trash2,
  UtensilsCrossed,
  Vote,
} from 'lucide-react';
import api from '../../api/client';
import { Modal } from '../../components/Modal';
import { VegBadge, formatDateTime } from '../../components/StatusBadges';

export default function VotingPage() {
  const [polls, setPolls] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  // Create Poll Modal
  const [createOpen, setCreateOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [pollForm, setPollForm] = useState(() => defaultPollForm());

  // Introduce Winner to Menu Modal
  const [introduceModal, setIntroduceModal] = useState(null); // { poll, option }
  const [menuForm, setMenuForm] = useState({
    price: '80',
    category: 'VEG',
    initialQuantity: '40',
    description: '',
    imageUrl: '',
  });

  const loadPolls = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/admin/polls');
      setPolls(data);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load polls');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadPolls();
  }, [loadPolls]);

  const handleCreatePoll = async (e) => {
    e.preventDefault();
    setError('');
    const validOptions = pollForm.options.filter((o) => o.dishName.trim());
    if (!pollForm.title.trim() || validOptions.length < 2) {
      setError('Poll title and at least 2 candidate dishes are required.');
      return;
    }

    setSubmitting(true);
    try {
      await api.post('/admin/polls', {
        title: pollForm.title.trim(),
        description: pollForm.description.trim(),
        startTime: pollForm.startTime,
        endTime: pollForm.endTime,
        publishImmediately: pollForm.publishImmediately,
        options: validOptions.map((o) => ({
          dishName: o.dishName.trim(),
          description: o.description.trim(),
          imageUrl: o.imageUrl.trim(),
        })),
      });
      setCreateOpen(false);
      setPollForm(defaultPollForm());
      setSuccessMsg('New dish voting poll created.');
      await loadPolls();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create poll');
    } finally {
      setSubmitting(false);
    }
  };

  const handleClosePoll = async (pollId) => {
    try {
      await api.patch(`/admin/polls/${pollId}/close`);
      await loadPolls();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to close poll');
    }
  };

  const handlePublishPoll = async (pollId) => {
    try {
      await api.patch(`/admin/polls/${pollId}/publish`);
      await loadPolls();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to publish poll');
    }
  };

  const handleSelectWinner = async (pollId, optionId) => {
    try {
      await api.patch(`/admin/polls/${pollId}/winner`, { winningOptionId: optionId });
      setSuccessMsg('Winning dish recorded. You can now add it to the menu when ready.');
      await loadPolls();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to select winner');
    }
  };

  const openIntroduceModal = (poll, option) => {
    setIntroduceModal({ poll, option });
    setMenuForm({
      price: '80',
      category: 'VEG',
      initialQuantity: '40',
      description: option.description || '',
      imageUrl: option.imageUrl || '',
    });
  };

  const handleIntroduceToMenu = async (e) => {
    e.preventDefault();
    if (!introduceModal) return;
    setSubmitting(true);
    try {
      await api.post(`/admin/polls/${introduceModal.poll.id}/introduce-to-menu`, {
        winningOptionId: introduceModal.option.id,
        price: Number(menuForm.price),
        category: menuForm.category,
        initialQuantity: Number(menuForm.initialQuantity),
        description: menuForm.description.trim(),
        imageUrl: menuForm.imageUrl.trim(),
      });
      setIntroduceModal(null);
      setSuccessMsg(`"${introduceModal.option.dishName}" has been added to today's live menu!`);
      await loadPolls();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to add winning dish to menu');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">New Dish Voting</h1>
          <p className="text-sm text-slate-500">
            Launch student polls for upcoming dishes, review vote results, and explicitly promote winners to the menu.
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setPollForm(defaultPollForm());
            setCreateOpen(true);
          }}
          className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
        >
          <Plus className="h-4 w-4" />
          <span>Start New Voting</span>
        </button>
      </div>

      {successMsg && (
        <div className="flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          <span>{successMsg}</span>
          <button type="button" onClick={() => setSuccessMsg('')} className="text-xs font-semibold">
            Dismiss
          </button>
        </div>
      )}

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="space-y-4">
          <div className="h-48 animate-pulse rounded-2xl border border-slate-200 bg-white" />
        </div>
      ) : polls.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
          <Vote className="mx-auto h-10 w-10 text-slate-300" />
          <h3 className="mt-3 text-base font-semibold text-slate-900">No polls created yet</h3>
          <p className="mt-1 text-sm text-slate-500">Click “Start New Voting” to invite students to vote on new dishes.</p>
        </div>
      ) : (
        <div className="space-y-6">
          {polls.map((poll) => {
            const topVotes = Math.max(0, ...poll.options.map((o) => o.voteCount));
            const selectedWinnerOption = poll.options.find((o) => o.id === poll.winningOptionId);

            return (
              <div
                key={poll.id}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-5"
              >
                <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                  <div>
                    <div className="flex flex-wrap items-center gap-2.5">
                      <h2 className="text-lg font-bold text-slate-900">{poll.title}</h2>
                      <PollBadge status={poll.status} />
                      {poll.introducedDishId && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 border border-emerald-200 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                          <CheckCircle2 className="h-3.5 w-3.5" />
                          Added to Menu
                        </span>
                      )}
                    </div>
                    {poll.description && (
                      <p className="mt-1 text-sm text-slate-600">{poll.description}</p>
                    )}
                    <div className="mt-2 flex flex-wrap gap-4 text-xs text-slate-500">
                      <span>Start: {formatDateTime(poll.startTime)}</span>
                      <span>End: {formatDateTime(poll.endTime)}</span>
                      <span>
                        Participating Students / Total Votes:{' '}
                        <strong className="text-slate-900">{poll.totalVotes}</strong>
                      </span>
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center gap-2 shrink-0">
                    {poll.status === 'DRAFT' && (
                      <button
                        type="button"
                        onClick={() => handlePublishPoll(poll.id)}
                        className="rounded-xl bg-brand-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-brand-700"
                      >
                        Publish Poll
                      </button>
                    )}
                    {poll.status === 'ACTIVE' && (
                      <button
                        type="button"
                        onClick={() => handleClosePoll(poll.id)}
                        className="inline-flex items-center gap-1.5 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2 text-xs font-semibold text-rose-700 hover:bg-rose-100"
                      >
                        <Lock className="h-3.5 w-3.5" />
                        <span>Close Poll</span>
                      </button>
                    )}
                    {selectedWinnerOption && !poll.introducedDishId && (
                      <button
                        type="button"
                        onClick={() => openIntroduceModal(poll, selectedWinnerOption)}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-emerald-700"
                      >
                        <UtensilsCrossed className="h-3.5 w-3.5" />
                        <span>Add Winner to Menu</span>
                      </button>
                    )}
                  </div>
                </div>

                {/* Candidate Dishes */}
                <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-3">
                  {poll.options.map((opt) => {
                    const isLeading = topVotes > 0 && opt.voteCount === topVotes;
                    return (
                      <div
                        key={opt.id}
                        className={`rounded-xl border p-4 transition-all ${
                          opt.winner
                            ? 'border-emerald-400 bg-emerald-50/50 ring-1 ring-emerald-400/30'
                            : isLeading
                            ? 'border-brand-300 bg-brand-50/30'
                            : 'border-slate-200 bg-slate-50/40'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div>
                            <h3 className="text-sm font-bold text-slate-900">{opt.dishName}</h3>
                            <p className="mt-0.5 text-xs text-slate-500">
                              {opt.description || 'Candidate dish'}
                            </p>
                          </div>
                          {opt.winner && (
                            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-600 px-2 py-0.5 text-[10px] font-bold text-white shrink-0">
                              <Award className="h-3 w-3" />
                              WINNER
                            </span>
                          )}
                        </div>

                        <div className="mt-3">
                          <div className="flex items-center justify-between text-xs mb-1">
                            <span className="font-semibold text-slate-800 tabular-nums">
                              {opt.voteCount} votes
                            </span>
                            <span className="text-slate-500 tabular-nums">{opt.percentage}%</span>
                          </div>
                          <div className="h-2 w-full overflow-hidden rounded-full bg-slate-200">
                            <div
                              className={`h-full rounded-full ${
                                opt.winner ? 'bg-emerald-600' : 'bg-brand-500'
                              }`}
                              style={{ width: `${Math.min(100, opt.percentage)}%` }}
                            />
                          </div>
                        </div>

                        {!poll.introducedDishId && (
                          <div className="mt-3 flex justify-end">
                            <button
                              type="button"
                              onClick={() => handleSelectWinner(poll.id, opt.id)}
                              className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition-colors ${
                                opt.winner
                                  ? 'bg-emerald-100 text-emerald-800'
                                  : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                              }`}
                            >
                              {opt.winner ? 'Selected Winner' : 'Select as Winner'}
                            </button>
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Create Poll Modal */}
      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Start New Dish Voting Poll"
        subtitle="Students can cast one vote per poll during the active window."
        maxWidth="max-w-2xl"
      >
        <form onSubmit={handleCreatePoll} className="space-y-4">
          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Poll Title *</label>
            <input
              type="text"
              value={pollForm.title}
              onChange={(e) => setPollForm({ ...pollForm, title: e.target.value })}
              placeholder="e.g. Friday Special Combo Poll"
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Description</label>
            <textarea
              rows={2}
              value={pollForm.description}
              onChange={(e) => setPollForm({ ...pollForm, description: e.target.value })}
              placeholder="Explain what students are voting for..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-sm"
            />
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Start Time *</label>
              <input
                type="datetime-local"
                value={pollForm.startTime}
                onChange={(e) => setPollForm({ ...pollForm, startTime: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">End Time *</label>
              <input
                type="datetime-local"
                value={pollForm.endTime}
                onChange={(e) => setPollForm({ ...pollForm, endTime: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <label className="text-xs font-semibold uppercase text-slate-600">
                Candidate Dishes (min 2)
              </label>
              <button
                type="button"
                onClick={() =>
                  setPollForm({
                    ...pollForm,
                    options: [...pollForm.options, { dishName: '', description: '', imageUrl: '' }],
                  })
                }
                className="text-xs font-semibold text-brand-600 hover:text-brand-700"
              >
                + Add Option
              </button>
            </div>

            {pollForm.options.map((opt, idx) => (
              <div key={idx} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3 space-y-2">
                <div className="flex items-center gap-2">
                  <input
                    type="text"
                    value={opt.dishName}
                    onChange={(e) => {
                      const next = [...pollForm.options];
                      next[idx].dishName = e.target.value;
                      setPollForm({ ...pollForm, options: next });
                    }}
                    placeholder={`Dish Option ${idx + 1} Name *`}
                    className="flex-1 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm"
                  />
                  {pollForm.options.length > 2 && (
                    <button
                      type="button"
                      onClick={() =>
                        setPollForm({
                          ...pollForm,
                          options: pollForm.options.filter((_, i) => i !== idx),
                        })
                      }
                      className="rounded-lg p-1.5 text-rose-500 hover:bg-rose-50"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  )}
                </div>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <input
                    type="text"
                    value={opt.description}
                    onChange={(e) => {
                      const next = [...pollForm.options];
                      next[idx].description = e.target.value;
                      setPollForm({ ...pollForm, options: next });
                    }}
                    placeholder="Short description"
                    className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs"
                  />
                  <input
                    type="url"
                    value={opt.imageUrl}
                    onChange={(e) => {
                      const next = [...pollForm.options];
                      next[idx].imageUrl = e.target.value;
                      setPollForm({ ...pollForm, options: next });
                    }}
                    placeholder="Optional image URL"
                    className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs"
                  />
                </div>
              </div>
            ))}
          </div>

          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={pollForm.publishImmediately}
              onChange={(e) => setPollForm({ ...pollForm, publishImmediately: e.target.checked })}
              className="h-4 w-4 rounded border-slate-300 text-brand-600"
            />
            <span>Publish immediately so students can vote right away</span>
          </label>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setCreateOpen(false)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-xl bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:opacity-50"
            >
              {submitting ? 'Creating...' : 'Create Poll'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Introduce Winner to Menu Modal */}
      <Modal
        open={Boolean(introduceModal)}
        onClose={() => setIntroduceModal(null)}
        title={`Introduce "${introduceModal?.option?.dishName}" to Live Menu`}
        subtitle="Set the price, category, and initial servings for today’s menu."
      >
        <form onSubmit={handleIntroduceToMenu} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Price (₹) *</label>
              <input
                type="number"
                min="1"
                step="0.01"
                value={menuForm.price}
                onChange={(e) => setMenuForm({ ...menuForm, price: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Initial Qty *</label>
              <input
                type="number"
                min="0"
                step="1"
                value={menuForm.initialQuantity}
                onChange={(e) => setMenuForm({ ...menuForm, initialQuantity: e.target.value })}
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Food Type *</label>
            <div className="grid grid-cols-2 gap-2.5">
              {['VEG', 'NON_VEG'].map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setMenuForm({ ...menuForm, category: cat })}
                  className={`flex items-center justify-center gap-2 rounded-xl border py-2 text-sm font-medium ${
                    menuForm.category === cat
                      ? 'border-slate-900 bg-slate-900 text-white'
                      : 'border-slate-200 bg-white text-slate-700'
                  }`}
                >
                  <VegBadge category={cat} showLabel={false} />
                  <span>{cat === 'VEG' ? 'Vegetarian' : 'Non-Vegetarian'}</span>
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold uppercase text-slate-600">Description</label>
            <textarea
              rows={2}
              value={menuForm.description}
              onChange={(e) => setMenuForm({ ...menuForm, description: e.target.value })}
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setIntroduceModal(null)}
              className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-xl bg-emerald-600 px-5 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              {submitting ? 'Adding...' : 'Add to Live Menu'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

function PollBadge({ status }) {
  const styles = {
    ACTIVE: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    CLOSED: 'bg-slate-100 text-slate-700 border-slate-200',
    DRAFT: 'bg-amber-50 text-amber-700 border-amber-200',
  };
  return (
    <span className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${styles[status] || ''}`}>
      {status}
    </span>
  );
}

function defaultPollForm() {
  const now = new Date();
  const inTwoDays = new Date(now.getTime() + 48 * 3600 * 1000);
  const toLocalInput = (d) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  return {
    title: '',
    description: '',
    startTime: toLocalInput(now),
    endTime: toLocalInput(inTwoDays),
    publishImmediately: true,
    options: [
      { dishName: '', description: '', imageUrl: '' },
      { dishName: '', description: '', imageUrl: '' },
    ],
  };
}
