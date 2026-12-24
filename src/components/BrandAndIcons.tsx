import React from 'react';
import type { AvatarGender, HazardCategoryId, TrafficStatus } from '../types';
import { getHazardCategory } from '../data/catalog';
import { defaultAvatarGenderForName } from '../utils/formatters';

export const ContextRouteBrand: React.FC<{
  onBlue?: boolean;
  className?: string;
}> = ({ onBlue = false, className = '' }) => (
  <span className={`font-display font-bold tracking-tight whitespace-nowrap shrink-0 ${className}`}>
    <span className={onBlue ? 'text-white' : 'text-[#092C64] dark:text-white'}>
      ContextRoute{' '}
    </span>
    <span className={onBlue ? 'text-[#9CCAFF]' : 'text-[#005BDB] dark:text-[#8AB4F8]'}>
      AI
    </span>
  </span>
);

export const GenderAvatar: React.FC<{
  displayName?: string;
  genderOverride?: number;
  photoDataUrl?: string;
  size?: number;
  className?: string;
}> = ({ displayName = '', genderOverride = 0, photoDataUrl = '', size = 40, className = '' }) => {
  if (photoDataUrl) {
    return (
      <img
        src={photoDataUrl}
        alt={displayName || 'Profile'}
        style={{ width: size, height: size }}
        className={`rounded-full object-cover ${className}`}
      />
    );
  }

  const gender: AvatarGender =
    genderOverride === 1
      ? 'MALE'
      : genderOverride === 2
      ? 'FEMALE'
      : defaultAvatarGenderForName(displayName);

  const gradId = gender === 'MALE' ? 'cr-avatar-male' : 'cr-avatar-female';
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 100 100"
      className={`rounded-full shrink-0 ${className}`}
      aria-label={displayName || 'User avatar'}
    >
      <defs>
        <linearGradient id={gradId} x1="0" y1="0" x2="1" y2="1">
          {gender === 'MALE' ? (
            <>
              <stop offset="0%" stopColor="#005BDB" />
              <stop offset="100%" stopColor="#0D47A1" />
            </>
          ) : (
            <>
              <stop offset="0%" stopColor="#438FFF" />
              <stop offset="100%" stopColor="#092C64" />
            </>
          )}
        </linearGradient>
      </defs>
      <circle cx="50" cy="50" r="50" fill={`url(#${gradId})`} />
      {gender === 'MALE' ? (
        <>
          <circle cx="50" cy="41" r="16" fill="#FFF0E0" />
          <path
            d="M33 38 C37 21, 63 21, 67 38 L61 35 L39 35 Z"
            fill="#2C1B18"
          />
          <path d="M14 100 C20 59, 80 59, 86 100 Z" fill="#0D233A" />
          <path d="M43 56 L50 67 L57 56 Z" fill="#FFFFFF" />
        </>
      ) : (
        <>
          <path
            d="M26 75 C22 20, 78 20, 74 75 L67 100 L33 100 Z"
            fill="#2C1B18"
          />
          <circle cx="50" cy="41" r="15" fill="#FFF0E0" />
          <path
            d="M33 41 C38 22, 62 22, 67 41 C57 36, 43 36, 33 41 Z"
            fill="#2C1B18"
          />
          <path d="M16 100 C24 58, 76 58, 84 100 Z" fill="#1254B5" />
        </>
      )}
    </svg>
  );
};

export const HazardIsoIcon: React.FC<{
  category: HazardCategoryId;
  size?: number;
  className?: string;
}> = ({ category, size = 44, className = '' }) => {
  const def = getHazardCategory(category);
  const bg = def.color;
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 64 64"
      fill="none"
      className={`shrink-0 ${className}`}
      aria-hidden="true"
    >
      {/* Isometric diamond shadow base */}
      <path d="M32 58 L8 45 L32 32 L56 45 Z" fill={bg} opacity="0.16" />
      <path d="M32 53 L12 42 L32 31 L52 42 Z" fill={bg} opacity="0.28" />
      {/* Extruded isometric plinth */}
      <path d="M12 38 L32 49 L32 53 L12 42 Z" fill={bg} opacity="0.55" />
      <path d="M52 38 L32 49 L32 53 L52 42 Z" fill={bg} opacity="0.8" />
      <path d="M32 27 L52 38 L32 49 L12 38 Z" fill="#FFFFFF" stroke={bg} strokeWidth="2" />
      {/* Category glyph inside isometric platform */}
      {category === 'pothole' && (
        <>
          <ellipse cx="32" cy="38" rx="11" ry="6" fill="#334155" />
          <ellipse cx="32" cy="39" rx="7" ry="3.5" fill="#0F172A" />
          <path d="M24 35 L27 32 M40 35 L37 32" stroke="#D97706" strokeWidth="2" strokeLinecap="round" />
        </>
      )}
      {category === 'damaged_road' && (
        <>
          <path d="M22 39 L30 35 L33 41 L42 35" stroke="#EA580C" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
          <path d="M26 32 L32 36 L38 31" stroke="#334155" strokeWidth="2" strokeLinecap="round" />
        </>
      )}
      {category === 'road_construction' && (
        <>
          <rect x="21" y="21" width="22" height="10" rx="2" fill="#F59E0B" stroke="#92400E" strokeWidth="1.5" />
          <path d="M25 21 L29 31 M33 21 L37 31" stroke="#1E293B" strokeWidth="2.5" />
          <path d="M25 31 V40 M39 31 V40" stroke="#475569" strokeWidth="2.5" strokeLinecap="round" />
        </>
      )}
      {category === 'waterlogging' && (
        <>
          <path d="M19 37 Q25 32 32 37 T45 37" stroke="#0284C7" strokeWidth="3" strokeLinecap="round" fill="none" />
          <path d="M21 42 Q26 38 32 42 T43 42" stroke="#38BDF8" strokeWidth="2.5" strokeLinecap="round" fill="none" />
          <path d="M32 18 C32 18 26 25 26 29 A6 6 0 0 0 38 29 C38 25 32 18 32 18 Z" fill="#0EA5E9" />
        </>
      )}
      {category === 'accident_obstruction' && (
        <>
          <path d="M32 17 L45 39 H19 Z" fill="#DC2626" stroke="#FFFFFF" strokeWidth="2" strokeLinejoin="round" />
          <path d="M32 25 V32" stroke="#FFFFFF" strokeWidth="2.8" strokeLinecap="round" />
          <circle cx="32" cy="35.5" r="1.8" fill="#FFFFFF" />
        </>
      )}
      {category === 'fallen_tree' && (
        <>
          <path d="M19 38 L45 34" stroke="#78350F" strokeWidth="4" strokeLinecap="round" />
          <circle cx="40" cy="27" r="7" fill="#15803D" />
          <circle cx="33" cy="28" r="5" fill="#22C55E" />
        </>
      )}
      {category === 'road_blockage' && (
        <>
          <circle cx="32" cy="28" r="11" fill="#B91C1C" stroke="#FFFFFF" strokeWidth="2" />
          <rect x="25" y="26" width="14" height="4" rx="1.5" fill="#FFFFFF" />
        </>
      )}
      {category === 'congestion' && (
        <>
          <rect x="20" y="28" width="14" height="8" rx="2.5" fill="#E11D48" />
          <rect x="29" y="23" width="14" height="8" rx="2.5" fill="#BE123C" stroke="#FFFFFF" strokeWidth="1" />
          <circle cx="24" cy="37" r="2" fill="#1E293B" />
          <circle cx="31" cy="37" r="2" fill="#1E293B" />
        </>
      )}
      {category === 'unsafe_unlit_stretch' && (
        <>
          <path d="M26 40 V19 H35" stroke="#334155" strokeWidth="2.5" strokeLinecap="round" />
          <circle cx="37" cy="22" r="5" fill="#4338CA" />
          <path d="M37 27 L29 38 H45 Z" fill="#6366F1" opacity="0.28" />
        </>
      )}
      {category === 'lane_closure' && (
        <>
          <path d="M32 18 L40 39 H24 Z" fill="#F97316" stroke="#9A3412" strokeWidth="1.2" />
          <rect x="28" y="26" width="8" height="3" fill="#FFFFFF" />
          <rect x="26" y="33" width="12" height="3" fill="#FFFFFF" />
        </>
      )}
      {category === 'object_on_road' && (
        <>
          <path d="M23 30 L32 25 L41 30 L41 39 L32 43 L23 39 Z" fill="#D97706" stroke="#78350F" strokeWidth="1.4" />
          <path d="M23 30 L32 34 L41 30 M32 34 V43" stroke="#FEF3C7" strokeWidth="1.4" />
        </>
      )}
      {category === 'low_visibility' && (
        <>
          <path d="M20 26 H44 M17 31 H47 M22 36 H42" stroke="#475569" strokeWidth="3" strokeLinecap="round" />
          <circle cx="32" cy="20" r="3.5" fill="#94A3B8" />
        </>
      )}
      {category === 'other_hazard' && (
        <>
          <circle cx="32" cy="28" r="10" fill="#475569" />
          <path d="M32 23 V29" stroke="#FFFFFF" strokeWidth="2.5" strokeLinecap="round" />
          <circle cx="32" cy="33" r="1.6" fill="#FFFFFF" />
        </>
      )}
    </svg>
  );
};

export const TrafficLegend: React.FC<{ status: TrafficStatus }> = ({ status }) => {
  const statusMap: Record<TrafficStatus, { label: string; color: string }> = {
    LIVE: { label: 'Live', color: '#1E8E3E' },
    LOADING: { label: 'Updating...', color: '#005BDB' },
    STALE: { label: 'Stale', color: '#F57C00' },
    UNAVAILABLE: { label: 'Offline', color: '#757575' },
  };
  const meta = statusMap[status];

  return (
    <div className="p-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] shadow-lg min-w-[236px]">
      <div className="flex items-center justify-between gap-2 mb-2.5">
        <span className="text-xs font-semibold text-[#101C32] dark:text-white">
          Traffic Conditions
        </span>
        <span
          className="text-[11px] font-semibold"
          style={{ color: meta.color }}
        >
          {meta.label}
        </span>
      </div>
      <div className="grid grid-cols-2 gap-x-3 gap-y-1.5 text-[11px] text-[#465873] dark:text-[#BDC1C6]">
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full bg-[#1E8E3E]" />
          <span>Free flow</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full bg-[#F57C00]" />
          <span>Moderate</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full bg-[#D32F2F]" />
          <span>Heavy</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full bg-[#8B0000]" />
          <span>Severe</span>
        </div>
      </div>
    </div>
  );
};

export const TeamAtsFooter: React.FC<{ className?: string }> = ({ className = '' }) => (
  <div className={`text-center text-[11px] font-medium text-[#465873] dark:text-[#BDC1C6] py-1.5 ${className}`}>
    Made by Team ATS
  </div>
);
