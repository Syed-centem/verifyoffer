import React, { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { X, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function AuthModal() {
  const { authModalOpen, setAuthModalOpen, login, register } = useAuth();
  const [mode, setMode] = useState('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      if (mode === 'login') {
        await login(email, password);
      } else {
        await register(fullName, email, password);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Authentication failed');
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = (demoEmail, demoPassword) => {
    setMode('login');
    setEmail(demoEmail);
    setPassword(demoPassword);
    setError('');
  };

  return (
    <AnimatePresence>
      {authModalOpen && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-stone-950/40 backdrop-blur-[2px]"
        >
          <motion.div
            initial={{ opacity: 0, scale: 0.97, y: 8 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.97, y: 8 }}
            className="w-full max-w-md bg-white border border-stone-200 rounded-2xl p-6 shadow-xl relative"
          >
            <button
              onClick={() => setAuthModalOpen(false)}
              className="absolute top-4 right-4 text-stone-400 hover:text-stone-700 p-1 rounded-lg hover:bg-stone-100"
            >
              <X className="w-4 h-4" />
            </button>

            <div className="flex items-center gap-2.5 mb-5">
              <div className="w-8 h-8 rounded-lg bg-stone-900 text-white flex items-center justify-center">
                <ShieldCheck className="w-4 h-4" />
              </div>
              <div>
                <h2 className="text-base font-semibold text-stone-900">
                  {mode === 'login' ? 'Sign in to VerifyOffer' : 'Create an account'}
                </h2>
                <p className="text-xs text-stone-500">
                  Save scan reports, confirm scam leads, and log outcomes
                </p>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-1 mb-5 p-1 bg-stone-100 rounded-lg">
              <button
                type="button"
                onClick={() => { setMode('login'); setError(''); }}
                className={`py-1.5 text-xs font-medium rounded-md transition ${
                  mode === 'login' ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600'
                }`}
              >
                Sign in
              </button>
              <button
                type="button"
                onClick={() => { setMode('register'); setError(''); }}
                className={`py-1.5 text-xs font-medium rounded-md transition ${
                  mode === 'register' ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600'
                }`}
              >
                Create account
              </button>
            </div>

            {error && (
              <div className="mb-4 p-3 rounded-lg bg-red-50 border border-red-200 text-red-700 text-xs">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-3.5">
              {mode === 'register' && (
                <div>
                  <label className="block text-xs font-medium text-stone-700 mb-1">Full name</label>
                  <input
                    type="text"
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    placeholder="Aarav Sharma"
                    className="w-full px-3 py-2 text-sm rounded-lg bg-white border border-stone-300 text-stone-900 focus:outline-none focus:border-stone-900"
                  />
                </div>
              )}

              <div>
                <label className="block text-xs font-medium text-stone-700 mb-1">Email address</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="student@verifyoffer.com"
                  className="w-full px-3 py-2 text-sm rounded-lg bg-white border border-stone-300 text-stone-900 focus:outline-none focus:border-stone-900"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-stone-700 mb-1">Password</label>
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full px-3 py-2 text-sm rounded-lg bg-white border border-stone-300 text-stone-900 focus:outline-none focus:border-stone-900"
                />
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full py-2.5 rounded-lg text-sm font-medium bg-stone-900 hover:bg-stone-800 text-white transition disabled:opacity-50"
              >
                {loading ? 'Signing in...' : mode === 'login' ? 'Continue' : 'Create account'}
              </button>
            </form>

            <div className="mt-5 pt-4 border-t border-stone-200">
              <div className="text-[11px] font-medium text-stone-500 mb-2">
                Demo accounts
              </div>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => fillDemo('student@verifyoffer.com', 'Student@123')}
                  className="px-3 py-2 rounded-lg text-left bg-stone-50 hover:bg-stone-100 border border-stone-200 transition"
                >
                  <div className="text-xs font-medium text-stone-900">Student</div>
                  <div className="font-mono text-[10px] text-stone-500 truncate">student@verifyoffer.com</div>
                </button>
                <button
                  type="button"
                  onClick={() => fillDemo('admin@verifyoffer.com', 'Admin@123')}
                  className="px-3 py-2 rounded-lg text-left bg-stone-50 hover:bg-stone-100 border border-stone-200 transition"
                >
                  <div className="text-xs font-medium text-stone-900">Moderator</div>
                  <div className="font-mono text-[10px] text-stone-500 truncate">admin@verifyoffer.com</div>
                </button>
              </div>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
