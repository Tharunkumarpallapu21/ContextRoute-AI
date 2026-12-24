import { useState } from 'react';
import {
  PREMIUM_RASTER_ASSETS,
  PremiumIconKey,
  PremiumRasterAssetKey,
} from '../assets/premiumAssets';

/**
 * Renders an approved raster illustration exclusively from /public/assets/premium/.
 * Never falls back to legacy illustrations.
 */
export function PremiumIllustration({
  asset,
  alt,
  className = '',
  containerClassName = '',
  aspectClass = 'aspect-square',
}: {
  asset: PremiumRasterAssetKey;
  alt: string;
  className?: string;
  containerClassName?: string;
  aspectClass?: string;
}) {
  const [failed, setFailed] = useState(false);
  const src = PREMIUM_RASTER_ASSETS[asset];

  if (failed || !src) {
    return (
      <div
        role="img"
        aria-label={alt}
        className={`flex flex-col items-center justify-center rounded-2xl bg-[#f4f7fc] dark:bg-[#172233] border border-[#dde3ea] dark:border-[#28354a] p-4 text-center ${aspectClass} ${containerClassName}`}
      >
        <PremiumIsometricIcon icon="state_offline" size={40} />
        <span className="mt-2 text-xs font-medium text-[#5f6368] dark:text-[#bdc1c6]">{alt}</span>
      </div>
    );
  }

  return (
    <div
      className={`overflow-hidden rounded-2xl bg-[#f4f7fc] dark:bg-[#172233] border border-[#dde3ea]/80 dark:border-[#28354a] ${aspectClass} ${containerClassName}`}
    >
      <img
        src={src}
        alt={alt}
        referrerPolicy="no-referrer"
        onError={() => setFailed(true)}
        className={`w-full h-full object-cover ${className}`}
      />
    </div>
  );
}

/**
 * Palette definitions matching the 3D isometric Indian-context premium render system:
 * Cobalt #1A73E8, Navy #0F1E36, Marigold #F59E0B, Emerald #16A34A, Coral #D32F2F, Ice Pad #F4F7FC.
 */
const ISO_BASE_SHADOW = 'rgba(15, 30, 54, 0.16)';

function IsoPad({ fill = '#EBF2FC', edge = '#CBD9EC' }: { fill?: string; edge?: string }) {
  return (
    <>
      <path d="M24 44 L44 33 L24 22 L4 33 Z" fill={ISO_BASE_SHADOW} opacity="0.55" transform="translate(0,1.5)" />
      <path d="M4 31 L24 42 L44 31 L44 35 L24 46 L4 35 Z" fill={edge} />
      <path d="M24 20 L44 31 L24 42 L4 31 Z" fill={fill} />
    </>
  );
}

export function PremiumIsometricIcon({
  icon,
  size = 40,
  active = false,
  className = '',
}: {
  icon: PremiumIconKey;
  size?: number;
  active?: boolean;
  className?: string;
}) {
  const renderArt = () => {
    switch (icon) {
      // --- Bottom Navigation ---
      case 'nav_home':
        return (
          <g>
            <IsoPad fill={active ? '#DCEBFF' : '#EEF2F7'} edge={active ? '#93C0F9' : '#CBD5E1'} />
            <path d="M12 29 L12 19 L24 11 L36 19 L36 29 L24 36 Z" fill={active ? '#1A73E8' : '#64748B'} />
            <path d="M24 11 L36 19 L36 29 L24 36 Z" fill={active ? '#1254B5' : '#475569'} />
            <path d="M9 20 L24 9 L39 20 L24 28 Z" fill={active ? '#F59E0B' : '#94A3B8'} />
            <path d="M21 34 L21 25 L27 22 L27 31 Z" fill="#FFFFFF" opacity="0.92" />
          </g>
        );
      case 'nav_explore':
        return (
          <g>
            <IsoPad fill={active ? '#DCFCE7' : '#EEF2F7'} edge={active ? '#86EFAC' : '#CBD5E1'} />
            <circle cx="24" cy="23" r="13" fill={active ? '#16A34A' : '#64748B'} />
            <circle cx="24" cy="22" r="11" fill={active ? '#1A73E8' : '#94A3B8'} />
            <path d="M18 22 C20 17, 25 14, 29 17 C27 21, 24 24, 18 27 Z" fill={active ? '#4ADE80' : '#E2E8F0'} opacity="0.9" />
            <path d="M24 13 L27 22 L24 31 L21 22 Z" fill={active ? '#F59E0B' : '#FFFFFF'} />
          </g>
        );
      case 'nav_report':
        return (
          <g>
            <IsoPad fill={active ? '#FEF3C7' : '#EEF2F7'} edge={active ? '#FCD34D' : '#CBD5E1'} />
            <path d="M24 9 L39 33 L9 33 Z" fill={active ? '#D97706' : '#64748B'} transform="translate(0,2)" />
            <path d="M24 8 L39 32 L9 32 Z" fill={active ? '#F59E0B' : '#94A3B8'} />
            <rect x="22.3" y="17" width="3.4" height="8" rx="1.7" fill="#0F1E36" />
            <circle cx="24" cy="28" r="1.9" fill="#0F1E36" />
          </g>
        );

      // --- Travel Contexts ---
      case 'ctx_daily_commute':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#BDD4FA" />
            <path d="M10 30 L34 17 L40 21 L16 34 Z" fill="#334155" />
            <path d="M15 28 L35 17.5" stroke="#FFFFFF" strokeWidth="1.2" strokeDasharray="3 3" />
            <path d="M15 22 L27 15 L34 19 L22 26 Z" fill="#1A73E8" />
            <path d="M15 22 L22 26 L22 30 L15 26 Z" fill="#1254B5" />
            <path d="M22 26 L34 19 L34 23 L22 30 Z" fill="#0F1E36" />
            <path d="M18 19 L25 15 L30 18 L23 22 Z" fill="#93C5FD" />
            <circle cx="19" cy="29" r="2.2" fill="#0F1E36" />
            <circle cx="29" cy="24" r="2.2" fill="#0F1E36" />
          </g>
        );
      case 'ctx_family_trip':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M12 24 L27 16 L36 21 L21 29 Z" fill="#1A73E8" />
            <path d="M12 24 L21 29 L21 33 L12 28 Z" fill="#1254B5" />
            <path d="M21 29 L36 21 L36 25 L21 33 Z" fill="#0F1E36" />
            <rect x="20" y="12" width="7" height="5" rx="1.5" fill="#F59E0B" />
            <rect x="26" y="14" width="5" height="4" rx="1" fill="#16A34A" />
            <circle cx="16" cy="30" r="2.2" fill="#0F1E36" />
            <circle cx="30" cy="27" r="2.2" fill="#0F1E36" />
            <circle cx="38" cy="12" r="4.5" fill="#F59E0B" />
          </g>
        );
      case 'ctx_solo_travel':
        return (
          <g>
            <IsoPad fill="#E0F2FE" edge="#BAE6FD" />
            <path d="M24 8 C18 8, 13 13, 13 19 C13 27, 24 35, 24 35 C24 35, 35 27, 35 19 C35 13, 30 8, 24 8 Z" fill="#1A73E8" />
            <circle cx="24" cy="19" r="5" fill="#FFFFFF" />
            <circle cx="24" cy="19" r="2.5" fill="#F59E0B" />
          </g>
        );
      case 'ctx_emergency_urgent':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#FCA5A5" />
            <path d="M24 9 L36 15 L36 27 L24 35 L12 27 L12 15 Z" fill="#D32F2F" />
            <path d="M24 9 L36 15 L36 27 L24 35 Z" fill="#B91C1C" />
            <rect x="22" y="15" width="4" height="14" rx="1" fill="#FFFFFF" />
            <rect x="17" y="20" width="14" height="4" rx="1" fill="#FFFFFF" />
          </g>
        );
      case 'ctx_night_travel':
        return (
          <g>
            <IsoPad fill="#DBEAFE" edge="#93C5FD" />
            <circle cx="24" cy="21" r="12" fill="#0F1E36" />
            <path d="M27 12 A9 9 0 1 0 33 25 A7 7 0 1 1 27 12 Z" fill="#F59E0B" />
            <circle cx="32" cy="14" r="1.6" fill="#FFFFFF" />
            <circle cx="17" cy="17" r="1.1" fill="#93C5FD" />
          </g>
        );
      case 'ctx_sightseeing':
      case 'ctx_tourism':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M13 31 L13 18 L24 12 L35 18 L35 31 Z" fill="#D97706" />
            <path d="M24 12 L35 18 L35 31 L24 31 Z" fill="#B45309" />
            <path d="M20 31 L20 22 C20 19, 28 19, 28 22 L28 31 Z" fill="#F4F7FC" />
            <rect x="17" y="10" width="14" height="4" rx="1" fill="#F59E0B" />
            <circle cx="24" cy="9" r="3" fill="#D97706" />
          </g>
        );
      case 'ctx_pilgrimage':
        return (
          <g>
            <IsoPad fill="#FFEDD5" edge="#FDBA74" />
            <path d="M14 31 L24 9 L34 31 Z" fill="#EA580C" />
            <path d="M24 9 L34 31 L24 34 Z" fill="#C2410C" />
            <path d="M18 32 L18 24 L30 24 L30 32 Z" fill="#FEF3C7" />
            <path d="M24 6 L24 10" stroke="#F59E0B" strokeWidth="2.5" strokeLinecap="round" />
            <circle cx="24" cy="6" r="2" fill="#F59E0B" />
          </g>
        );
      case 'ctx_work':
        return (
          <g>
            <IsoPad fill="#E0E7FF" edge="#A5B4FC" />
            <path d="M12 20 L24 14 L36 20 L36 30 L24 36 L12 30 Z" fill="#1A73E8" />
            <path d="M24 14 L36 20 L36 30 L24 36 Z" fill="#0F1E36" />
            <path d="M19 16 L19 12 L29 12 L29 16" stroke="#F59E0B" strokeWidth="2.5" fill="none" strokeLinecap="round" />
            <rect x="21" y="23" width="6" height="3.5" rx="1" fill="#F59E0B" />
          </g>
        );
      case 'ctx_friends':
      case 'ctx_group':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <circle cx="17" cy="18" r="4.5" fill="#1A73E8" />
            <path d="M11 31 C11 25, 23 25, 23 31 Z" fill="#1254B5" />
            <circle cx="31" cy="18" r="4.5" fill="#F59E0B" />
            <path d="M25 31 C25 25, 37 25, 37 31 Z" fill="#D97706" />
            <circle cx="24" cy="15" r="5" fill="#16A34A" />
            <path d="M17 32 C17 24, 31 24, 31 32 Z" fill="#15803D" />
          </g>
        );
      case 'ctx_seniors':
      case 'ctx_children':
      case 'ctx_assistance':
        return (
          <g>
            <IsoPad fill="#E0F2FE" edge="#7DD3FC" />
            <circle cx="24" cy="15" r="5" fill="#1A73E8" />
            <path d="M15 33 C15 24, 33 24, 33 33 Z" fill="#16A34A" />
            <path d="M24 22 L28 28 L34 28" stroke="#F59E0B" strokeWidth="2.5" fill="none" strokeLinecap="round" />
          </g>
        );

      // --- Vehicles ---
      case 'veh_two_wheeler':
        return (
          <g>
            <IsoPad fill="#E0F2FE" edge="#93C5FD" />
            <circle cx="16" cy="29" r="5" fill="#0F1E36" />
            <circle cx="32" cy="24" r="5" fill="#0F1E36" />
            <circle cx="16" cy="29" r="2.2" fill="#CBD5E1" />
            <circle cx="32" cy="24" r="2.2" fill="#CBD5E1" />
            <path d="M14 24 L26 18 L32 23 L22 28 Z" fill="#1A73E8" />
            <path d="M27 12 L33 15 L31 22" stroke="#F59E0B" strokeWidth="3" fill="none" strokeLinecap="round" />
          </g>
        );
      case 'veh_car':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#BFDBFE" />
            <path d="M10 25 L26 16 L38 22 L22 31 Z" fill="#1A73E8" />
            <path d="M10 25 L22 31 L22 35 L10 29 Z" fill="#1254B5" />
            <path d="M22 31 L38 22 L38 26 L22 35 Z" fill="#0F1E36" />
            <path d="M16 20 L25 15 L32 18.5 L23 23.5 Z" fill="#93C5FD" />
            <circle cx="15" cy="31" r="2.5" fill="#0F1E36" />
            <circle cx="31" cy="29" r="2.5" fill="#0F1E36" />
          </g>
        );
      case 'veh_suv':
        return (
          <g>
            <IsoPad fill="#DBEAFE" edge="#93C5FD" />
            <path d="M10 22 L26 13 L38 19 L22 28 Z" fill="#0F1E36" />
            <path d="M10 22 L22 28 L22 34 L10 28 Z" fill="#1E293B" />
            <path d="M22 28 L38 19 L38 25 L22 34 Z" fill="#1A73E8" />
            <path d="M15 18 L25 12.5 L33 16.5 L23 22 Z" fill="#60A5FA" />
            <circle cx="15" cy="30" r="2.8" fill="#0F1E36" />
            <circle cx="32" cy="28" r="2.8" fill="#0F1E36" />
          </g>
        );
      case 'veh_auto_cab':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <path d="M13 24 L26 17 L35 22 L22 29 Z" fill="#16A34A" />
            <path d="M13 24 L22 29 L22 33 L13 28 Z" fill="#15803D" />
            <path d="M22 29 L35 22 L35 26 L22 33 Z" fill="#166534" />
            <path d="M14 20 L25 13 L34 18 L23 24 Z" fill="#F59E0B" />
            <circle cx="18" cy="31" r="2.3" fill="#0F1E36" />
            <circle cx="31" cy="28" r="2.3" fill="#0F1E36" />
          </g>
        );
      case 'veh_bus':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M9 18 L27 9 L39 15 L21 24 Z" fill="#F59E0B" />
            <path d="M9 18 L21 24 L21 33 L9 27 Z" fill="#D97706" />
            <path d="M21 24 L39 15 L39 24 L21 33 Z" fill="#1A73E8" />
            <path d="M23 25 L37 18 L37 21 L23 28 Z" fill="#DBEAFE" />
            <circle cx="14" cy="30" r="2.4" fill="#0F1E36" />
            <circle cx="32" cy="27" r="2.4" fill="#0F1E36" />
          </g>
        );
      case 'veh_heavy_vehicle':
        return (
          <g>
            <IsoPad fill="#E2E8F0" edge="#94A3B8" />
            <path d="M8 19 L25 10 L35 15 L18 24 Z" fill="#1A73E8" />
            <path d="M8 19 L18 24 L18 32 L8 27 Z" fill="#1254B5" />
            <path d="M18 24 L35 15 L35 23 L18 32 Z" fill="#0F1E36" />
            <path d="M28 21 L39 16 L39 25 L28 30 Z" fill="#F59E0B" />
            <circle cx="13" cy="30" r="2.5" fill="#0F1E36" />
            <circle cx="24" cy="29" r="2.5" fill="#0F1E36" />
            <circle cx="35" cy="26" r="2.5" fill="#0F1E36" />
          </g>
        );
      case 'veh_walking':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <circle cx="24" cy="12" r="4" fill="#1A73E8" />
            <path d="M24 16 L24 26 L18 34 M24 26 L30 33 M17 21 L24 19 L31 23" stroke="#0F1E36" strokeWidth="3" strokeLinecap="round" fill="none" />
          </g>
        );

      // --- Road Preferences ---
      case 'road_highways':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#93C5FD" />
            <path d="M9 32 L31 11 L39 15 L17 36 Z" fill="#334155" />
            <path d="M13 33 L35 13" stroke="#FFFFFF" strokeWidth="1.6" strokeDasharray="3 3" />
            <path d="M10 30 L30 11" stroke="#F59E0B" strokeWidth="1.5" />
            <path d="M18 35 L38 15" stroke="#F59E0B" strokeWidth="1.5" />
          </g>
        );
      case 'road_smooth_paved':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <path d="M10 28 L24 20 L38 28 L24 36 Z" fill="#1A73E8" />
            <path d="M17 22 L22 27 L32 15" stroke="#16A34A" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" fill="none" />
          </g>
        );
      case 'road_avoid_narrow':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M13 13 L18 34 M35 13 L30 34" stroke="#334155" strokeWidth="3" strokeLinecap="round" />
            <path d="M24 15 L24 31" stroke="#1A73E8" strokeWidth="3" strokeLinecap="round" />
            <path d="M19 20 L24 14 L29 20" stroke="#F59E0B" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" fill="none" />
          </g>
        );
      case 'road_avoid_ghats':
        return (
          <g>
            <IsoPad fill="#E0F2FE" edge="#7DD3FC" />
            <path d="M7 33 L19 14 L29 27 L36 18 L43 33 Z" fill="#16A34A" />
            <path d="M19 14 L24 21 L15 21 Z" fill="#FFFFFF" />
            <path d="M14 29 C20 26, 28 24, 34 29" stroke="#F59E0B" strokeWidth="2.4" fill="none" strokeLinecap="round" />
          </g>
        );
      case 'road_well_lit':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M18 34 L18 14 L30 14" stroke="#0F1E36" strokeWidth="3.2" fill="none" strokeLinecap="round" />
            <circle cx="30" cy="17" r="4" fill="#F59E0B" />
            <path d="M23 21 L37 21 L34 33 L26 33 Z" fill="#FDE68A" opacity="0.6" />
          </g>
        );

      // --- Route Priorities ---
      case 'prio_safest':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <path d="M24 9 L36 14 L36 24 C36 30, 24 36, 24 36 C24 36, 12 30, 12 24 L12 14 Z" fill="#16A34A" />
            <path d="M18 22 L22 26 L30 17" stroke="#FFFFFF" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" fill="none" />
          </g>
        );
      case 'prio_fastest':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#93C5FD" />
            <circle cx="24" cy="23" r="12" fill="#1A73E8" />
            <circle cx="24" cy="23" r="9" fill="#FFFFFF" />
            <path d="M24 17 L24 23 L29 26" stroke="#D32F2F" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round" fill="none" />
          </g>
        );
      case 'prio_avoid_traffic':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#FCA5A5" />
            <rect x="19" y="9" width="10" height="24" rx="4" fill="#0F1E36" />
            <circle cx="24" cy="14" r="2.6" fill="#D32F2F" />
            <circle cx="24" cy="21" r="2.6" fill="#F59E0B" />
            <circle cx="24" cy="28" r="2.6" fill="#16A34A" />
          </g>
        );
      case 'prio_avoid_tolls':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <circle cx="24" cy="22" r="12" fill="#F59E0B" />
            <circle cx="24" cy="22" r="8.5" fill="#FDE68A" />
            <path d="M19 17 L29 17 M19 21 L29 21 M22 17 C26 17, 26 24, 21 24 L27 29" stroke="#0F1E36" strokeWidth="2" strokeLinecap="round" fill="none" />
          </g>
        );
      case 'prio_fuel_efficient':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <rect x="14" y="12" width="15" height="22" rx="3" fill="#16A34A" />
            <rect x="17" y="15" width="9" height="6" rx="1.5" fill="#DCFCE7" />
            <path d="M29 17 L34 21 L34 29 C34 31, 31 31, 31 29" stroke="#0F1E36" strokeWidth="2.5" fill="none" strokeLinecap="round" />
          </g>
        );
      case 'prio_accessibility':
        return (
          <g>
            <IsoPad fill="#E0F2FE" edge="#7DD3FC" />
            <circle cx="24" cy="23" r="12" fill="#1A73E8" />
            <circle cx="24" cy="16" r="2.5" fill="#FFFFFF" />
            <path d="M19 22 L29 22 M24 20 L24 27 L20 31 M24 27 L28 31" stroke="#FFFFFF" strokeWidth="2.4" strokeLinecap="round" fill="none" />
          </g>
        );

      // --- Hazard Categories ---
      case 'haz_pothole':
      case 'haz_damaged_road':
        return (
          <g>
            <IsoPad fill="#334155" edge="#1E293B" />
            <ellipse cx="24" cy="29" rx="10" ry="5" fill="#0F172A" />
            <ellipse cx="24" cy="30" rx="7" ry="3" fill="#1E293B" />
            <path d="M24 9 L33 23 L15 23 Z" fill="#F59E0B" />
            <rect x="23" y="14" width="2" height="5" rx="1" fill="#0F1E36" />
          </g>
        );
      case 'haz_road_construction':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#F59E0B" />
            <rect x="11" y="18" width="26" height="9" rx="2" fill="#F59E0B" />
            <path d="M16 18 L12 27 M24 18 L20 27 M32 18 L28 27" stroke="#FFFFFF" strokeWidth="3.5" />
            <path d="M15 27 L15 34 M33 27 L33 34" stroke="#334155" strokeWidth="3" strokeLinecap="round" />
          </g>
        );
      case 'haz_waterlogging':
        return (
          <g>
            <IsoPad fill="#BAE6FD" edge="#38BDF8" />
            <path d="M10 25 Q17 19 24 25 T38 25" stroke="#1A73E8" strokeWidth="3.5" fill="none" strokeLinecap="round" />
            <path d="M10 31 Q17 25 24 31 T38 31" stroke="#0284C7" strokeWidth="3.5" fill="none" strokeLinecap="round" />
            <path d="M24 8 C24 8, 30 15, 30 19 A6 6 0 0 1 18 19 C18 15, 24 8, 24 8 Z" fill="#1A73E8" />
          </g>
        );
      case 'haz_accident_obstruction':
      case 'haz_road_blockage':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#EF4444" />
            <circle cx="24" cy="22" r="12" fill="#D32F2F" />
            <path d="M17 22 L31 22" stroke="#FFFFFF" strokeWidth="4.5" strokeLinecap="round" />
          </g>
        );
      case 'haz_fallen_tree':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#4ADE80" />
            <rect x="10" y="25" width="28" height="5" rx="2.5" fill="#78350F" transform="rotate(-10 24 27)" />
            <circle cx="31" cy="18" r="8" fill="#16A34A" />
            <circle cx="22" cy="16" r="6" fill="#15803D" />
          </g>
        );
      case 'haz_congestion':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#F87171" />
            <path d="M24 9 L34 32 L14 32 Z" fill="#EA580C" />
            <path d="M19 21 L29 21 M16 27 L32 27" stroke="#FFFFFF" strokeWidth="3.2" />
          </g>
        );
      case 'haz_unsafe_unlit_stretch':
        return (
          <g>
            <IsoPad fill="#1E293B" edge="#0F172A" />
            <path d="M27 10 A9 9 0 1 0 33 23 A7 7 0 1 1 27 10 Z" fill="#F59E0B" />
            <circle cx="33" cy="26" r="5" fill="#D32F2F" />
            <rect x="32" y="23.5" width="2" height="5" rx="1" fill="#FFFFFF" />
          </g>
        );
      case 'haz_lane_closure':
      case 'haz_object_on_road':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#F59E0B" />
            <path d="M24 10 L35 29 L13 29 Z" fill="#F59E0B" />
            <rect x="22.5" y="16" width="3" height="7" rx="1.5" fill="#0F1E36" />
            <circle cx="24" cy="26" r="1.7" fill="#0F1E36" />
          </g>
        );
      case 'haz_low_visibility':
        return (
          <g>
            <IsoPad fill="#E2E8F0" edge="#94A3B8" />
            <path d="M12 18 H36 M9 24 H33 M14 30 H38" stroke="#475569" strokeWidth="3.5" strokeLinecap="round" />
            <circle cx="24" cy="14" r="4" fill="#F59E0B" />
          </g>
        );
      case 'haz_confirmed':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#4ADE80" />
            <circle cx="24" cy="22" r="12" fill="#16A34A" />
            <path d="M18 22 L22 26 L31 17" stroke="#FFFFFF" strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" fill="none" />
          </g>
        );
      case 'haz_other_hazard':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#F59E0B" />
            <path d="M24 8 L39 32 L9 32 Z" fill="#F59E0B" />
            <rect x="22.2" y="16" width="3.6" height="8.5" rx="1.8" fill="#0F1E36" />
            <circle cx="24" cy="28" r="1.9" fill="#0F1E36" />
          </g>
        );

      // --- Emergency Facilities ---
      case 'emg_hospitals':
      case 'emg_medical':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#FCA5A5" />
            <rect x="13" y="12" width="22" height="22" rx="4" fill="#FFFFFF" stroke="#D32F2F" strokeWidth="2.5" />
            <rect x="21.5" y="16" width="5" height="14" rx="1" fill="#D32F2F" />
            <rect x="17" y="20.5" width="14" height="5" rx="1" fill="#D32F2F" />
          </g>
        );
      case 'emg_police':
        return (
          <g>
            <IsoPad fill="#DBEAFE" edge="#93C5FD" />
            <path d="M24 9 L36 14 L35 25 C34 31, 24 36, 24 36 C24 36, 14 31, 13 25 L12 14 Z" fill="#1A73E8" />
            <path d="M24 14 L26 20 L32 20 L27 24 L29 30 L24 26 L19 30 L21 24 L16 20 L22 20 Z" fill="#F59E0B" />
          </g>
        );
      case 'emg_other':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#F87171" />
            <circle cx="24" cy="22" r="11" fill="#D32F2F" />
            <path d="M19 22 C19 18, 29 18, 29 22 L27 27 L21 27 Z" fill="#FFFFFF" />
          </g>
        );

      // --- Profile & Settings ---
      case 'prof_saved':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#93C5FD" />
            <path d="M15 10 H33 V34 L24 28 L15 34 Z" fill="#1A73E8" />
            <path d="M24 10 H33 V34 L24 28 Z" fill="#1254B5" />
          </g>
        );
      case 'prof_recent':
        return (
          <g>
            <IsoPad fill="#E0F2FE" edge="#7DD3FC" />
            <circle cx="24" cy="22" r="12" fill="#1A73E8" />
            <circle cx="24" cy="22" r="9" fill="#FFFFFF" />
            <path d="M24 16 V22 L28 25" stroke="#F59E0B" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round" fill="none" />
          </g>
        );
      case 'prof_context':
        return (
          <g>
            <IsoPad fill="#DCFCE7" edge="#86EFAC" />
            <circle cx="24" cy="16" r="5" fill="#16A34A" />
            <path d="M14 33 C14 24, 34 24, 34 33 Z" fill="#1A73E8" />
          </g>
        );
      case 'prof_vehicle':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M11 24 L25 16 L37 22 L23 30 Z" fill="#F59E0B" />
            <path d="M11 24 L23 30 L23 34 L11 28 Z" fill="#D97706" />
            <path d="M23 30 L37 22 L37 26 L23 34 Z" fill="#1A73E8" />
          </g>
        );
      case 'prof_emergency':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#FCA5A5" />
            <path d="M24 9 L36 15 L36 27 L24 35 L12 27 L12 15 Z" fill="#D32F2F" />
            <rect x="22" y="15" width="4" height="14" rx="1" fill="#FFFFFF" />
            <rect x="17" y="20" width="14" height="4" rx="1" fill="#FFFFFF" />
          </g>
        );
      case 'prof_settings':
        return (
          <g>
            <IsoPad fill="#E2E8F0" edge="#94A3B8" />
            <circle cx="24" cy="22" r="10" fill="#1A73E8" />
            <circle cx="24" cy="22" r="4.5" fill="#FFFFFF" />
            <path d="M24 9 V13 M24 31 V35 M11 22 H15 M33 22 H37" stroke="#0F1E36" strokeWidth="3.5" strokeLinecap="round" />
          </g>
        );
      case 'prof_offline':
        return (
          <g>
            <IsoPad fill="#DBEAFE" edge="#93C5FD" />
            <ellipse cx="24" cy="14" rx="10" ry="4.5" fill="#1A73E8" />
            <path d="M14 14 V28 C14 31, 34 31, 34 28 V14" fill="#1254B5" />
            <ellipse cx="24" cy="21" rx="10" ry="4" fill="#60A5FA" opacity="0.55" />
          </g>
        );
      case 'prof_help':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#93C5FD" />
            <circle cx="24" cy="22" r="12" fill="#1A73E8" />
            <path d="M20 18 C20 15, 28 15, 28 18 C28 21, 24 21, 24 24" stroke="#FFFFFF" strokeWidth="3" strokeLinecap="round" fill="none" />
            <circle cx="24" cy="29" r="1.8" fill="#F59E0B" />
          </g>
        );

      // --- Empty / Loading / Offline / Error States ---
      case 'state_loading':
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#93C5FD" />
            <circle cx="24" cy="22" r="11" stroke="#BFDBFE" strokeWidth="4" fill="none" />
            <path d="M24 11 A11 11 0 0 1 35 22" stroke="#1A73E8" strokeWidth="4" strokeLinecap="round" fill="none" />
          </g>
        );
      case 'state_offline':
      case 'state_gps_off':
        return (
          <g>
            <IsoPad fill="#FEF3C7" edge="#FCD34D" />
            <path d="M24 10 C18 10, 14 14, 14 20 C14 27, 24 34, 24 34 C24 34, 34 27, 34 20 C34 14, 30 10, 24 10 Z" fill="#F59E0B" />
            <path d="M13 11 L35 33" stroke="#D32F2F" strokeWidth="3.5" strokeLinecap="round" />
          </g>
        );
      case 'state_error':
        return (
          <g>
            <IsoPad fill="#FEE2E2" edge="#FCA5A5" />
            <path d="M24 8 L39 32 L9 32 Z" fill="#D32F2F" />
            <rect x="22.3" y="16" width="3.4" height="8" rx="1.7" fill="#FFFFFF" />
            <circle cx="24" cy="28" r="1.8" fill="#FFFFFF" />
          </g>
        );
      case 'state_empty_saved':
      case 'state_empty_search':
      case 'state_empty_hazards':
      default:
        return (
          <g>
            <IsoPad fill="#E8F0FE" edge="#BDD4FA" />
            <rect x="13" y="13" width="22" height="22" rx="5" fill="#1A73E8" opacity="0.16" />
            <path d="M24 11 C19 11, 15 15, 15 20 C15 26, 24 33, 24 33 C24 33, 33 26, 33 20 C33 15, 29 11, 24 11 Z" fill="#1A73E8" />
            <circle cx="24" cy="20" r="4" fill="#FFFFFF" />
          </g>
        );
    }
  };

  return (
    <svg
      viewBox="0 0 48 48"
      width={size}
      height={size}
      className={`shrink-0 ${className}`}
      aria-hidden="true"
    >
      {renderArt()}
    </svg>
  );
}

/**
 * Reusable empty / error / offline / loading panel using approved premium isometric assets.
 */
export function PremiumStatePanel({
  icon,
  raster,
  title,
  description,
  actionLabel,
  onAction,
  secondaryLabel,
  onSecondary,
}: {
  icon: PremiumIconKey;
  raster?: PremiumRasterAssetKey;
  title: string;
  description: string;
  actionLabel?: string;
  onAction?: () => void;
  secondaryLabel?: string;
  onSecondary?: () => void;
}) {
  return (
    <div className="rounded-2xl bg-[#f4f7fc] dark:bg-[#172233] border border-[#dde3ea] dark:border-[#28354a] p-6 flex flex-col items-center text-center gap-3">
      {raster ? (
        <PremiumIllustration
          asset={raster}
          alt={title}
          containerClassName="w-28 h-28 shadow-sm"
          aspectClass="aspect-square"
        />
      ) : (
        <div className="w-16 h-16 rounded-2xl bg-white dark:bg-[#0d1520] border border-[#dde3ea] dark:border-[#28354a] flex items-center justify-center shadow-sm">
          <PremiumIsometricIcon icon={icon} size={44} />
        </div>
      )}
      <div className="max-w-sm">
        <h3 className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f1f3f4]">
          {title}
        </h3>
        <p className="text-xs text-[#5f6368] dark:text-[#bdc1c6] mt-1 leading-relaxed">
          {description}
        </p>
      </div>
      {(actionLabel || secondaryLabel) && (
        <div className="flex flex-wrap gap-2 mt-1 justify-center">
          {secondaryLabel && onSecondary && (
            <button
              type="button"
              onClick={onSecondary}
              className="px-4 h-10 rounded-xl border border-[#bac4d0] dark:border-[#28354a] bg-white dark:bg-[#0d1520] text-xs font-semibold text-[#202124] dark:text-[#f1f3f4] cursor-pointer"
            >
              {secondaryLabel}
            </button>
          )}
          {actionLabel && onAction && (
            <button
              type="button"
              onClick={onAction}
              className="px-4 h-10 rounded-xl bg-[#1a73e8] hover:bg-[#1254b5] text-white text-xs font-semibold cursor-pointer"
            >
              {actionLabel}
            </button>
          )}
        </div>
      )}
    </div>
  );
}
