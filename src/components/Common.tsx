import { useEffect, useState } from 'react';
import { defaultAvatarGenderForName } from '../lib/formatters';
import { AvatarGender, getHazardMeta, HazardCategory, ReportSeverity, TrafficStatus } from '../types/models';
import { HAZARD_ICON_MAP, PRESERVED_BRAND_ASSETS } from '../assets/premiumAssets';
import { PremiumIsometricIcon } from './PremiumIcons';

export function GenderAvatar({
  gender,
  className = 'w-10 h-10',
}: {
  gender: AvatarGender;
  className?: string;
}) {
  if (gender === 'MALE') {
    return (
      <svg viewBox="0 0 100 100" className={className} aria-label="Profile avatar">
        <defs>
          <linearGradient id="crMaleBg" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor="#1A73E8" />
            <stop offset="100%" stopColor="#0D47A1" />
          </linearGradient>
        </defs>
        <circle cx="50" cy="50" r="50" fill="url(#crMaleBg)" />
        <circle cx="50" cy="41" r="16" fill="#FFF0E0" />
        <path
          d="M33 38 C37 20, 63 20, 67 38 L61 35 L39 35 Z"
          fill="#2C1B18"
        />
        <path
          d="M14 100 C20 60, 80 60, 86 100 Z"
          fill="#0D233A"
        />
        <path d="M43 56 L50 67 L57 56 Z" fill="#FFFFFF" />
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 100 100" className={className} aria-label="Profile avatar">
      <defs>
        <linearGradient id="crFemaleBg" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stopColor="#E91E63" />
          <stop offset="100%" stopColor="#880E4F" />
        </linearGradient>
      </defs>
      <circle cx="50" cy="50" r="50" fill="url(#crFemaleBg)" />
      <path d="M26 75 C22 20, 78 20, 74 75 L68 100 L32 100 Z" fill="#2C1B18" />
      <circle cx="50" cy="41" r="15" fill="#FFF0E0" />
      <path
        d="M33 41 C38 22, 62 22, 67 41 C58 36, 42 36, 33 41 Z"
        fill="#2C1B18"
      />
      <path d="M16 100 C24 58, 76 58, 84 100 Z" fill="#C2185B" />
    </svg>
  );
}

export function getEffectiveGender(displayName: string, avatarColorIndex: number): AvatarGender {
  if (avatarColorIndex === 1) return 'MALE';
  if (avatarColorIndex === 2) return 'FEMALE';
  return defaultAvatarGenderForName(displayName);
}

export function HazardBadgeIcon({
  category,
  size = 'md',
  overrideSeverity,
}: {
  category: HazardCategory;
  size?: 'sm' | 'md' | 'lg';
  overrideSeverity?: ReportSeverity;
}) {
  const meta = getHazardMeta(category);
  const sev = overrideSeverity ?? meta.severity;
  const px = size === 'sm' ? 30 : size === 'lg' ? 48 : 40;
  const iconKey = sev === 'CONFIRMED' ? 'haz_confirmed' : HAZARD_ICON_MAP[category];

  return (
    <div
      className="shrink-0 flex items-center justify-center"
      title={meta.label}
      aria-label={meta.label}
    >
      <PremiumIsometricIcon icon={iconKey} size={px} />
    </div>
  );
}

export function TrafficLegend({ status = 'LIVE' }: { status?: TrafficStatus }) {
  const statusMap: Record<TrafficStatus, { label: string; color: string }> = {
    LIVE: { label: 'Live', color: '#16A34A' },
    LOADING: { label: 'Updating', color: '#1A73E8' },
    STALE: { label: 'Stale', color: '#D97706' },
    UNAVAILABLE: { label: 'Offline', color: '#64748B' },
  };
  const s = statusMap[status];

  return (
    <div className="rounded-2xl border border-[#e3e8f0] dark:border-[#1f2e42] cr-glass cr-shadow-float px-3.5 py-2.5 flex flex-col gap-1.5">
      <div className="flex items-center justify-between gap-3">
        <span className="text-[12px] font-bold text-[#0f1e36] dark:text-[#f3f6fb] whitespace-nowrap">
          Traffic Conditions
        </span>
        <span
          className="text-[11px] font-semibold whitespace-nowrap"
          style={{ color: s.color }}
        >
          {s.label}
        </span>
      </div>
      <div className="flex items-center gap-3 text-[11px] text-[#566070] dark:text-[#aeb8c7]">
        <span className="flex items-center gap-1.5 whitespace-nowrap">
          <span className="w-2.5 h-1 rounded-full bg-[#16A34A]" /> Free
        </span>
        <span className="flex items-center gap-1.5 whitespace-nowrap">
          <span className="w-2.5 h-1 rounded-full bg-[#F59E0B]" /> Mod
        </span>
        <span className="flex items-center gap-1.5 whitespace-nowrap">
          <span className="w-2.5 h-1 rounded-full bg-[#D32F2F]" /> Heavy
        </span>
        <span className="flex items-center gap-1.5 whitespace-nowrap">
          <span className="w-2.5 h-1 rounded-full bg-[#7F1D1D]" /> Severe
        </span>
      </div>
    </div>
  );
}

export function SplashScreen({ onFinished }: { onFinished: () => void }) {
  useEffect(() => {
    const t = setTimeout(onFinished, 1450);
    return () => clearTimeout(t);
  }, [onFinished]);

  return (
    <div className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-[#f8fafd] overflow-hidden">
      <div
        className="pointer-events-none absolute inset-0"
        style={{
          background:
            'radial-gradient(circle at 50% 42%, rgba(232,240,254,0.85) 0%, rgba(232,240,254,0.22) 48%, transparent 74%)',
        }}
      />
      <div className="relative flex flex-col items-center animate-cr-splash-logo">
        <img
          src={PRESERVED_BRAND_ASSETS.splashLogo}
          alt="ContextRoute AI Logo"
          className="w-36 h-36 object-contain drop-shadow-sm"
        />
        <h1 className="mt-5 text-[32px] font-bold tracking-[-0.02em] text-[#0f1e36] font-display">
          ContextRoute <span className="text-[#1a73e8]">AI</span>
        </h1>
        <p className="mt-1.5 text-[15px] text-[#566070]">
          Context-Aware Intelligent Navigation
        </p>
      </div>

      <div className="absolute bottom-16 w-[200px] h-1.5 rounded-full bg-[#e3e8f0] overflow-hidden">
        <div className="h-full w-full bg-[#1a73e8] animate-cr-splash-bar rounded-full" />
      </div>

      <p className="absolute bottom-5 text-[11px] font-medium text-[#737e8f]">
        Made by Team ATS
      </p>
    </div>
  );
}

export function SafeImage({
  src,
  alt,
  className = '',
}: {
  src: string;
  alt: string;
  className?: string;
}) {
  const [failed, setFailed] = useState(false);
  if (failed || !src) {
    return (
      <div
        className={`flex items-center justify-center bg-gradient-to-br from-[#e8f0fe] to-[#edf2f9] dark:from-[#162233] dark:to-[#0b121c] text-[#1a73e8] dark:text-[#8ab4f8] text-xs font-medium px-2 text-center ${className}`}
      >
        {alt}
      </div>
    );
  }
  return (
    <img
      src={src}
      alt={alt}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className={className}
    />
  );
}
