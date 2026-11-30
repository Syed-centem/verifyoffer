import React from 'react';
import { motion } from 'framer-motion';
import { ShieldCheck, LogOut, Radar, ShieldAlert, Ghost, Vault, Scale } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function Navbar({ activeView, setActiveView }) {
  const { user, isAuthenticated, isAdmin, setAuthModalOpen, logout } = useAuth();

  const navItems = [
    { id: 'scanner', label: 'Offer Check', icon: Radar },
    { id: 'scams', label: 'Scam Ledger', icon: ShieldAlert },
    { id: 'ghosts', label: 'Ghost Tracker', icon: Ghost },
    ...(isAuthenticated ? [{ id: 'vault', label: 'Saved Vault', icon: Vault }] : []),
    ...(isAdmin ? [{ id: 'admin', label: 'Moderation', icon: Scale }] : []),
  ];

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/90 backdrop-blur-md">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
        <button
          onClick={() => setActiveView('scanner')}
          className="flex items-center gap-2.5 text-left group"
        >
          <div className="w-9 h-9 rounded-xl bg-[#0B1221] text-white flex items-center justify-center shadow-sm group-hover:scale-105 transition-transform">
            <ShieldCheck className="w-4 h-4 text-emerald-400" />
          </div>
          <div className="leading-none">
            <span className="font-bold text-[15px] tracking-tight text-slate-900">
              VerifyOffer
            </span>
            <span className="hidden sm:block text-[11px] text-slate-500 mt-0.5">
              Offer &amp; Employer Intelligence
            </span>
          </div>
        </button>

        <nav className="flex items-center gap-1 bg-slate-100/80 p-1 rounded-xl border border-slate-200/60 overflow-x-auto">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = activeView === item.id;
            return (
              <button
                key={item.id}
                onClick={() => setActiveView(item.id)}
                className={`relative flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs sm:text-[13px] font-medium transition-colors whitespace-nowrap ${
                  active ? 'text-slate-900' : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                {active && (
                  <motion.span
                    layoutId="nav-active-pill"
                    transition={{ type: 'spring', stiffness: 420, damping: 32 }}
                    className="absolute inset-0 bg-white rounded-lg shadow-sm border border-slate-200/80"
                  />
                )}
                <Icon className="w-3.5 h-3.5 relative z-10" />
                <span className="relative z-10">{item.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="flex items-center gap-2.5">
          {isAuthenticated ? (
            <div className="flex items-center gap-2.5">
              <div className="hidden md:flex items-center gap-2.5 px-3 py-1.5 rounded-xl bg-slate-50 border border-slate-200/80">
                <div className="w-2 h-2 rounded-full bg-emerald-500" />
                <div className="text-left leading-tight">
                  <div className="text-xs font-semibold text-slate-900">{user.fullName}</div>
                  <div className="text-[11px] font-mono text-slate-500 tabular-nums">
                    Trust {user.trustScore}
                  </div>
                </div>
              </div>
              <button
                onClick={logout}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-medium text-slate-600 hover:text-slate-900 hover:bg-slate-100 border border-slate-200 transition"
                title="Sign out"
              >
                <LogOut className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">Sign out</span>
              </button>
            </div>
          ) : (
            <button
              onClick={() => setAuthModalOpen(true)}
              className="px-4 py-2 rounded-xl text-xs sm:text-[13px] font-semibold bg-[#0B1221] hover:bg-slate-800 text-white shadow-sm transition"
            >
              Sign in
            </button>
          )}
        </div>
      </div>
    </header>
  );
}
