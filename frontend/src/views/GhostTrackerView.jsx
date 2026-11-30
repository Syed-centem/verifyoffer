import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { Search, Plus, X, CheckCircle2, Clock, Ghost, ChevronDown, ChevronUp, TrendingUp } from 'lucide-react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  CartesianGrid,
  Legend,
} from 'recharts';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function GhostTrackerView() {
  const { isAuthenticated, setAuthModalOpen, refreshProfile } = useAuth();
  const [leaderboard, setLeaderboard] = useState([]);
  const [allLogs, setAllLogs] = useState([]);
  const [expandedCompany, setExpandedCompany] = useState(null);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);

  const [form, setForm] = useState({
    companyName: '',
    jobTitle: '',
    jobPortal: 'LinkedIn',
    daysOpen: 90,
    gotResponse: false,
  });
  const [submitting, setSubmitting] = useState(false);

  const fetchData = async (q = '', signal = undefined) => {
    setLoading(true);
    try {
      const [lbRes, logsRes] = await Promise.all([
        api.get('/ghost-jobs/leaderboard', { params: q ? { q } : {}, signal }),
        api.get('/ghost-jobs/logs', { signal }),
      ]);
      setLeaderboard(lbRes.data);
      setAllLogs(logsRes.data);
    } catch {
      // Handled globally or aborted on cleanup
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const controller = new AbortController();
    const delay = search ? 250 : 0;
    const t = setTimeout(() => fetchData(search, controller.signal), delay);
    return () => {
      clearTimeout(t);
      controller.abort();
    };
  }, [search]);

  const handleOpenModal = () => {
    if (!isAuthenticated) {
      setAuthModalOpen(true);
      return;
    }
    setModalOpen(true);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await api.post('/ghost-jobs', {
        ...form,
        daysOpen: Number(form.daysOpen),
      });
      setModalOpen(false);
      setForm({
        companyName: '',
        jobTitle: '',
        jobPortal: 'LinkedIn',
        daysOpen: 90,
        gotResponse: false,
      });
      await fetchData(search);
      await refreshProfile();
    } catch {
      // Handled globally
    } finally {
      setSubmitting(false);
    }
  };

  const chartData = leaderboard.slice(0, 8).map((c) => ({
    name: c.companyName.split(' ')[0],
    'Ghost rate %': c.ghostJobRate,
    'Response %': c.responseRate,
  }));

  const highestGhost = leaderboard[0];
  const bestResponder = [...leaderboard].sort((a, b) => b.responseRate - a.responseRate)[0];

  return (
    <div className="space-y-6">
      {/* Header Banner */}
      <div className="hero-canvas rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden border border-slate-800">
        <div className="hero-dots absolute inset-0 opacity-50 pointer-events-none" />
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <div className="inline-flex items-center gap-1.5 text-xs font-medium text-amber-300 mb-2">
              <Ghost className="w-3.5 h-3.5" />
              <span>Candidate transparency telemetry</span>
            </div>
            <h1 className="font-serif text-3xl sm:text-4xl font-medium tracking-tight">
              Ghost-Posting Tracker
            </h1>
            <p className="text-sm text-slate-300 mt-1.5 max-w-2xl">
              Compare company interview response rates and spot evergreen postings open 90+ days with zero hiring movement.
            </p>
          </div>

          <motion.button
            whileHover={{ scale: 1.02 }}
            whileTap={{ scale: 0.97 }}
            onClick={handleOpenModal}
            className="inline-flex items-center justify-center gap-2 px-5 py-3 rounded-xl text-sm font-semibold bg-amber-400 hover:bg-amber-300 text-slate-950 shadow-sm transition shrink-0"
          >
            <Plus className="w-4 h-4" />
            <span>Log outcome (10s)</span>
          </motion.button>
        </div>
      </div>

      {/* Summary Bento Row */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="bento-card rounded-2xl p-5">
          <div className="text-xs font-medium text-slate-500">Highest ghost rate</div>
          <div className="mt-1.5 flex items-baseline justify-between">
            <span className="text-base font-bold text-slate-900 truncate">
              {highestGhost ? highestGhost.companyName : '—'}
            </span>
            <span className="font-mono tabular-nums text-xl font-bold text-amber-600">
              {highestGhost ? `${highestGhost.ghostJobRate}%` : '—'}
            </span>
          </div>
          <div className="text-[11px] text-slate-400 mt-1">
            {highestGhost ? `Avg ${highestGhost.avgDaysOpen} days open` : ''}
          </div>
        </div>

        <div className="bento-card rounded-2xl p-5">
          <div className="text-xs font-medium text-slate-500">Fastest responder</div>
          <div className="mt-1.5 flex items-baseline justify-between">
            <span className="text-base font-bold text-slate-900 truncate">
              {bestResponder ? bestResponder.companyName : '—'}
            </span>
            <span className="font-mono tabular-nums text-xl font-bold text-emerald-700">
              {bestResponder ? `${bestResponder.responseRate}%` : '—'}
            </span>
          </div>
          <div className="text-[11px] text-slate-400 mt-1">
            {bestResponder ? `Top portal: ${bestResponder.topPortal}` : ''}
          </div>
        </div>

        <div className="bento-card rounded-2xl p-5">
          <div className="text-xs font-medium text-slate-500">Logged candidate outcomes</div>
          <div className="mt-1.5 flex items-baseline justify-between">
            <span className="text-base font-bold text-slate-900">Community dataset</span>
            <span className="font-mono tabular-nums text-xl font-bold text-indigo-600">
              {allLogs.length}
            </span>
          </div>
          <div className="text-[11px] text-slate-400 mt-1">
            Click any company row below to inspect logs
          </div>
        </div>
      </div>

      {/* Chart */}
      <div className="bento-card rounded-2xl p-5 sm:p-6">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-2">
            <TrendingUp className="w-4 h-4 text-indigo-600" />
            <h2 className="text-sm font-bold text-slate-900">
              Ghost-job rate vs. candidate response rate (%)
            </h2>
          </div>
          <span className="text-xs text-slate-500">Live aggregated metrics</span>
        </div>

        <div className="h-72 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData} margin={{ top: 10, right: 16, left: -12, bottom: 5 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
              <XAxis dataKey="name" stroke="#64748B" fontSize={12} />
              <YAxis stroke="#64748B" fontSize={12} domain={[0, 100]} />
              <Tooltip
                contentStyle={{
                  backgroundColor: '#FFFFFF',
                  border: '1px solid #E2E8F0',
                  borderRadius: '12px',
                  fontSize: '12px',
                }}
              />
              <Legend wrapperStyle={{ fontSize: '12px' }} />
              <Bar dataKey="Ghost rate %" fill="#D97706" radius={[6, 6, 0, 0]} />
              <Bar dataKey="Response %" fill="#059669" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Interactive Expandable Leaderboard */}
      <div className="bento-card rounded-2xl overflow-hidden">
        <div className="p-4 border-b border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h3 className="text-sm font-bold text-slate-900">Employer transparency leaderboard</h3>
            <p className="text-xs text-slate-500">Select a row to view individual candidate logs</p>
          </div>
          <div className="relative w-full sm:w-64">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Filter company..."
              className="w-full pl-9 pr-3 py-2 text-xs rounded-xl bg-slate-50 focus:bg-white border border-slate-200 text-slate-900 focus:outline-none focus:border-indigo-500"
            />
          </div>
        </div>

        <div className="divide-y divide-slate-100">
          {loading ? (
            <div className="p-8 text-center text-sm text-slate-500">Loading metrics...</div>
          ) : leaderboard.length === 0 ? (
            <div className="p-8 text-center text-sm text-slate-500">No companies match your search.</div>
          ) : (
            leaderboard.map((row) => {
              const isOpen = expandedCompany === row.companyName;
              const companyLogs = allLogs.filter(
                (l) => l.companyName.toLowerCase() === row.companyName.toLowerCase()
              );

              return (
                <div key={row.companyName}>
                  <button
                    type="button"
                    onClick={() => setExpandedCompany(isOpen ? null : row.companyName)}
                    className="w-full px-5 py-4 grid grid-cols-2 md:grid-cols-6 items-center gap-3 text-left hover:bg-slate-50/80 transition"
                  >
                    <div className="col-span-2">
                      <div className="flex items-center gap-1.5">
                        <span className="font-semibold text-sm text-slate-900">{row.companyName}</span>
                        {row.isVerified && (
                          <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
                        )}
                      </div>
                      <div className="font-mono text-[11px] text-slate-500">{row.officialDomain}</div>
                    </div>

                    <div>
                      <div className="text-[10px] text-slate-400 uppercase">Ghost score</div>
                      <span
                        className={`inline-block mt-0.5 font-mono tabular-nums font-semibold px-2 py-0.5 rounded text-xs ${
                          row.ghostJobRate >= 60
                            ? 'bg-red-50 text-red-700'
                            : row.ghostJobRate >= 30
                            ? 'bg-amber-50 text-amber-800'
                            : 'bg-emerald-50 text-emerald-700'
                        }`}
                      >
                        {row.ghostJobRate}%
                      </span>
                    </div>

                    <div>
                      <div className="text-[10px] text-slate-400 uppercase">Response</div>
                      <div className="font-mono tabular-nums text-xs font-semibold text-emerald-700 mt-0.5">
                        {row.responseRate}%
                      </div>
                    </div>

                    <div className="hidden md:block">
                      <div className="text-[10px] text-slate-400 uppercase">Avg days open</div>
                      <div className="font-mono tabular-nums text-xs text-slate-700 mt-0.5">
                        {row.avgDaysOpen}d · {row.topPortal}
                      </div>
                    </div>

                    <div className="flex items-center justify-end gap-2 text-xs text-slate-500">
                      <span className="font-mono tabular-nums">{row.totalApplications} logs</span>
                      {isOpen ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                    </div>
                  </button>

                  <AnimatePresence>
                    {isOpen && (
                      <motion.div
                        initial={{ opacity: 0, height: 0 }}
                        animate={{ opacity: 1, height: 'auto' }}
                        exit={{ opacity: 0, height: 0 }}
                        className="overflow-hidden bg-slate-50/70 border-t border-slate-100"
                      >
                        <div className="p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2.5">
                          {companyLogs.map((logItem) => (
                            <div
                              key={logItem.id}
                              className="p-3 rounded-xl bg-white border border-slate-200 text-xs space-y-1"
                            >
                              <div className="flex items-center justify-between gap-2">
                                <span className="font-semibold text-slate-900 truncate">
                                  {logItem.jobTitle}
                                </span>
                                <span
                                  className={`px-1.5 py-0.5 rounded text-[10px] font-semibold ${
                                    logItem.gotResponse
                                      ? 'bg-emerald-100 text-emerald-800'
                                      : 'bg-amber-100 text-amber-800'
                                  }`}
                                >
                                  {logItem.gotResponse ? 'Replied' : 'Ghosted'}
                                </span>
                              </div>
                              <div className="flex items-center justify-between text-[11px] font-mono text-slate-500">
                                <span>{logItem.jobPortal}</span>
                                <span className="inline-flex items-center gap-1">
                                  <Clock className="w-3 h-3" /> {logItem.daysOpen}d
                                </span>
                              </div>
                            </div>
                          ))}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
              );
            })
          )}
        </div>
      </div>

      {/* Log Outcome Modal */}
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
              className="w-full max-w-md bg-white border border-slate-200 rounded-2xl p-6 shadow-elevated relative"
            >
              <button
                onClick={() => setModalOpen(false)}
                className="absolute top-4 right-4 text-slate-400 hover:text-slate-700 p-1 rounded-lg hover:bg-slate-100"
              >
                <X className="w-4 h-4" />
              </button>

              <h2 className="text-lg font-bold text-slate-900 mb-4">Log application outcome</h2>

              <form onSubmit={handleSubmit} className="space-y-3.5">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Company name</label>
                  <input
                    required
                    value={form.companyName}
                    onChange={(e) => setForm({ ...form, companyName: e.target.value })}
                    placeholder="e.g. Accenture"
                    className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Job title</label>
                  <input
                    required
                    value={form.jobTitle}
                    onChange={(e) => setForm({ ...form, jobTitle: e.target.value })}
                    placeholder="e.g. Associate Software Engineer"
                    className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900"
                  />
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Portal</label>
                    <select
                      value={form.jobPortal}
                      onChange={(e) => setForm({ ...form, jobPortal: e.target.value })}
                      className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900"
                    >
                      <option value="LinkedIn">LinkedIn</option>
                      <option value="Naukri">Naukri</option>
                      <option value="Indeed">Indeed</option>
                      <option value="Internshala">Internshala</option>
                      <option value="Wellfound">Wellfound</option>
                      <option value="Unstop">Unstop</option>
                      <option value="Company Portal">Company Portal</option>
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Days open</label>
                    <input
                      type="number"
                      min={1}
                      max={999}
                      required
                      value={form.daysOpen}
                      onChange={(e) => setForm({ ...form, daysOpen: e.target.value })}
                      className="w-full px-3 py-2 text-sm rounded-xl bg-white border border-slate-300 text-slate-900 font-mono"
                    />
                  </div>
                </div>

                <label className="flex items-center gap-2.5 p-3 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={form.gotResponse}
                    onChange={(e) => setForm({ ...form, gotResponse: e.target.checked })}
                    className="rounded border-slate-300 text-indigo-600"
                  />
                  <span className="text-xs text-slate-700">
                    I received an interview or human recruiter response
                  </span>
                </label>

                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full py-2.5 rounded-xl text-sm font-semibold bg-[#0B1221] hover:bg-slate-800 text-white transition"
                >
                  {submitting ? 'Saving...' : 'Submit outcome (+5 Trust)'}
                </button>
              </form>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
