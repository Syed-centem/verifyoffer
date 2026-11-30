import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { AlertCircle, X } from 'lucide-react';
import { AuthProvider, useAuth } from './context/AuthContext';
import Navbar from './components/Navbar';
import AuthModal from './components/AuthModal';
import ScannerView from './views/ScannerView';
import ScamFeedView from './views/ScamFeedView';
import GhostTrackerView from './views/GhostTrackerView';
import VaultView from './views/VaultView';
import AdminConsoleView from './views/AdminConsoleView';

function AppShell() {
  const { isAuthenticated, isAdmin } = useAuth();
  const [activeView, setActiveView] = useState('scanner');
  const [pendingScamDraft, setPendingScamDraft] = useState(null);
  const [toast, setToast] = useState(null);

  useEffect(() => {
    const onApiError = (e) => {
      setToast(e.detail?.message || 'Unexpected network error');
    };
    window.addEventListener('vo:api-error', onApiError);
    return () => window.removeEventListener('vo:api-error', onApiError);
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 4500);
    return () => clearTimeout(t);
  }, [toast]);

  useEffect(() => {
    if (activeView === 'vault' && !isAuthenticated) setActiveView('scanner');
    if (activeView === 'admin' && !isAdmin) setActiveView('scanner');
  }, [isAuthenticated, isAdmin, activeView]);

  const navigateTo = (view) => {
    setActiveView(view);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleReportCaughtScam = (draft = null) => {
    setPendingScamDraft(draft);
    navigateTo('scams');
  };

  return (
    <div className="min-h-screen flex flex-col">
      <Navbar activeView={activeView} setActiveView={navigateTo} />
      <AuthModal />

      <AnimatePresence>
        {toast && (
          <motion.div
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="fixed top-20 right-4 z-50 max-w-sm bg-white border border-red-200 rounded-xl p-3.5 shadow-elevated flex items-start gap-2.5"
          >
            <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
            <span className="text-xs text-red-800 flex-1">{toast}</span>
            <button onClick={() => setToast(null)} className="text-slate-400 hover:text-slate-700">
              <X className="w-4 h-4" />
            </button>
          </motion.div>
        )}
      </AnimatePresence>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-6 sm:py-8">
        <motion.div
          key={activeView}
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.16 }}
        >
          {activeView === 'scanner' && (
            <ScannerView onOpenScamFeed={handleReportCaughtScam} />
          )}
          {activeView === 'scams' && (
            <ScamFeedView
              draftReport={pendingScamDraft}
              onConsumeDraft={() => setPendingScamDraft(null)}
            />
          )}
          {activeView === 'ghosts' && <GhostTrackerView />}
          {activeView === 'vault' && <VaultView />}
          {activeView === 'admin' && <AdminConsoleView />}
        </motion.div>
      </main>

      <footer className="border-t border-slate-200/80 py-5 text-center text-xs text-slate-500">
        VerifyOffer · Job Offer, Domain &amp; Ghost-Posting Verification
      </footer>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  );
}
