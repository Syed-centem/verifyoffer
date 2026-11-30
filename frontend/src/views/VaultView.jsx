import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { ChevronDown, ChevronUp, ShieldCheck, Vault } from 'lucide-react';
import api from '../api/client';

const TRUST_MILESTONES = [
  { label: 'Member', pts: 25 },
  { label: 'Contributor', pts: 100 },
  { label: 'Reviewer', pts: 200 },
  { label: 'Lead Sentinel', pts: 400 },
];

export default function VaultView() {
  const [vault, setVault] = useState(null);
  const [loading, setLoading] = useState(true);
  const [expandedId, setExpandedId] = useState(null);

  useEffect(() => {
    api
      .get('/vault')
      .then(({ data }) => setVault(data))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="bento-card rounded-2xl h-36 animate-pulse" />
        <div className="bento-card rounded-2xl h-64 animate-pulse" />
      </div>
    );
  }

  if (!vault) {
    return (
      <div className="bento-card rounded-2xl p-10 text-center text-slate-500 text-sm">
        Sign in to view your saved Forensic Vault.
      </div>
    );
  }

  const trustScore = vault.profile?.trustScore ?? 25;
  const progressPct = Math.min(100, Math.round((trustScore / 400) * 100));

  return (
    <div className="space-y-6">
      {/* Banner */}
      <div className="hero-canvas rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden border border-slate-800">
        <div className="hero-dots absolute inset-0 opacity-50 pointer-events-none" />
        <div className="relative z-10 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
          <div className="space-y-3 flex-1">
            <div className="flex items-center gap-3">
              <div className="w-11 h-11 rounded-2xl bg-white/10 border border-white/15 flex items-center justify-center">
                <Vault className="w-5 h-5 text-emerald-300" />
              </div>
              <div>
                <h1 className="font-serif text-2xl sm:text-3xl font-medium">
                  {vault.profile.fullName}&apos;s Vault
                </h1>
                <p className="text-xs font-mono text-slate-400">
                  {vault.profile.email} · {vault.profile.role}
                </p>
              </div>
            </div>

            <div className="max-w-lg pt-1 space-y-2">
              <div className="flex justify-between text-xs">
                <span className="text-slate-300 font-medium">Trust Score progression</span>
                <span className="font-mono tabular-nums text-emerald-300 font-semibold">
                  {trustScore} pts
                </span>
              </div>
              <div className="h-2 rounded-full bg-white/10 overflow-hidden">
                <motion.div
                  initial={{ width: 0 }}
                  animate={{ width: `${progressPct}%` }}
                  transition={{ duration: 0.8, ease: [0.22, 1, 0.36, 1] }}
                  className="h-full bg-gradient-to-r from-indigo-400 to-emerald-400"
                />
              </div>
              <div className="flex justify-between text-[10px] text-slate-400 font-mono">
                {TRUST_MILESTONES.map((m) => (
                  <span key={m.label} className={trustScore >= m.pts ? 'text-emerald-300 font-semibold' : ''}>
                    {m.label} ({m.pts})
                  </span>
                ))}
              </div>
            </div>
          </div>

          <div className="grid grid-cols-3 gap-2.5 shrink-0">
            <div className="px-4 py-3 rounded-2xl bg-white/[0.06] border border-white/10 text-center">
              <div className="font-mono tabular-nums text-2xl font-bold">{vault.totalScans}</div>
              <div className="text-[11px] text-slate-400">Saved checks</div>
            </div>
            <div className="px-4 py-3 rounded-2xl bg-red-500/15 border border-red-400/20 text-center">
              <div className="font-mono tabular-nums text-2xl font-bold text-red-300">{vault.highRiskCaught}</div>
              <div className="text-[11px] text-red-200/70">Scams caught</div>
            </div>
            <div className="px-4 py-3 rounded-2xl bg-emerald-500/15 border border-emerald-400/20 text-center">
              <div className="font-mono tabular-nums text-2xl font-bold text-emerald-300">{vault.verifiedSafeCount}</div>
              <div className="text-[11px] text-emerald-200/70">Verified safe</div>
            </div>
          </div>
        </div>
      </div>

      {/* Scan History */}
      <div className="bento-card rounded-2xl p-5 sm:p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-slate-900">Saved offer reports</h2>
          <span className="text-xs text-slate-500">Click any row to expand findings</span>
        </div>

        {vault.scanHistory.length === 0 ? (
          <p className="text-sm text-slate-500">No saved checks yet. Verify an offer on the Offer Check tab.</p>
        ) : (
          <div className="divide-y divide-slate-200 border border-slate-200 rounded-2xl overflow-hidden">
            {vault.scanHistory.map((scan) => {
              const isExpanded = expandedId === scan.id;
              const verdictColor =
                scan.verdict === 'VERIFIED_LEGITIMATE'
                  ? 'text-emerald-700 bg-emerald-50 border-emerald-200'
                  : scan.verdict === 'SUSPICIOUS_REVIEW_NEEDED'
                  ? 'text-amber-800 bg-amber-50 border-amber-200'
                  : 'text-red-700 bg-red-50 border-red-200';

              return (
                <div key={scan.id} className="bg-white">
                  <button
                    onClick={() => setExpandedId(isExpanded ? null : scan.id)}
                    className="w-full p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-left hover:bg-slate-50/80 transition"
                  >
                    <div>
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="font-semibold text-sm text-slate-900">
                          {scan.companyNameInput || 'Unnamed employer'}
                        </span>
                        <span className={`px-2.5 py-0.5 text-[11px] font-mono font-semibold rounded-full border ${verdictColor}`}>
                          {scan.authenticityScore}/100 · {scan.verdict.replaceAll('_', ' ')}
                        </span>
                      </div>
                      <div className="text-xs font-mono text-slate-500 mt-1">
                        {scan.recruiterEmail || scan.jobUrl || 'Pasted offer text'} · #{scan.offerTextHash?.slice(0, 10)}
                      </div>
                    </div>
                    <div className="flex items-center gap-2 text-xs text-slate-500">
                      <span>{new Date(scan.createdAt).toLocaleDateString()}</span>
                      {isExpanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                    </div>
                  </button>

                  <AnimatePresence>
                    {isExpanded && (
                      <motion.div
                        initial={{ opacity: 0, height: 0 }}
                        animate={{ opacity: 1, height: 'auto' }}
                        exit={{ opacity: 0, height: 0 }}
                        className="overflow-hidden border-t border-slate-100 bg-slate-50/70"
                      >
                        <div className="p-4 grid grid-cols-1 md:grid-cols-2 gap-2.5">
                          {(scan.findings || []).map((f, i) => (
                            <div key={i} className="p-3 rounded-xl bg-white border border-slate-200 text-xs">
                              <div className="flex justify-between font-semibold text-slate-900">
                                <span>{f.title}</span>
                                <span className="font-mono text-slate-500">
                                  {f.weightDelta >= 0 ? `+${f.weightDelta}` : f.weightDelta}
                                </span>
                              </div>
                              <p className="text-slate-600 mt-1">{f.detail}</p>
                            </div>
                          ))}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Reports & Ghost Logs */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bento-card rounded-2xl p-5 space-y-3">
          <h3 className="text-sm font-bold text-slate-900 flex items-center gap-1.5">
            <ShieldCheck className="w-4 h-4 text-indigo-600" />
            Submitted scam reports
          </h3>
          {vault.submittedReports.length === 0 ? (
            <p className="text-xs text-slate-500">You have not submitted any scam reports yet.</p>
          ) : (
            <div className="space-y-2.5">
              {vault.submittedReports.map((rep) => (
                <div key={rep.id} className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="font-mono font-semibold text-slate-900">{rep.targetDomain}</span>
                    <span className="px-2 py-0.5 rounded-full text-[11px] font-medium bg-white border border-slate-200 text-slate-700">
                      {rep.status}
                    </span>
                  </div>
                  <p className="text-slate-600 line-clamp-2">{rep.description}</p>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="bento-card rounded-2xl p-5 space-y-3">
          <h3 className="text-sm font-bold text-slate-900">Logged application outcomes</h3>
          {vault.ghostLogs.length === 0 ? (
            <p className="text-xs text-slate-500">No outcomes logged yet.</p>
          ) : (
            <div className="space-y-2.5">
              {vault.ghostLogs.slice(0, 6).map((g) => (
                <div key={g.id} className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs flex items-center justify-between">
                  <div>
                    <div className="font-semibold text-slate-900">{g.companyName} — {g.jobTitle}</div>
                    <div className="font-mono text-slate-500 text-[11px]">{g.jobPortal} · {g.daysOpen}d open</div>
                  </div>
                  <span className={`text-[11px] px-2.5 py-0.5 rounded-full font-semibold ${g.gotResponse ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'}`}>
                    {g.gotResponse ? 'Responded' : 'No reply'}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
