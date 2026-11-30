import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { ShieldCheck, Check, X, Scale } from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import api from '../api/client';

const PIE_COLORS = ['#DC2626', '#D97706', '#059669'];

export default function AdminConsoleView() {
  const [analytics, setAnalytics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [companyForm, setCompanyForm] = useState({
    companyName: '',
    officialDomain: '',
    cinNumber: '',
    industry: 'Technology',
  });
  const [whitelistMsg, setWhitelistMsg] = useState('');

  const fetchAnalytics = async () => {
    setLoading(true);
    try {
      const { data } = await api.get('/admin/analytics');
      setAnalytics(data);
    } catch {
      // Handled globally
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAnalytics();
  }, []);

  const handleModerate = async (reportId, status) => {
    try {
      await api.patch(`/admin/reports/${reportId}/moderate`, { status });
      await fetchAnalytics();
    } catch {
      // Handled globally
    }
  };

  const handleWhitelist = async (e) => {
    e.preventDefault();
    setWhitelistMsg('');
    try {
      const { data } = await api.post('/admin/companies/whitelist', companyForm);
      setWhitelistMsg(`Added ${data.companyName} (${data.officialDomain}) to verified registry.`);
      setCompanyForm({ companyName: '', officialDomain: '', cinNumber: '', industry: 'Technology' });
      await fetchAnalytics();
    } catch {
      // Handled globally
    }
  };

  if (loading || !analytics) {
    return <div className="bento-card rounded-2xl h-64 animate-pulse" />;
  }

  const chartData = Object.entries(analytics.scamsByType || {}).map(([name, count]) => ({
    name: name.replace('_', ' '),
    count,
  }));

  const verdictMix = [
    { name: 'High risk', value: analytics.highRiskScans },
    { name: 'Suspicious', value: analytics.suspiciousScans },
    { name: 'Verified', value: analytics.verifiedScans },
  ];

  return (
    <div className="space-y-6">
      <div className="hero-canvas rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden border border-slate-800">
        <div className="hero-dots absolute inset-0 opacity-50 pointer-events-none" />
        <div className="relative z-10">
          <div className="inline-flex items-center gap-1.5 text-xs font-medium text-indigo-300 mb-2">
            <Scale className="w-3.5 h-3.5" />
            <span>Moderator console</span>
          </div>
          <h1 className="font-serif text-3xl sm:text-4xl font-medium tracking-tight">
            Triage &amp; Domain Registry
          </h1>
          <p className="text-sm text-slate-300 mt-1.5">
            Review pending scam reports, whitelist verified employers, and inspect platform scan distributions.
          </p>
        </div>
      </div>

      {/* KPIs */}
      <div className="grid grid-cols-2 lg:grid-cols-5 gap-3.5">
        {[
          { label: 'Total checks', value: analytics.totalScans, color: 'text-slate-900' },
          { label: 'High-risk scams', value: analytics.highRiskScans, color: 'text-red-600' },
          { label: 'Pending review', value: analytics.pendingReports, color: 'text-amber-700' },
          { label: 'Confirmed scams', value: analytics.verifiedScamReports, color: 'text-red-700' },
          { label: 'Verified employers', value: analytics.verifiedCompaniesCount, color: 'text-emerald-700' },
        ].map((kpi) => (
          <div key={kpi.label} className="bento-card rounded-2xl p-4">
            <div className={`font-mono tabular-nums text-2xl font-bold ${kpi.color}`}>{kpi.value}</div>
            <div className="text-xs text-slate-500 mt-1">{kpi.label}</div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Scam Distribution Bar Chart */}
        <div className="bento-card rounded-2xl p-5">
          <h2 className="text-sm font-bold text-slate-900 mb-4">Reports by category</h2>
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                <XAxis dataKey="name" stroke="#64748B" fontSize={10} />
                <YAxis stroke="#64748B" fontSize={11} allowDecimals={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#FFFFFF',
                    border: '1px solid #E2E8F0',
                    borderRadius: '10px',
                    fontSize: '12px',
                  }}
                />
                <Bar dataKey="count" fill="#4F46E5" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Verdict Mix Pie */}
        <div className="bento-card rounded-2xl p-5">
          <h2 className="text-sm font-bold text-slate-900 mb-4">Scan verdict distribution</h2>
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={verdictMix}
                  dataKey="value"
                  nameKey="name"
                  innerRadius={50}
                  outerRadius={80}
                  paddingAngle={4}
                >
                  {verdictMix.map((entry, idx) => (
                    <Cell key={entry.name} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Whitelist Company Form */}
        <div className="bento-card rounded-2xl p-5">
          <h2 className="text-sm font-bold text-slate-900 mb-3">Whitelist official domain</h2>

          {whitelistMsg && (
            <div className="mb-3 p-2.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs">
              {whitelistMsg}
            </div>
          )}

          <form onSubmit={handleWhitelist} className="space-y-3">
            <input
              required
              placeholder="Official company name"
              value={companyForm.companyName}
              onChange={(e) => setCompanyForm({ ...companyForm, companyName: e.target.value })}
              className="w-full px-3 py-2 text-xs rounded-xl bg-white border border-slate-300 text-slate-900"
            />
            <input
              required
              placeholder="Official domain (e.g. stripe.com)"
              value={companyForm.officialDomain}
              onChange={(e) => setCompanyForm({ ...companyForm, officialDomain: e.target.value })}
              className="w-full px-3 py-2 text-xs rounded-xl bg-white border border-slate-300 text-slate-900 font-mono"
            />
            <input
              placeholder="CIN / Registration ID (optional)"
              value={companyForm.cinNumber}
              onChange={(e) => setCompanyForm({ ...companyForm, cinNumber: e.target.value })}
              className="w-full px-3 py-2 text-xs rounded-xl bg-white border border-slate-300 text-slate-900 font-mono"
            />
            <input
              placeholder="Industry"
              value={companyForm.industry}
              onChange={(e) => setCompanyForm({ ...companyForm, industry: e.target.value })}
              className="w-full px-3 py-2 text-xs rounded-xl bg-white border border-slate-300 text-slate-900"
            />
            <button
              type="submit"
              className="w-full py-2.5 rounded-xl text-xs font-semibold bg-[#0B1221] hover:bg-slate-800 text-white transition"
            >
              Add to verified registry
            </button>
          </form>
        </div>
      </div>

      {/* Moderation Queue */}
      <div className="bento-card rounded-2xl p-5 sm:p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-slate-900">Pending moderation queue</h2>
          <span className="font-mono text-xs text-slate-500">
            {analytics.moderationQueue.length} pending
          </span>
        </div>

        {analytics.moderationQueue.length === 0 ? (
          <div className="p-6 text-center text-sm text-emerald-700 flex items-center justify-center gap-2">
            <ShieldCheck className="w-4 h-4" /> All pending reports have been reviewed.
          </div>
        ) : (
          <div className="divide-y divide-slate-200 border border-slate-200 rounded-2xl overflow-hidden">
            <AnimatePresence>
              {analytics.moderationQueue.map((item) => (
                <motion.div
                  key={item.id}
                  layout
                  exit={{ opacity: 0, x: 20 }}
                  className="p-4 bg-white flex flex-col md:flex-row md:items-center justify-between gap-4"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="font-mono text-sm font-semibold text-slate-900">{item.targetDomain}</span>
                      <span className="px-2 py-0.5 text-[11px] rounded-md bg-slate-100 text-slate-700 border border-slate-200">
                        {item.scamType}
                      </span>
                      <span className="text-xs text-slate-500">
                        by {item.reporterName} (Trust {item.reporterTrustScore})
                      </span>
                    </div>
                    <div className="font-mono text-xs text-slate-500">{item.recruiterContact}</div>
                    <p className="text-xs text-slate-700">{item.description}</p>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      onClick={() => handleModerate(item.id, 'VERIFIED_SCAM')}
                      className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl text-xs font-semibold bg-red-600 hover:bg-red-700 text-white transition"
                    >
                      <Check className="w-3.5 h-3.5" /> Confirm scam
                    </button>
                    <button
                      onClick={() => handleModerate(item.id, 'REJECTED')}
                      className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl text-xs font-semibold bg-white hover:bg-slate-50 text-slate-700 border border-slate-200 transition"
                    >
                      <X className="w-3.5 h-3.5" /> Dismiss
                    </button>
                  </div>
                </motion.div>
              ))}
            </AnimatePresence>
          </div>
        )}
      </div>
    </div>
  );
}
