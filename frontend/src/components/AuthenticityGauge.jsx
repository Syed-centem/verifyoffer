import React, { useEffect, useState } from 'react';
import { motion } from 'framer-motion';

export default function AuthenticityGauge({ score = 0, verdict }) {
  const clamped = Math.max(0, Math.min(100, score));
  const [displayScore, setDisplayScore] = useState(0);

  useEffect(() => {
    let frame;
    const start = performance.now();
    const duration = 750;
    const animate = (now) => {
      const progress = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - progress, 3);
      setDisplayScore(Math.round(clamped * eased));
      if (progress < 1) frame = requestAnimationFrame(animate);
    };
    frame = requestAnimationFrame(animate);
    return () => cancelAnimationFrame(frame);
  }, [clamped]);

  const radius = 60;
  const circumference = 2 * Math.PI * radius;
  const arcFraction = 0.75;
  const arcLength = circumference * arcFraction;
  const dashOffset = arcLength - (clamped / 100) * arcLength;

  const palette =
    verdict === 'VERIFIED_LEGITIMATE'
      ? {
          stroke: '#059669',
          ringBg: '#D1FAE5',
          text: 'text-emerald-700',
          label: 'Verified legitimate',
          badge: 'bg-emerald-50 border-emerald-200 text-emerald-800',
        }
      : verdict === 'SUSPICIOUS_REVIEW_NEEDED'
      ? {
          stroke: '#D97706',
          ringBg: '#FEF3C7',
          text: 'text-amber-700',
          label: 'Caution — review needed',
          badge: 'bg-amber-50 border-amber-200 text-amber-800',
        }
      : {
          stroke: '#DC2626',
          ringBg: '#FEE2E2',
          text: 'text-red-700',
          label: 'High-risk scam',
          badge: 'bg-red-50 border-red-200 text-red-800',
        };

  return (
    <div className="flex flex-col items-center justify-center">
      <div className="relative w-44 h-40 flex items-center justify-center">
        <svg className="w-44 h-44 -rotate-[225deg]" viewBox="0 0 154 154">
          <circle
            cx="77"
            cy="77"
            r={radius}
            fill="none"
            stroke="#E2E8F0"
            strokeWidth="11"
            strokeLinecap="round"
            strokeDasharray={`${arcLength} ${circumference}`}
          />
          <motion.circle
            cx="77"
            cy="77"
            r={radius}
            fill="none"
            stroke={palette.stroke}
            strokeWidth="11"
            strokeLinecap="round"
            strokeDasharray={`${arcLength} ${circumference}`}
            initial={{ strokeDashoffset: arcLength }}
            animate={{ strokeDashoffset: dashOffset }}
            transition={{ duration: 0.85, ease: [0.22, 1, 0.36, 1] }}
          />
        </svg>

        <div className="absolute inset-0 flex flex-col items-center justify-center pt-2">
          <span className="text-[11px] font-medium text-slate-500">Authenticity</span>
          <span className={`font-mono tabular-nums text-4xl font-bold mt-0.5 ${palette.text}`}>
            {displayScore}
            <span className="text-base font-medium text-slate-400">/100</span>
          </span>
        </div>
      </div>

      <span className={`px-3.5 py-1 rounded-full text-xs font-semibold border ${palette.badge}`}>
        {palette.label}
      </span>
    </div>
  );
}
