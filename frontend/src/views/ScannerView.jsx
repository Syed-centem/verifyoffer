import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  FileText,
  UploadCloud,
  Globe,
  AlertCircle,
  CheckCircle2,
  AlertTriangle,
  Info,
  Download,
  Copy,
  Check,
  ArrowRight,
  ScanText,
  Volume2,
  Square,
  Server,
  ShieldAlert,
  FileSearch,
  Sparkles,
  Image as ImageIcon,
} from 'lucide-react';
import api from '../api/client';
import AuthenticityGauge from '../components/AuthenticityGauge';
import { ocrImagesToText } from '../utils/pdfOcr';

const SAMPLE_PRESETS = [
  {
    id: 'fee-scam',
    title: 'Laptop fee scam',
    subtitle: '₹15,000 UPI deposit trap',
    badge: 'High risk',
    badgeClass: 'bg-red-500/20 text-red-200 border-red-400/30',
    accentDot: 'bg-red-400',
    companyNameInput: 'Infosys Limited',
    recruiterEmail: 'hr.onboarding@infosys-careers-india.com',
    jobUrl: 'https://infosys-careers-india.com/offer-2026',
    offerText: `CONGRATULATIONS! You are selected for the role of Software Engineer (Work From Home) at Infosys India.
CTC Package: ₹24 LPA Work From Home with direct joining and no technical interview required.
To dispatch your corporate MacBook Pro and complete ID verification, please pay a refundable security deposit and laptop fee of ₹15,000 within 2 hours via UPI to infosys.onboarding@ybl.
Offer expires tonight! Limited slots remaining — pay immediately and share screenshot on WhatsApp only.`,
  },
  {
    id: 'lookalike',
    title: 'Lookalike domain',
    subtitle: 'tcs-hiring.in impersonation',
    badge: 'Typosquat',
    badgeClass: 'bg-amber-500/20 text-amber-200 border-amber-400/30',
    accentDot: 'bg-amber-400',
    companyNameInput: 'Tata Consultancy Services',
    recruiterEmail: 'talent@tcs-hiring.in',
    jobUrl: 'https://tcs-hiring.in/campus-2026',
    offerText: `Dear Candidate,
Your profile has been shortlisted for Tata Consultancy Services (TCS) Graduate Trainee Program.
Please submit your Aadhaar, PAN card, and pay a ₹2,999 document verification fee before Friday to unlock your assessment portal.
Respond within 24 hours so your seat will not be cancelled.`,
  },
  {
    id: 'legit',
    title: 'Genuine corporate offer',
    subtitle: 'Verified zoho.com + CIN',
    badge: 'Verified',
    badgeClass: 'bg-emerald-500/20 text-emerald-200 border-emerald-400/30',
    accentDot: 'bg-emerald-400',
    companyNameInput: 'Zoho Corporation',
    recruiterEmail: 'careers@zoho.com',
    jobUrl: 'https://zoho.com/careers',
    offerText: `Zoho Corporation Pvt. Ltd. (CIN: U72900TN2010PTC074527)
Registered Office: Estancia IT Park, Plot No. 140 & 151, GST Road, Guduvanchery, Chennai - 603202.
Dear Candidate,
Following your technical panel rounds and HR discussion, we are pleased to extend an offer for Member Technical Staff.
Your employment includes standard EPF, gratuity, and a 6-month probation period. Onboarding is subject to standard background verification via your reporting manager.
Zoho Corporation is an equal opportunity employer and never asks for money or does not charge any fee at any stage of recruitment.`,
  },
];

const PIPELINE_LAYERS = [
  {
    icon: Server,
    title: 'DNS & MX mail probe',
    desc: 'Resolves live A-records and mail exchangers on the sender domain',
  },
  {
    icon: Globe,
    title: 'Lookalike detection',
    desc: 'Levenshtein distance check against 100+ verified employers',
  },
  {
    icon: ScanText,
    title: 'Scanned PDF OCR',
    desc: 'Converts embedded images and scanned pages into readable text',
  },
  {
    icon: ShieldAlert,
    title: 'Fee & coercion scan',
    desc: 'Catches refundable laptop fees, UPI traps, and CTC outliers',
  },
];

const SCAN_STAGES = [
  'Probing DNS A-records and mail exchangers (MX)...',
  'Running Levenshtein lookalike check across verified domains...',
  'Scanning text for upfront fee demands and urgency traps...',
  'Cross-referencing community scam intelligence ledger...',
];

export default function ScannerView({ onOpenScamFeed }) {
  const [activeTab, setActiveTab] = useState('text');
  const [companyNameInput, setCompanyNameInput] = useState('');
  const [recruiterEmail, setRecruiterEmail] = useState('');
  const [jobUrl, setJobUrl] = useState('');
  const [offerText, setOfferText] = useState('');
  const [pdfFile, setPdfFile] = useState(null);
  const [isDragging, setIsDragging] = useState(false);
  const [enableImageOcr, setEnableImageOcr] = useState(true);

  const [scanning, setScanning] = useState(false);
  const [scanStageIdx, setScanStageIdx] = useState(0);
  const [activePipelineIdx, setActivePipelineIdx] = useState(0);
  const [ocrStatus, setOcrStatus] = useState(null);
  const [ocrMeta, setOcrMeta] = useState(null);
  const [result, setResult] = useState(null);
  const [findingFilter, setFindingFilter] = useState('ALL');
  const [error, setError] = useState('');
  const [copied, setCopied] = useState(false);
  const [copiedExtracted, setCopiedExtracted] = useState(false);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [platformStats, setPlatformStats] = useState(null);
  const [tickerItems, setTickerItems] = useState([]);

  useEffect(() => {
    api
      .get('/scans/recent-stats')
      .then(({ data }) => setPlatformStats(data))
      .catch(() => {});
  }, [result]);

  useEffect(() => {
    api
      .get('/scams/feed')
      .then(({ data }) => setTickerItems((data || []).slice(0, 8)))
      .catch(() => {});
  }, []);

  useEffect(() => {
    const interval = setInterval(() => {
      setActivePipelineIdx((prev) => (prev + 1) % PIPELINE_LAYERS.length);
    }, 2400);
    return () => clearInterval(interval);
  }, []);

  useEffect(() => {
    if (!scanning) return;
    const timer = setInterval(() => {
      setScanStageIdx((prev) => (prev + 1) % SCAN_STAGES.length);
    }, 550);
    return () => clearInterval(timer);
  }, [scanning]);

  useEffect(() => {
    return () => {
      if ('speechSynthesis' in window) window.speechSynthesis.cancel();
    };
  }, []);

  const stopSpeech = () => {
    if ('speechSynthesis' in window) window.speechSynthesis.cancel();
    setIsSpeaking(false);
  };

  const toggleReadAloud = (textToRead) => {
    if (!('speechSynthesis' in window)) {
      setError('Text-to-speech is not supported in this browser.');
      return;
    }
    if (isSpeaking) {
      stopSpeech();
      return;
    }
    if (!textToRead) return;
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(textToRead);
    utterance.rate = 1.0;
    utterance.onend = () => setIsSpeaking(false);
    utterance.onerror = () => setIsSpeaking(false);
    setIsSpeaking(true);
    window.speechSynthesis.speak(utterance);
  };

  const runPdfInspectionAndOcr = async (fileToScan) => {
    setOcrStatus({ message: 'Inspecting PDF layers and extracting scanned images...', progress: 15 });
    const formData = new FormData();
    formData.append('file', fileToScan);

    const { data: inspection } = await api.post('/scans/inspect-pdf', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });

    let ocrText = '';
    let processedImages = 0;

    if (enableImageOcr && inspection.images && inspection.images.length > 0) {
      processedImages = inspection.images.length;
      let currentImg = 1;
      const total = inspection.images.length;

      ocrText = await ocrImagesToText(inspection.images, (prog) => {
        if (prog.currentImage) currentImg = prog.currentImage;
        const pct = Math.round((prog.progress || 0) * 100);
        setOcrStatus({
          message: `OCR: Converting scanned image ${currentImg} of ${total} into readable text...`,
          progress: pct,
        });
      });
    }

    const mergedText = [
      inspection.nativeText ? `[PDF Selectable Text]\n${inspection.nativeText}` : '',
      ocrText,
    ]
      .filter((part) => part && part.trim().length > 0)
      .join('\n\n')
      .trim();

    if (!mergedText) {
      throw new Error(
        'No readable text could be extracted from this PDF. Enable OCR mode or paste the offer text directly.'
      );
    }

    setOcrMeta({
      pageCount: inspection.pageCount,
      embeddedImageCount: inspection.embeddedImageCount,
      ocrImagesProcessed: processedImages,
      convertedText: mergedText,
    });
    setOcrStatus(null);
    return mergedText;
  };

  const runAnalysis = async (overridePayload = null, overridePdfFile = null) => {
    setError('');
    stopSpeech();
    setScanning(true);
    setScanStageIdx(0);
    setFindingFilter('ALL');
    setOcrStatus(null);
    if (!overridePdfFile && activeTab !== 'pdf') {
      setOcrMeta(null);
    }

    try {
      const startTime = Date.now();
      let response;
      const targetPdf = overridePdfFile || (activeTab === 'pdf' ? pdfFile : null);

      if (!overridePayload && (activeTab === 'pdf' || overridePdfFile)) {
        if (!targetPdf) {
          setError('Please choose a PDF offer letter to verify.');
          setScanning(false);
          return;
        }
        const extractedMergedText = await runPdfInspectionAndOcr(targetPdf);
        response = await api.post('/scans/analyze', {
          companyNameInput,
          recruiterEmail,
          jobUrl,
          offerText: extractedMergedText,
        });
      } else {
        const payload = overridePayload || {
          companyNameInput,
          recruiterEmail,
          jobUrl,
          offerText: activeTab === 'domain' ? '' : offerText,
        };
        response = await api.post('/scans/analyze', payload);
      }

      const elapsed = Date.now() - startTime;
      if (elapsed < 600) {
        await new Promise((r) => setTimeout(r, 600 - elapsed));
      }

      setResult(response.data);
    } catch (err) {
      setOcrStatus(null);
      setError(
        err.response?.data?.message ||
          err.message ||
          'Unable to complete verification. Please confirm the backend is running.'
      );
    } finally {
      setScanning(false);
    }
  };

  const handleTestSampleScannedPdf = async () => {
    setError('');
    setActiveTab('pdf');
    try {
      const res = await api.get('/scans/sample-scanned-pdf', { responseType: 'blob' });
      const file = new File([res.data], 'scanned-scam-offer-sample.pdf', {
        type: 'application/pdf',
      });
      setPdfFile(file);
      setEnableImageOcr(true);
      await runAnalysis(null, file);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load sample scanned PDF.');
    }
  };

  const applyPreset = (preset) => {
    setActiveTab('text');
    setOcrMeta(null);
    setCompanyNameInput(preset.companyNameInput);
    setRecruiterEmail(preset.recruiterEmail);
    setJobUrl(preset.jobUrl);
    setOfferText(preset.offerText);
    runAnalysis({
      companyNameInput: preset.companyNameInput,
      recruiterEmail: preset.recruiterEmail,
      jobUrl: preset.jobUrl,
      offerText: preset.offerText,
    });
  };

  const handleDropPdf = (e) => {
    e.preventDefault();
    setIsDragging(false);
    const dropped = e.dataTransfer?.files?.[0];
    if (dropped && dropped.type === 'application/pdf') {
      setPdfFile(dropped);
      setOcrMeta(null);
    }
  };

  const buildVerdictText = () => {
    if (!result) return '';
    return [
      'VERIFYOFFER VERIFICATION REPORT',
      `Verdict: ${result.verdict} (${result.authenticityScore}/100)`,
      `Company: ${result.companyNameInput || 'N/A'}`,
      `Recruiter Email: ${result.recruiterEmail || 'N/A'}`,
      `Domain: ${result.dnsDetails?.extractedDomain || 'N/A'}`,
      `DNS Valid: ${result.dnsValid} | MX Valid: ${result.mxValid}`,
      `Lookalike Target: ${result.lookalikeTarget || 'None'}`,
      `SHA-256: ${result.offerTextHash}`,
      '',
      'FINDINGS:',
      ...(result.findings || []).map((f) => `- [${f.type}] ${f.title} (${f.weightDelta >= 0 ? '+' : ''}${f.weightDelta}): ${f.detail}`),
      '',
      'GUIDANCE:',
      ...(result.safetyAdvice || []).map((a) => `* ${a}`),
    ].join('\n');
  };

  const handleCopyVerdict = async () => {
    await navigator.clipboard.writeText(buildVerdictText());
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleDownloadVerdict = () => {
    const blob = new Blob([buildVerdictText()], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `verifyoffer-report-${result.offerTextHash.slice(0, 10)}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const buildCaughtScamDraft = () => {
    if (!result) return null;
    const redFlags = (result.findings || []).filter((f) => f.type === 'RED_FLAG');
    const hasFee = redFlags.some((f) => f.category === 'PAYMENT_TRAP');
    const hasImpersonation = redFlags.some((f) => f.category === 'TYPOSQUATTING');
    const scamType = hasFee ? 'FEE_SCAM' : hasImpersonation ? 'IMPERSONATION' : 'FEE_SCAM';
    const domain =
      result.dnsDetails?.extractedDomain ||
      (result.companyNameInput || 'unknown-recruiter').toLowerCase().replace(/\s+/g, '-');
    const contact =
      result.recruiterEmail ||
      result.jobUrl ||
      result.companyNameInput ||
      domain;
    const flagSummary = redFlags.map((f) => f.title).slice(0, 3).join('; ');
    const description = `VerifyOffer Score ${result.authenticityScore}/100 (${result.verdict}). ${
      flagSummary || 'Suspicious recruitment offer detected.'
    }`.slice(0, 480);

    return {
      targetDomain: domain,
      recruiterContact: contact,
      scamType,
      description,
      redactedEvidenceText: (result.fullExtractedText || result.extractedTextPreview || '').slice(0, 1500),
    };
  };

  const readableExtractedText = ocrMeta?.convertedText || result?.fullExtractedText || '';

  const handleCopyExtractedText = async () => {
    if (!readableExtractedText) return;
    await navigator.clipboard.writeText(readableExtractedText);
    setCopiedExtracted(true);
    setTimeout(() => setCopiedExtracted(false), 2000);
  };

  const handleDownloadExtractedText = () => {
    if (!readableExtractedText) return;
    const blob = new Blob([readableExtractedText], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'extracted-offer-text.txt';
    a.click();
    URL.revokeObjectURL(url);
  };

  const filteredFindings = (result?.findings || []).filter((f) =>
    findingFilter === 'ALL' ? true : f.type === findingFilter
  );

  const positiveSum = (result?.findings || [])
    .filter((f) => f.weightDelta > 0)
    .reduce((acc, f) => acc + f.weightDelta, 0);
  const negativeSum = (result?.findings || [])
    .filter((f) => f.weightDelta < 0)
    .reduce((acc, f) => acc + f.weightDelta, 0);

  return (
    <div className="space-y-6">
      {/* Dynamic Atmospheric Midnight Hero */}
      <section className="hero-canvas relative rounded-3xl overflow-hidden border border-slate-800/80 shadow-elevated">
        <div className="hero-dots absolute inset-0 pointer-events-none opacity-60" />

        <div className="relative z-10 p-6 sm:p-10 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
          {/* Left Hero Copy + Sample Cards */}
          <div className="lg:col-span-7 space-y-6">
            <motion.div
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-white/10 border border-white/15 text-slate-200 text-xs font-medium backdrop-blur-sm"
            >
              <span className="relative flex h-2 w-2">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75" />
                <span className="relative inline-flex rounded-full h-2 w-2 bg-emerald-400" />
              </span>
              <span>Live verification active · 100+ corporate domains indexed</span>
            </motion.div>

            <motion.h1
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.05 }}
              className="font-serif text-3xl sm:text-5xl font-medium tracking-[-0.02em] text-white leading-[1.08]"
            >
              Know if an offer is{' '}
              <span className="italic text-emerald-300">genuine</span> before you pay or share ID.
            </motion.h1>

            <motion.p
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.1 }}
              className="text-slate-300 text-sm sm:text-base max-w-xl leading-relaxed"
            >
              VerifyOffer inspects live DNS mail servers, spots lookalike company domains, converts scanned PDF offer images into readable text with OCR, and flags upfront fee traps in seconds.
            </motion.p>

            {/* Interactive 1-Click Sample Offer Cards */}
            <div className="space-y-2.5 pt-1">
              <div className="text-xs font-medium text-slate-400">
                Test live with a sample offer in 1 click:
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                {SAMPLE_PRESETS.map((preset) => (
                  <motion.button
                    key={preset.id}
                    type="button"
                    whileHover={{ y: -3 }}
                    whileTap={{ scale: 0.98 }}
                    onClick={() => applyPreset(preset)}
                    className="p-3.5 rounded-xl bg-white/[0.06] hover:bg-white/[0.11] border border-white/10 hover:border-white/25 text-left transition group"
                  >
                    <div className="flex items-center justify-between gap-2 mb-1.5">
                      <span className={`w-2 h-2 rounded-full ${preset.accentDot}`} />
                      <span className={`px-2 py-0.5 text-[10px] font-medium rounded-full border ${preset.badgeClass}`}>
                        {preset.badge}
                      </span>
                    </div>
                    <div className="text-xs font-semibold text-white group-hover:text-emerald-200 transition-colors">
                      {preset.title}
                    </div>
                    <div className="text-[11px] text-slate-400 mt-0.5 truncate">
                      {preset.subtitle}
                    </div>
                  </motion.button>
                ))}
              </div>
            </div>
          </div>

          {/* Right Live Inspection Pipeline Visualizer */}
          <div className="lg:col-span-5 space-y-3">
            <div className="rounded-2xl bg-slate-900/75 border border-white/10 p-5 backdrop-blur-md space-y-3">
              <div className="flex items-center justify-between text-xs pb-2 border-b border-white/10">
                <span className="font-medium text-slate-200 flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-indigo-300" />
                  4-Layer Verification Pipeline
                </span>
                <span className="font-mono text-[11px] text-emerald-300">Real-time</span>
              </div>

              <div className="space-y-2">
                {PIPELINE_LAYERS.map((layer, idx) => {
                  const Icon = layer.icon;
                  const highlighted = scanning
                    ? scanStageIdx === idx
                    : activePipelineIdx === idx;
                  return (
                    <motion.div
                      key={layer.title}
                      animate={{
                        backgroundColor: highlighted
                          ? 'rgba(255,255,255,0.09)'
                          : 'rgba(255,255,255,0.02)',
                        borderColor: highlighted
                          ? 'rgba(110, 231, 183, 0.35)'
                          : 'rgba(255,255,255,0.07)',
                      }}
                      className="p-3 rounded-xl border flex items-start gap-3 transition-colors"
                    >
                      <div
                        className={`w-8 h-8 rounded-lg flex items-center justify-center shrink-0 transition-colors ${
                          highlighted
                            ? 'bg-emerald-400/20 text-emerald-300'
                            : 'bg-white/5 text-slate-400'
                        }`}
                      >
                        <Icon className="w-4 h-4" />
                      </div>
                      <div className="min-w-0">
                        <div className="text-xs font-semibold text-white">{layer.title}</div>
                        <div className="text-[11px] text-slate-400 mt-0.5 leading-snug">
                          {layer.desc}
                        </div>
                      </div>
                    </motion.div>
                  );
                })}
              </div>

              {platformStats && (
                <div className="grid grid-cols-3 gap-2 pt-2 border-t border-white/10 text-center">
                  <div className="py-1.5 rounded-lg bg-white/[0.03]">
                    <div className="font-mono tabular-nums text-base font-bold text-white">
                      {platformStats.totalScans}
                    </div>
                    <div className="text-[10px] text-slate-400">Scanned</div>
                  </div>
                  <div className="py-1.5 rounded-lg bg-red-500/10">
                    <div className="font-mono tabular-nums text-base font-bold text-red-300">
                      {platformStats.highRiskCaught}
                    </div>
                    <div className="text-[10px] text-red-200/70">Scams caught</div>
                  </div>
                  <div className="py-1.5 rounded-lg bg-emerald-500/10">
                    <div className="font-mono tabular-nums text-base font-bold text-emerald-300">
                      {platformStats.verifiedLegitimate}
                    </div>
                    <div className="text-[10px] text-emerald-200/70">Verified safe</div>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      </section>

      {/* Live Threat Marquee Ticker */}
      {tickerItems.length > 0 && (
        <div className="bento-card rounded-xl py-2.5 px-3 overflow-hidden flex items-center gap-3">
          <span className="px-2.5 py-1 rounded-md bg-red-50 border border-red-200 text-red-700 text-[11px] font-semibold shrink-0">
            Recent alerts
          </span>
          <div className="overflow-hidden flex-1">
            <div className="ticker-track gap-6">
              {[...tickerItems, ...tickerItems].map((item, i) => (
                <button
                  key={`${item.id}-${i}`}
                  onClick={() => onOpenScamFeed(null)}
                  className="inline-flex items-center gap-2 text-xs text-slate-600 hover:text-slate-950 whitespace-nowrap transition"
                >
                  <span className="w-1.5 h-1.5 rounded-full bg-red-500" />
                  <span className="font-mono font-semibold text-slate-900">{item.targetDomain}</span>
                  <span className="text-slate-400">·</span>
                  <span className="text-slate-600">{item.scamType.replace('_', ' ')}</span>
                  <span className="text-slate-400">({item.upvotes} confirms)</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Interactive Offer Verification Workbench */}
      <section className="bento-card rounded-2xl p-5 sm:p-7">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-5 border-b border-slate-200/80">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-indigo-50 border border-indigo-100 flex items-center justify-center text-indigo-600">
              <FileSearch className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base sm:text-lg font-bold text-slate-900">
                Offer Verification Workbench
              </h2>
              <p className="text-xs text-slate-500">
                Paste offer text, upload a digital or scanned PDF, or check a recruiter email/URL.
              </p>
            </div>
          </div>

          <div className="inline-flex bg-slate-100 p-1 rounded-xl border border-slate-200/70 self-start">
            {[
              { id: 'text', label: 'Offer text', icon: FileText },
              { id: 'pdf', label: 'PDF & scanned OCR', icon: UploadCloud },
              { id: 'domain', label: 'Email or URL', icon: Globe },
            ].map((t) => {
              const Icon = t.icon;
              const active = activeTab === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setActiveTab(t.id)}
                  className={`relative flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors ${
                    active ? 'text-slate-900' : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="workbench-tab-pill"
                      transition={{ type: 'spring', stiffness: 420, damping: 32 }}
                      className="absolute inset-0 bg-white rounded-lg shadow-sm border border-slate-200/80"
                    />
                  )}
                  <Icon className="w-3.5 h-3.5 relative z-10" />
                  <span className="relative z-10">{t.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Form Inputs */}
        <div className="mt-5 grid grid-cols-1 md:grid-cols-3 gap-3.5 mb-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">Claimed company</label>
            <input
              type="text"
              value={companyNameInput}
              onChange={(e) => setCompanyNameInput(e.target.value)}
              placeholder="e.g. Infosys, Zoho, Razorpay"
              className="w-full px-3.5 py-2.5 text-sm rounded-xl bg-slate-50/60 focus:bg-white border border-slate-200 focus:border-indigo-500 text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/15 transition"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">Recruiter email</label>
            <input
              type="email"
              value={recruiterEmail}
              onChange={(e) => setRecruiterEmail(e.target.value)}
              placeholder="e.g. hr@infosys-careers-india.com"
              className="w-full px-3.5 py-2.5 text-sm rounded-xl bg-slate-50/60 focus:bg-white border border-slate-200 focus:border-indigo-500 text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/15 font-mono transition"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">Job posting URL</label>
            <input
              type="text"
              value={jobUrl}
              onChange={(e) => setJobUrl(e.target.value)}
              placeholder="https://careers.company.com/job/123"
              className="w-full px-3.5 py-2.5 text-sm rounded-xl bg-slate-50/60 focus:bg-white border border-slate-200 focus:border-indigo-500 text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/15 font-mono transition"
            />
          </div>
        </div>

        <AnimatePresence mode="wait">
          {activeTab === 'text' && (
            <motion.div
              key="tab-text"
              initial={{ opacity: 0, y: 6 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -4 }}
              transition={{ duration: 0.15 }}
              className="mb-4"
            >
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">
                Offer letter or recruiter message
              </label>
              <textarea
                rows={5}
                value={offerText}
                onChange={(e) => setOfferText(e.target.value)}
                placeholder="Paste the email body, offer letter paragraphs, or WhatsApp recruiter message here..."
                className="w-full p-3.5 text-sm rounded-xl bg-slate-50/60 focus:bg-white border border-slate-200 focus:border-indigo-500 text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500/15 leading-relaxed transition"
              />
            </motion.div>
          )}

          {activeTab === 'pdf' && (
            <motion.div
              key="tab-pdf"
              initial={{ opacity: 0, y: 6 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -4 }}
              transition={{ duration: 0.15 }}
              className="mb-4 space-y-3"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <label className="text-xs font-semibold text-slate-700">
                  Offer PDF (supports digital text and scanned images inside PDFs, up to 10 MB)
                </label>
                <button
                  type="button"
                  disabled={scanning}
                  onClick={handleTestSampleScannedPdf}
                  className="inline-flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-semibold bg-indigo-50 hover:bg-indigo-100 text-indigo-700 border border-indigo-200 transition"
                >
                  <ImageIcon className="w-3.5 h-3.5" />
                  <span>Load sample scanned-image scam PDF</span>
                </button>
              </div>

              <label
                onDragOver={(e) => {
                  e.preventDefault();
                  setIsDragging(true);
                }}
                onDragLeave={() => setIsDragging(false)}
                onDrop={handleDropPdf}
                className={`flex flex-col items-center justify-center w-full h-36 rounded-2xl border-2 border-dashed cursor-pointer transition ${
                  isDragging
                    ? 'border-indigo-500 bg-indigo-50/70'
                    : 'border-slate-300 bg-slate-50/70 hover:bg-slate-100/60 hover:border-slate-400'
                }`}
              >
                <UploadCloud className={`w-7 h-7 mb-2 ${isDragging ? 'text-indigo-600' : 'text-slate-500'}`} />
                <span className="text-sm font-semibold text-slate-800">
                  {pdfFile ? pdfFile.name : 'Click or drag & drop an Offer Letter .PDF'}
                </span>
                <span className="text-xs text-slate-500 mt-1">
                  {pdfFile
                    ? `${(pdfFile.size / 1024).toFixed(1)} KB selected — ready for OCR & forensic check`
                    : 'Embedded images & scanned pages are converted into readable text automatically'}
                </span>
                <input
                  type="file"
                  accept="application/pdf,.pdf"
                  className="hidden"
                  onChange={(e) => {
                    setPdfFile(e.target.files?.[0] || null);
                    setOcrMeta(null);
                  }}
                />
              </label>

              <label className="flex items-start gap-2.5 p-3.5 rounded-xl bg-slate-50 border border-slate-200 cursor-pointer">
                <input
                  type="checkbox"
                  checked={enableImageOcr}
                  onChange={(e) => setEnableImageOcr(e.target.checked)}
                  className="mt-0.5 rounded border-slate-300 text-indigo-600"
                />
                <div className="text-xs">
                  <span className="font-semibold text-slate-900 flex items-center gap-1.5">
                    <ScanText className="w-3.5 h-3.5 text-indigo-600" />
                    Deep OCR Mode: Read text from scanned images inside PDF
                  </span>
                  <span className="text-slate-500 block mt-0.5">
                    Renders scanned pages &amp; extracts embedded images, converts them to readable text with Tesseract OCR, and inspects them.
                  </span>
                </div>
              </label>
            </motion.div>
          )}
        </AnimatePresence>

        {error && (
          <div className="mb-4 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs flex items-center gap-2">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-2">
          <p className="text-xs text-slate-500">
            Guest verification enabled — results include DNS/MX diagnostics and SHA-256 evidence digest.
          </p>
          <motion.button
            type="button"
            whileHover={{ scale: 1.01 }}
            whileTap={{ scale: 0.98 }}
            disabled={scanning}
            onClick={() => runAnalysis()}
            className="w-full sm:w-auto px-6 py-3 rounded-xl text-sm font-semibold bg-[#0B1221] hover:bg-indigo-950 text-white shadow-sm transition inline-flex items-center justify-center gap-2 disabled:opacity-60"
          >
            <span>{scanning ? 'Running verification...' : 'Run forensic check'}</span>
            <ArrowRight className="w-4 h-4" />
          </motion.button>
        </div>
      </section>

      {/* Animated Progress & Forensic Audit Report */}
      <AnimatePresence mode="wait">
        {scanning && (
          <motion.div
            key="scanning-loader"
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -12 }}
            className="bento-card rounded-2xl p-8 text-center space-y-3"
          >
            <div className="w-10 h-10 rounded-full border-2 border-indigo-600 border-t-transparent animate-spin mx-auto" />
            <div className="text-sm font-semibold text-slate-900">
              {ocrStatus ? ocrStatus.message : SCAN_STAGES[scanStageIdx]}
            </div>
            {ocrStatus && (
              <div className="max-w-md mx-auto space-y-1.5">
                <div className="h-2 rounded-full bg-slate-200 overflow-hidden">
                  <motion.div
                    className="h-full bg-indigo-600"
                    animate={{ width: `${ocrStatus.progress}%` }}
                    transition={{ duration: 0.2 }}
                  />
                </div>
                <div className="font-mono tabular-nums text-xs text-slate-500">
                  {ocrStatus.progress}% OCR completed
                </div>
              </div>
            )}
          </motion.div>
        )}

        {!scanning && result && (
          <motion.section
            key={`result-${result.id || result.offerTextHash}`}
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
            className="bento-card rounded-2xl p-6 sm:p-8 space-y-6"
          >
            <div className="flex flex-col lg:flex-row gap-8 items-start justify-between">
              {/* Left Score & Technical Diagnostics */}
              <div className="w-full lg:w-72 shrink-0 space-y-4">
                <div className="p-5 rounded-2xl bg-slate-50 border border-slate-200/90">
                  <AuthenticityGauge score={result.authenticityScore} verdict={result.verdict} />

                  {/* Score Math Waterfall */}
                  <div className="mt-4 pt-4 border-t border-slate-200 space-y-1.5 text-xs">
                    <div className="flex justify-between text-slate-500">
                      <span>Base calibration</span>
                      <span className="font-mono tabular-nums text-slate-700">70</span>
                    </div>
                    <div className="flex justify-between text-emerald-700">
                      <span>Trust signals</span>
                      <span className="font-mono tabular-nums font-semibold">+{positiveSum}</span>
                    </div>
                    <div className="flex justify-between text-red-700">
                      <span>Risk penalties</span>
                      <span className="font-mono tabular-nums font-semibold">{negativeSum}</span>
                    </div>
                    <div className="flex justify-between pt-1.5 border-t border-slate-200 font-semibold text-slate-900">
                      <span>Final index</span>
                      <span className="font-mono tabular-nums">{result.authenticityScore}/100</span>
                    </div>
                  </div>
                </div>

                {/* Live DNS / MX Telemetry Card */}
                <div className="p-4 rounded-2xl bg-white border border-slate-200 space-y-2.5 text-xs">
                  <div className="font-semibold text-slate-900 flex items-center gap-1.5">
                    <Server className="w-3.5 h-3.5 text-indigo-600" />
                    <span>Domain &amp; DNS telemetry</span>
                  </div>
                  <div className="flex justify-between gap-2">
                    <span className="text-slate-500">Domain</span>
                    <span className="font-mono text-slate-900 truncate max-w-[150px]">
                      {result.dnsDetails?.extractedDomain || '—'}
                    </span>
                  </div>
                  <div className="flex justify-between gap-2">
                    <span className="text-slate-500">DNS A-record</span>
                    <span className={`font-semibold ${result.dnsValid ? 'text-emerald-700' : 'text-red-700'}`}>
                      {result.dnsValid ? 'Resolved' : 'Failed'}
                    </span>
                  </div>
                  <div className="flex justify-between gap-2">
                    <span className="text-slate-500">MX mail server</span>
                    <span className={`font-semibold ${result.mxValid ? 'text-emerald-700' : 'text-red-700'}`}>
                      {result.mxValid ? 'Active' : 'Missing'}
                    </span>
                  </div>
                  {result.lookalikeTarget && (
                    <div className="flex justify-between gap-2">
                      <span className="text-slate-500">Impersonates</span>
                      <span className="font-mono font-semibold text-red-700">{result.lookalikeTarget}</span>
                    </div>
                  )}
                  {result.dnsDetails?.mxRecords?.length > 0 && (
                    <div className="pt-2 border-t border-slate-100">
                      <div className="text-[11px] text-slate-500 mb-1">MX records</div>
                      <div className="font-mono text-[10px] text-slate-600 break-all space-y-0.5">
                        {result.dnsDetails.mxRecords.slice(0, 2).map((mx, i) => (
                          <div key={i}>{mx}</div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              </div>

              {/* Right Audit Breakdown */}
              <div className="flex-1 w-full space-y-5">
                <div className="flex flex-wrap items-start justify-between gap-3 pb-4 border-b border-slate-200">
                  <div>
                    <h3 className="text-xl font-bold text-slate-900">Forensic Verdict Card</h3>
                    <div className="font-mono text-[11px] text-slate-500 mt-1 truncate max-w-xs sm:max-w-md">
                      SHA-256: {result.offerTextHash}
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    {result.verdict !== 'VERIFIED_LEGITIMATE' && (
                      <button
                        type="button"
                        onClick={() => onOpenScamFeed(buildCaughtScamDraft())}
                        className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold bg-red-600 hover:bg-red-700 text-white transition"
                      >
                        <ShieldAlert className="w-3.5 h-3.5" />
                        <span>Report scam</span>
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={handleCopyVerdict}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 transition"
                    >
                      {copied ? <Check className="w-3.5 h-3.5 text-emerald-600" /> : <Copy className="w-3.5 h-3.5" />}
                      <span>{copied ? 'Copied' : 'Copy verdict'}</span>
                    </button>
                    <button
                      type="button"
                      onClick={handleDownloadVerdict}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold bg-[#0B1221] hover:bg-slate-800 text-white transition"
                    >
                      <Download className="w-3.5 h-3.5" />
                      <span>Download report</span>
                    </button>
                  </div>
                </div>

                {/* Extracted Readable Text Panel */}
                {readableExtractedText && (
                  <div className="p-4 rounded-2xl bg-indigo-50/40 border border-indigo-200/70 space-y-2.5">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2 flex-wrap">
                        <ScanText className="w-4 h-4 text-indigo-700" />
                        <span className="text-xs font-bold text-slate-900">
                          Converted readable text
                        </span>
                        {ocrMeta && (
                          <span className="px-2.5 py-0.5 rounded-full text-[11px] font-medium bg-white text-indigo-700 border border-indigo-200">
                            {ocrMeta.pageCount} page{ocrMeta.pageCount > 1 ? 's' : ''} · {ocrMeta.ocrImagesProcessed} scanned image{ocrMeta.ocrImagesProcessed === 1 ? '' : 's'} OCR&apos;d
                          </span>
                        )}
                      </div>

                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => toggleReadAloud(readableExtractedText)}
                          className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-semibold border transition ${
                            isSpeaking
                              ? 'bg-red-50 text-red-700 border-red-200'
                              : 'bg-white hover:bg-slate-50 text-slate-800 border-slate-200'
                          }`}
                        >
                          {isSpeaking ? <Square className="w-3 h-3" /> : <Volume2 className="w-3.5 h-3.5 text-indigo-600" />}
                          <span>{isSpeaking ? 'Stop reading' : 'Read aloud'}</span>
                        </button>
                        <button
                          type="button"
                          onClick={handleCopyExtractedText}
                          className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-semibold bg-white hover:bg-slate-50 text-slate-700 border border-slate-200 transition"
                        >
                          {copiedExtracted ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                          <span>{copiedExtracted ? 'Copied' : 'Copy text'}</span>
                        </button>
                        <button
                          type="button"
                          onClick={handleDownloadExtractedText}
                          className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-semibold bg-white hover:bg-slate-50 text-slate-700 border border-slate-200 transition"
                        >
                          <Download className="w-3 h-3" />
                          <span>.txt</span>
                        </button>
                      </div>
                    </div>

                    <pre className="max-h-52 overflow-y-auto whitespace-pre-wrap font-mono text-xs text-slate-800 bg-white p-3.5 rounded-xl border border-slate-200 leading-relaxed">
                      {readableExtractedText}
                    </pre>
                  </div>
                )}

                {/* Finding Filter Bar */}
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
                    Inspection findings ({filteredFindings.length})
                  </span>
                  <div className="inline-flex gap-1 bg-slate-100 p-1 rounded-lg">
                    {[
                      { id: 'ALL', label: 'All' },
                      { id: 'RED_FLAG', label: 'Red flags' },
                      { id: 'GREEN_FLAG', label: 'Trust signals' },
                    ].map((f) => (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => setFindingFilter(f.id)}
                        className={`px-2.5 py-1 rounded-md text-xs font-medium transition ${
                          findingFilter === f.id
                            ? 'bg-white text-slate-900 shadow-sm'
                            : 'text-slate-600 hover:text-slate-900'
                        }`}
                      >
                        {f.label}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Staggered Findings Grid */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  {filteredFindings.map((f, idx) => {
                    const isRed = f.type === 'RED_FLAG';
                    const isGreen = f.type === 'GREEN_FLAG';
                    const accent = isRed
                      ? 'border-l-red-500 bg-red-50/35'
                      : isGreen
                      ? 'border-l-emerald-600 bg-emerald-50/35'
                      : 'border-l-amber-500 bg-amber-50/35';
                    const Icon = isRed ? AlertCircle : isGreen ? CheckCircle2 : Info;
                    const iconColor = isRed ? 'text-red-600' : isGreen ? 'text-emerald-700' : 'text-amber-600';

                    return (
                      <motion.div
                        key={idx}
                        initial={{ opacity: 0, y: 8 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: idx * 0.04 }}
                        className={`p-4 rounded-xl border border-slate-200 border-l-4 ${accent}`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="flex items-center gap-2">
                            <Icon className={`w-4 h-4 shrink-0 ${iconColor}`} />
                            <span className="text-xs sm:text-[13px] font-bold text-slate-900">
                              {f.title}
                            </span>
                          </div>
                          <span
                            className={`font-mono tabular-nums text-[11px] font-semibold px-2 py-0.5 rounded-md ${
                              f.weightDelta >= 0
                                ? 'bg-emerald-100 text-emerald-800'
                                : 'bg-red-100 text-red-800'
                            }`}
                          >
                            {f.weightDelta >= 0 ? `+${f.weightDelta}` : f.weightDelta}
                          </span>
                        </div>
                        <p className="text-xs text-slate-600 mt-1.5 leading-relaxed">{f.detail}</p>
                      </motion.div>
                    );
                  })}
                </div>

                {/* Actionable Guidance */}
                {result.safetyAdvice?.length > 0 && (
                  <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200">
                    <div className="flex items-center justify-between mb-2">
                      <div className="flex items-center gap-1.5 text-xs font-bold text-slate-900">
                        <AlertTriangle className="w-4 h-4 text-amber-600" />
                        <span>Recommended next steps</span>
                      </div>
                      {result.verdict !== 'VERIFIED_LEGITIMATE' && (
                        <button
                          type="button"
                          onClick={() => onOpenScamFeed(buildCaughtScamDraft())}
                          className="text-xs text-red-700 hover:text-red-800 font-semibold underline underline-offset-4"
                        >
                          Report to Scam Ledger →
                        </button>
                      )}
                    </div>
                    <ul className="space-y-1.5 text-xs text-slate-700">
                      {result.safetyAdvice.map((tip, i) => (
                        <li key={i} className="flex items-start gap-2">
                          <span className="text-indigo-600 font-bold">•</span>
                          <span>{tip}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            </div>
          </motion.section>
        )}
      </AnimatePresence>
    </div>
  );
}
