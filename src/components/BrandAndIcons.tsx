import React from 'react';
import type { AvatarGender, HazardCategoryId, TrafficStatus } from '../types';
import { defaultAvatarGenderForName } from '../utils/formatters';
import { Iso3DAsset, type Iso3DAssetId } from '../data/iconRegistry';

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

const HAZARD_ASSET_MAP: Record<HazardCategoryId, Iso3DAssetId> = {
  pothole: 'hazard_pothole',
  damaged_road: 'hazard_damaged_road',
  road_construction: 'hazard_roadworks',
  waterlogging: 'hazard_waterlogging',
  accident_obstruction: 'hazard_accident',
  fallen_tree: 'hazard_fallen_tree',
  congestion: 'hazard_congestion',
  road_blockage: 'hazard_road_blockage',
  unsafe_unlit_stretch: 'hazard_unlit_stretch',
  lane_closure: 'hazard_lane_closure',
  object_on_road: 'hazard_object_on_road',
  low_visibility: 'hazard_low_visibility',
  other_hazard: 'hazard_other',
};

export const HazardIsoIcon: React.FC<{
  category: HazardCategoryId;
  size?: number;
  className?: string;
}> = ({ category, size = 44, className = '' }) => (
  <Iso3DAsset id={HAZARD_ASSET_MAP[category]} size={size} className={className} />
);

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
