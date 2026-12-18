import { useState } from 'react';
import { CheckCircle2, Vote } from 'lucide-react';
import { studentApi } from '../api/client';

export default function PollSection({ polls, onPollUpdated }) {
  const [submittingId, setSubmittingId] = useState(null);
  const [error, setError] = useState('');

  if (!polls || polls.length === 0) return null;

  const handleVote = async (pollId, optionId) => {
    setError('');
    setSubmittingId(optionId);
    try {
      const updated = await studentApi.voteInPoll(pollId, optionId);
      onPollUpdated(updated);
    } catch (err) {
      setError(err.message || 'Unable to submit vote');
    } finally {
      setSubmittingId(null);
    }
  };

  return (
    <section className="space-y-4">
      {polls.map((poll) => {
        const totalVotes = poll.options.reduce((sum, o) => sum + (o.voteCount ?? 0), 0);
        return (
          <div
            key={poll.id}
            className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6"
          >
            <div className="flex flex-wrap items-start justify-between gap-3 mb-4">
              <div>
                <div className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-orange-600 bg-orange-50 px-2.5 py-1 rounded-full mb-2">
                  <Vote className="w-3.5 h-3.5" />
                  Student Dish Poll
                </div>
                <h2 className="text-lg font-bold text-slate-900">{poll.title}</h2>
                {poll.description && (
                  <p className="text-sm text-slate-600 mt-1">{poll.description}</p>
                )}
              </div>
              {poll.hasVoted && (
                <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-700 bg-emerald-50 border border-emerald-200 px-3 py-1.5 rounded-full">
                  <CheckCircle2 className="w-4 h-4" />
                  Vote Recorded
                </span>
              )}
              {!poll.open && (
                <span className="text-xs font-semibold text-slate-600 bg-slate-100 px-3 py-1.5 rounded-full">
                  Poll Closed
                </span>
              )}
            </div>

            {error && (
              <div className="mb-4 rounded-xl bg-rose-50 border border-rose-200 px-4 py-2.5 text-sm text-rose-700">
                {error}
              </div>
            )}

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {poll.options.map((opt) => {
                const isSelected = poll.votedOptionId === opt.id;
                const pct =
                  poll.hasVoted && poll.showResultsAfterVote && totalVotes > 0
                    ? Math.round(((opt.voteCount ?? 0) / totalVotes) * 100)
                    : null;

                return (
                  <div
                    key={opt.id}
                    className={`rounded-xl border overflow-hidden flex flex-col transition-all ${
                      isSelected
                        ? 'border-orange-500 ring-2 ring-orange-100 bg-orange-50/30'
                        : 'border-slate-200 bg-white'
                    }`}
                  >
                    {opt.imageUrl && (
                      <img
                        src={opt.imageUrl}
                        alt={opt.dishName}
                        className="w-full h-32 object-cover"
                      />
                    )}
                    <div className="p-4 flex-1 flex flex-col justify-between gap-3">
                      <div>
                        <h3 className="font-semibold text-slate-900">{opt.dishName}</h3>
                        {pct !== null && (
                          <div className="mt-2">
                            <div className="flex justify-between text-xs text-slate-600 mb-1">
                              <span>{opt.voteCount} votes</span>
                              <span className="font-semibold">{pct}%</span>
                            </div>
                            <div className="w-full h-2 bg-slate-100 rounded-full overflow-hidden">
                              <div
                                className="h-full bg-orange-500 rounded-full transition-all"
                                style={{ width: `${pct}%` }}
                              />
                            </div>
                          </div>
                        )}
                      </div>

                      <button
                        type="button"
                        disabled={!poll.open || poll.hasVoted || submittingId === opt.id}
                        onClick={() => handleVote(poll.id, opt.id)}
                        className={`w-full py-2 px-3 rounded-lg text-sm font-semibold transition-colors ${
                          isSelected
                            ? 'bg-emerald-600 text-white cursor-default'
                            : !poll.open || poll.hasVoted
                            ? 'bg-slate-100 text-slate-400 cursor-not-allowed'
                            : 'bg-slate-900 text-white hover:bg-orange-600 cursor-pointer'
                        }`}
                      >
                        {isSelected
                          ? 'Voted'
                          : submittingId === opt.id
                          ? 'Submitting...'
                          : poll.hasVoted
                          ? 'Already Voted'
                          : !poll.open
                          ? 'Closed'
                          : 'Vote for Dish'}
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        );
      })}
    </section>
  );
}
