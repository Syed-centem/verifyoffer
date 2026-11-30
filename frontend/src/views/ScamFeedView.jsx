import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { Search, ThumbsUp, Plus, X, CheckCircle2, Clock, ShieldAlert, Users } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

const SCAM_CATEGORIES = [
  { value: 'FEE_SCAM', label: 'Fee traps', accent: 'bg-red-500', tint: 'text-red-700 bg-red-50 border-red-200' },
  { value: 'IMPERSONATION', label: 'Impersonation', accent: 'bg-amber-500', tint: 'text-amber-800 bg-amber-50 border-amber-200' },
  { value: 'GHOST_JOB', label: 'Ghost jobs', accent: 'bg-indigo-500', tint: 'text-indigo-700 bg-indigo-50 border-indigo-200' },
  { value: 'DATA_HARVESTING', label: 'Data harvesting', accent: 'bg-slate-700', tint: 'text-slate-700 bg-slate-100 border-slate-200' },
];

export default function ScamFeedView({ draftReport = null, onConsumeDraft }) {
  const { isAuthenticated, setAuthModalOpen, refreshProfile } = useAuth();
  const [reports, setReports] = useState([]);
  const [allReportsSnapshot, setAllReportsSnapshot] = useState([]);
  const [loading, setLoading] = useState(true);
  const [query, setQuery] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [scamTypeFilter, setScamTypeFilter] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [submitBanner, setSubmitBanner] = useState('');

  const [form, setForm] = useState({
    targetDomain: '',
    recruiterContact: '',
    scamType: 'FEE_SCAM',
    description: '',
    redactedEvidenceText: '',
  });
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');

  useEffect(() => {
    if (draftReport) {
      setForm({
        targetDomain: draftReport.targetDomain || '',
        recruiterContact: draftReport.recruiterContact || '',
        scamType: draftReport.scamType || 'FEE_SCAM',
        description: draftReport.description || '',
        redactedEvidenceText: draftReport.redactedEvidenceText || '',
      });
      setFormError('');
      setModalOpen(true);
      onConsumeDraft?.();
    }
  }, [draftReport]);

  useEffect(() => {
    const t = setTimeout(() => setDebouncedQuery(query), 280);
    return () => clearTimeout(t);
  }, [query]);

  const fetchReports = async () => {
    setLoading(true);
    try {
      const params = {};
      if (debouncedQuery) params.q = debouncedQuery;
      if (scamTypeFilter) params.scamType = scamTypeFilter;
      const { data } = await api.get('/scams/search', { params });
      setReports(data);
      if (!debouncedQuery && !scamTypeFilter) {
        setAllReportsSnapshot(data);
      }
    } catch {
      // Handled globally
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReports();
  }, [debouncedQuery, scamTypeFilter]);

  const handleVote = async (reportId) => {
    if (!isAuthenticated) {
      setAuthModalOpen(true);
      return;
    }
    try {
      const { data } = await api.post(`/scams/${reportId}/vote`);
      setReports((prev) => prev.map((r) => (r.id === reportId ? data : r)));
    } catch {
      // Handled globally
    }
  };

  const handleOpenReportModal = () => {
    setFormError('');
    setModalOpen(true);
  };

  const handleSubmitReport = async (e) => {
    e.preventDefault();
    setFormError('');
    setSubmitting(true);
    try {
      const { data } = await api.post('/scams', form);
      setModalOpen(false);
      setForm({
        targetDomain: '',
        recruiterContact: '',
        scamType: 'FEE_SCAM',
        description: '',
        redactedEvidenceText: '',
      });
      setSubmitBanner(
        `Reported ${data.targetDomain} to the Scam Ledger (${data.reportCount} report${data.reportCount > 1 ? 's' : ''} logged).`
      );
      await fetchReports();
      if (isAuthenticated) {
        await refreshProfile();
      }
    } catch (err) {
      setFormError(err.response?.data?.message || 'Failed to submit report');
    } finally {
      setSubmitting(false);
    }
  };

  const totalBase = Math.max(1, allReportsSnapshot.length);

  return (
    <div className="space-y-6">
      {/* Header Banner */}
      <div className="hero-canvas rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden border border-slate-800">
        <div className="hero-dots absolute inset-0 opacity-50 pointer-events-none" />
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <div className="inline-flex items-center gap-1.5 text-xs font-medium text-red-300 mb-2">
              <ShieldAlert className="w-3.5 h-3.5" />
              <span>Crowd-verified intelligence · SHA-256 deduplicated</span>
            </div>
            <h1 className="font-serif text-3xl sm:text-4xl font-medium tracking-tight">
              Scam Intelligence Ledger
            </h1>
            <p className="text-sm text-slate-300 mt-1.5 max-w-2xl">
              Explore community-confirmed fake domains, upfront-fee UPI traps, and impersonating HR contacts with anti-brigading consensus.
            </p>
          </div>

          <motion.button
            whileHover={{ scale: 1.02 }}
            whileTap={{ scale: 0.97 }}
            onClick={handleOpenReportModal}
            className="inline-flex items-center justify-center gap-2 px-5 py-3 rounded-xl text-sm font-semibold bg-white text-slate-900 hover:bg-slate-100 shadow-sm transition shrink-0"
          >
            <Plus className="w-4 h-4" />
            <span>Report scam recruiter</span>
          </motion.button>
        </div>
      </div>

      {/* Interactive Threat Vector Bento Strip */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3.5">
        {SCAM_CATEGORIES.map((cat) => {
          const count = allReportsSnapshot.filter((r) => r.scamType === cat.value).length;
          const pct = Math.round((count / totalBase) * 100);
          const selected = scamTypeFilter === cat.value;
          return (
            <button
              key={cat.value}
              type="button"
              onClick={() => setScamTypeFilter(selected ? '' : cat.value)}
              className={`bento-card bento-card-hover rounded-2xl p-4 text-left transition ${
                selected ? 'ring-2 ring-indigo-600 border-indigo-600' : ''
              }`}
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-600">{cat.label}</span>
                <span className="font-mono tabular-nums text-lg font-bold text-slate-900">{count}</span>
              </div>
              <div className="h-1.5 rounded-full bg-slate-100 overflow-hidden mt-3">
                <motion.div
                  initial={{ width: 0 }}
                  animate={{ width: `${pct}%` }}
                  className={`h-full rounded-full ${cat.accent}`}
                />
              </div>
              <div className="text-[11px] text-slate-400 mt-1.5">
                {selected ? 'Click to clear filter' : `${pct}% of reports · Click to filter`}
              </div>
            </button>
          );
        })}
      </div>

      {submitBanner && (
        <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center justify-between gap-2">
          <span>{submitBanner}</span>
          <button onClick={() => setSubmitBanner('')} className="text-emerald-700 hover:text-emerald-950">
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      {/* Search Bar */}
      <div className="bento-card rounded-2xl p-3.5 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search fake domain, UPI ID, phone, or scam pattern..."
            className="w-full pl-10 pr-4 py-2.5 text-sm rounded-xl bg-slate-50 focus:bg-white border border-slate-200 text-slate-900 placeholder:text-slate-400 focus:outline-none focus:border-indigo-500 transition"
          />
        </div>
        {scamTypeFilter && (
          <button
            onClick={() => setScamTypeFilter('')}
            className="px-3.5 py-2 rounded-xl text-xs font-semibold bg-slate-100 hover:bg-slate-200 text-slate-700 transition"
          >
            Reset filter
          </button>
        )}
      </div>

      {/* Report Cards */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {[1, 2, 3, 4].map((n) => (
            <div key={n} className="bento-card rounded-2xl p-5 h-44 animate-pulse" />
          ))}
        </div>
      ) : reports.length === 0 ? (
        <div className="bento-card rounded-2xl p-10 text-center text-slate-500 text-sm">
          No reports match your search criteria.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {reports.map((r, idx) => {
            const verified = r.status === 'VERIFIED_SCAM';
            return (
              <motion.div
                key={r.id}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: Math.min(idx * 0.03, 0.25) }}
                className="bento-card bento-card-hover rounded-2xl p-5 flex flex-col justify-between gap-4"
              >
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="font-mono text-sm font-bold text-slate-900">
                          {r.targetDomain}
                        </span>
                        <span className="px-2 py-0.5 text-[11px] font-medium rounded-md bg-slate-100 text-slate-700 border border-slate-200">
                          {r.scamType.replace('_', ' ')}
                        </span>
                      </div>
                      <div className="font-mono text-xs text-slate-500 mt-1 break-all">
                        {r.recruiterContact}
                      </div>
                    </div>

                    <span
                      className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold border shrink-0 ${
                        verified
                          ? 'bg-red-50 text-red-700 border-red-200'
                          : 'bg-amber-50 text-amber-800 border-amber-200'
                      }`}
                    >
                      {verified ? <CheckCircle2 className="w-3 h-3" /> : <Clock className="w-3 h-3" />}
                      {verified ? 'Verified scam' : 'Pending'}
                    </span>
                  </div>

                  <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">
                    {r.description}
                  </p>
                </div>

                <div className="pt-3 border-t border-slate-100 flex items-center justify-between gap-3">
                  <div className="flex items-center gap-3 text-[11px] text-slate-500 font-mono">
                    <span className="inline-flex items-center gap-1">
                      <Users className="w-3.5 h-3.5 text-indigo-500" />
                      {r.reportCount} report{r.reportCount > 1 ? 's' : ''}
                    </span>
                    <span>#{r.evidenceHash?.slice(0, 8)}</span>
                  </div>

                  <motion.button
                    whileTap={{ scale: 0.92 }}
                    onClick={() => handleVote(r.id)}
                    disabled={r.alreadyVoted}
                    className={`inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl text-xs font-semibold transition border ${
                      r.alreadyVoted
                        ? 'bg-emerald-50 text-emerald-700 border-emerald-200 cursor-default'
                        : 'bg-white hover:bg-indigo-50 text-slate-700 hover:text-indigo-700 border-slate-200 hover:border-indigo-200'
                    }`}
                  >
                    <ThumbsUp className="w-3.5 h-3.5" />
                    <span className="tabular-nums">
                      {r.alreadyVoted ? 'Confirmed' : 'Confirm'} ({r.upvotes})
                    </span>
                  </motion.button>
                </div>
              </motion.div>
            );
          })}
        </div>
      )}

      {/* Submit Report Modal */}
      <AnimatePresence>
        {modalOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/50 backdrop-blur-sm"
          >
            <motion.div
              initial={{ opacity: 0, scale: 0.96 }}
              animate={{ opacity: 1, scale: 1 }}
              exit={{ opacity: 0, scale: 0.96 }}
              className="w-full max-w-lg bg-white border border-slate-200 rounded-2xl p-6 shadow-elevated relative"
            >
              <button
                onClick={() => setModalOpen(false)}
                className="absolute top-4 right-4 text-slate-400 hover:text-slate-700 p-1 rounded-lg hover:bg-slate-100"
              >
                <X className="w-4 h-4" />
              </button>

              <h2 className="text-lg font-bold text-slate-900 mb-2">Report a suspicious recruiter</h2>
              {!isAuthenticated && (
                <div className="mb-3 p-2.5 rounded-xl bg-slate-50 border border-slate-200 text-[11px] text-slate-600 flex items-center justify-between gap-2">
                  <span>Submitting as guest (pending review). Sign in to earn +10 Trust points.</span>
                  <button
                    type="button"
                    onClick={() => setAuthModalOpen(true)}
                    className="font-semibold text-indigo-600 hover:text-indigo-800 shrink-0"
                  >
                    Sign in
                  </button>
                </div>
              )}

              {formError && (
                <div className="mb-3 p-3 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs">
                  {formError}
                </div>
              )}

              <form onSubmit={handleSubmitReport} className="space-y-3.5">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Domain or sender</label>
                    <input
                      required
                      value={form.targetDomain}
                      onChange={(e) => setForm({ ...form, targetDomain: e.target.value })}
                      placeholder="infosys-careers-india.com"
                      className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900 font-mono"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Category</label>
                    <select
                      value={form.scamType}
                      onChange={(e) => setForm({ ...form, scamType: e.target.value })}
                      className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900"
                    >
                      <option value="FEE_SCAM">Fee scam</option>
                      <option value="IMPERSONATION">Brand impersonation</option>
                      <option value="GHOST_JOB">Ghost posting</option>
                      <option value="DATA_HARVESTING">Data harvesting</option>
                    </select>
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Recruiter email, UPI ID, or job URL
                  </label>
                  <input
                    required
                    value={form.recruiterContact}
                    onChange={(e) => setForm({ ...form, recruiterContact: e.target.value })}
                    placeholder="hr@fake-domain.in | UPI: scammer@ybl"
                    className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900 font-mono"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Incident details (15+ chars; redact your personal info)
                  </label>
                  <textarea
                    required
                    minLength={15}
                    rows={3}
                    value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })}
                    placeholder="Asked for ₹12,000 refundable laptop deposit via UPI within 2 hours..."
                    className="w-full p-3 text-sm rounded-xl bg-white border border-slate-300 text-slate-900"
                  />
                </div>

                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full py-2.5 rounded-xl text-sm font-semibold bg-[#0B1221] hover:bg-slate-800 text-white transition"
                >
                  {submitting ? 'Hashing & submitting...' : 'Submit report (+10 Trust)'}
                </button>
              </form>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
