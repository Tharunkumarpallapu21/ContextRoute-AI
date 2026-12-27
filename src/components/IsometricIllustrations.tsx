import React from 'react';
import type {
  WizardRoadPreferenceId,
  WizardRoutePriorityId,
  WizardTravelContextId,
  WizardVehicleTypeId,
} from '../types';

/* ── Shared Isometric Plinth Helper ── */
const IsoPlate: React.FC<{
  top?: string;
  left?: string;
  right?: string;
  shadow?: string;
}> = ({
  top = '#E6EEF9',
  left = '#C7D6EC',
  right = '#ADC1DF',
  shadow = 'rgba(9,44,100,0.12)',
}) => (
  <g>
    <polygon points="32,57 6,43 32,29 58,43" fill={shadow} />
    <polygon points="8,39 32,52 32,56 8,43" fill={left} />
    <polygon points="56,39 32,52 32,56 56,43" fill={right} />
    <polygon points="32,26 56,39 32,52 8,39" fill={top} />
  </g>
);

/* ── Floating Bottom Nav 3D-Isometric Icons ── */
export const IsoNavHome: React.FC<{ active?: boolean; size?: number }> = ({
  active = false,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
    <polygon points="24,42 6,32 24,22 42,32" fill={active ? '#9CCAFF' : '#D2E2F7'} />
    <polygon points="12,30 24,37 24,25 12,18" fill={active ? '#FFFFFF' : '#E2ECFA'} />
    <polygon points="36,30 24,37 24,25 36,18" fill={active ? '#DBEAFE' : '#BBD2F2'} />
    <polygon points="24,8 40,18 24,27 8,18" fill={active ? '#60A5FA' : '#2563EB'} />
    <polygon points="24,8 40,18 33,21 24,15" fill={active ? '#93C5FD' : '#3B82F6'} />
    <polygon points="21,35 21,29 25,31 25,37" fill={active ? '#005BDB' : '#0D47A1'} />
  </svg>
);

export const IsoNavExplore: React.FC<{ active?: boolean; size?: number }> = ({
  active = false,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
    <polygon points="24,41 6,31 24,21 42,31" fill={active ? '#DBEAFE' : '#CBE0FA'} />
    <polygon points="6,31 24,41 24,44 6,34" fill={active ? '#93C5FD' : '#94B8E8'} />
    <polygon points="42,31 24,41 24,44 42,34" fill={active ? '#60A5FA' : '#6A9CE0'} />
    <polygon points="24,14 38,22 24,30 10,22" fill={active ? '#1D4ED8' : '#005BDB'} />
    <polygon points="10,22 24,30 24,36 10,28" fill={active ? '#1E3A8A' : '#092C64'} />
    <polygon points="38,22 24,30 24,36 38,28" fill={active ? '#2563EB' : '#126AD3'} />
    <circle cx="24" cy="22" r="4" fill="#FFFFFF" />
    <circle cx="24" cy="22" r="1.8" fill={active ? '#1E40AF' : '#092C64'} />
  </svg>
);

export const IsoNavReport: React.FC<{ active?: boolean; size?: number }> = ({
  active = false,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
    <polygon points="24,42 6,32 24,22 42,32" fill={active ? '#DBEAFE' : '#D2E2F7'} />
    <polygon points="6,32 24,42 24,45 6,35" fill={active ? '#93C5FD' : '#A9C3E6'} />
    <polygon points="42,32 24,42 24,45 42,35" fill={active ? '#60A5FA' : '#7FA5D8'} />
    <polygon points="24,10 38,33 10,33" fill={active ? '#FFFFFF' : '#FEE2E2'} stroke="#DC2626" strokeWidth="2.5" strokeLinejoin="round" />
    <rect x="22.4" y="18" width="3.2" height="8" rx="1.6" fill="#DC2626" />
    <circle cx="24" cy="29.5" r="1.9" fill="#DC2626" />
  </svg>
);

/* ── Context / Trip Purpose Illustrations (Step 2) ── */
export const IsoContextIcon: React.FC<{
  id: WizardTravelContextId;
  size?: number;
}> = ({ id, size = 48 }) => {
  switch (id) {
    case 'daily_commute':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E3ECFA" left="#C0D2EC" right="#9FB8DE" />
          {/* Briefcase + clock */}
          <rect x="17" y="21" width="24" height="17" rx="3" fill="#005BDB" />
          <path d="M24 21v-3a2 2 0 0 1 2-2h6a2 2 0 0 1 2 2v3" stroke="#092C64" strokeWidth="2.5" />
          <rect x="17" y="27" width="24" height="3" fill="#60A5FA" />
          <rect x="27" y="26" width="4" height="5" rx="1" fill="#FFFFFF" />
          <circle cx="43" cy="22" r="8" fill="#FFFFFF" stroke="#0D47A1" strokeWidth="2" />
          <path d="M43 18v4l3 2" stroke="#005BDB" strokeWidth="2" strokeLinecap="round" />
        </svg>
      );
    case 'family_trip':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E0F2FE" left="#BAE6FD" right="#7DD3FC" />
          <circle cx="23" cy="21" r="4.5" fill="#1D4ED8" />
          <path d="M16 37c0-6 3-10 7-10s7 4 7 10H16z" fill="#005BDB" />
          <circle cx="41" cy="21" r="4.5" fill="#0EA5E9" />
          <path d="M34 37c0-6 3-10 7-10s7 4 7 10H34z" fill="#0284C7" />
          <circle cx="32" cy="26" r="3.6" fill="#2563EB" />
          <path d="M26 40c0-4.5 2.5-8 6-8s6 3.5 6 8H26z" fill="#60A5FA" />
        </svg>
      );
    case 'solo_travel':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C5D5EE" right="#A3BBE0" />
          <circle cx="32" cy="18" r="6" fill="#005BDB" />
          <path d="M22 40c0-9 4.5-14 10-14s10 5 10 14H22z" fill="#092C64" />
          <rect x="38" y="26" width="9" height="12" rx="2.5" fill="#2563EB" stroke="#FFFFFF" strokeWidth="1.4" />
          <circle cx="32" cy="31" r="2.2" fill="#93C5FD" />
        </svg>
      );
    case 'emergency_urgent':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#FEE2E2" left="#FECACA" right="#FCA5A5" />
          <path d="M22 39V27a10 10 0 0 1 20 0v12H22z" fill="#DC2626" />
          <rect x="18" y="38" width="28" height="5" rx="2" fill="#991B1B" />
          <path d="M32 11v5M16 18l4 3M48 18l-4 3" stroke="#EF4444" strokeWidth="2.5" strokeLinecap="round" />
          <rect x="29" y="25" width="6" height="9" rx="2" fill="#FCA5A5" opacity="0.65" />
        </svg>
      );
    case 'night_travel':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#DBEAFE" left="#93C5FD" right="#60A5FA" />
          <path d="M37 13a11 11 0 1 0 9 17 8.8 8.8 0 0 1-9-17z" fill="#1E3A8A" />
          <circle cx="23" cy="19" r="1.8" fill="#F59E0B" />
          <circle cx="44" cy="16" r="1.5" fill="#FBBF24" />
          <path d="M18 39 L46 39" stroke="#334155" strokeWidth="6" strokeLinecap="round" />
          <path d="M22 39 H28 M34 39 H40" stroke="#FDE047" strokeWidth="1.8" strokeLinecap="round" />
        </svg>
      );
    default:
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E0F2FE" left="#BAE6FD" right="#7DD3FC" />
          <polygon points="16,39 27,20 38,39" fill="#0D9488" />
          <polygon points="30,39 39,24 48,39" fill="#14B8A6" />
          <circle cx="41" cy="16" r="4.5" fill="#F59E0B" />
        </svg>
      );
  }
};

/* ── Vehicle Type Illustrations (Step 3) ── */
export const IsoVehicleIcon: React.FC<{
  id: WizardVehicleTypeId;
  size?: number;
}> = ({ id, size = 48 }) => {
  switch (id) {
    case 'two_wheeler':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <circle cx="21" cy="36" r="6" fill="#1E293B" />
          <circle cx="21" cy="36" r="2.5" fill="#94A3B8" />
          <circle cx="43" cy="36" r="6" fill="#1E293B" />
          <circle cx="43" cy="36" r="2.5" fill="#94A3B8" />
          <path d="M21 36 L29 25 H38 L43 36" stroke="#005BDB" strokeWidth="3.5" strokeLinecap="round" strokeLinejoin="round" />
          <path d="M35 20 H42" stroke="#092C64" strokeWidth="2.8" strokeLinecap="round" />
        </svg>
      );
    case 'car':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <path d="M18 33 L24 22 H40 L46 33 V39 H18 V33 Z" fill="#005BDB" />
          <path d="M25 24 H39 L43 31 H21 L25 24 Z" fill="#BFDBFE" />
          <rect x="17" y="32" width="30" height="7" rx="2.5" fill="#1D4ED8" />
          <circle cx="24" cy="40" r="4.5" fill="#0F172A" />
          <circle cx="40" cy="40" r="4.5" fill="#0F172A" />
          <circle cx="21" cy="35" r="1.5" fill="#FEF08A" />
          <circle cx="43" cy="35" r="1.5" fill="#FEF08A" />
        </svg>
      );
    case 'suv':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <path d="M15 31 L20 19 H42 L48 28 V39 H15 V31 Z" fill="#092C64" />
          <rect x="22" y="22" width="17" height="7" rx="1.5" fill="#93C5FD" />
          <rect x="15" y="31" width="34" height="8" rx="2" fill="#0D47A1" />
          <circle cx="23" cy="40" r="5" fill="#0F172A" />
          <circle cx="41" cy="40" r="5" fill="#0F172A" />
          <circle cx="23" cy="40" r="2" fill="#CBD5E1" />
          <circle cx="41" cy="40" r="2" fill="#CBD5E1" />
        </svg>
      );
    case 'auto_cab':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#FEF3C7" left="#FDE68A" right="#FCD34D" />
          <path d="M18 35 V24 C18 20 22 18 28 18 H38 L45 27 V36 H18 Z" fill="#059669" />
          <path d="M21 20 H36 C38 20 40 22 41 24 H21 V20 Z" fill="#FACC15" />
          <rect x="24" y="24" width="14" height="6" rx="1" fill="#BAE6FD" />
          <circle cx="24" cy="39" r="4" fill="#0F172A" />
          <circle cx="40" cy="39" r="4" fill="#0F172A" />
        </svg>
      );
    case 'bus':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <rect x="14" y="17" width="36" height="22" rx="4" fill="#1D4ED8" />
          <rect x="18" y="21" width="9" height="8" rx="1.5" fill="#BFDBFE" />
          <rect x="29" y="21" width="9" height="8" rx="1.5" fill="#BFDBFE" />
          <rect x="40" y="21" width="7" height="8" rx="1.5" fill="#BFDBFE" />
          <rect x="14" y="31" width="36" height="3" fill="#60A5FA" />
          <circle cx="22" cy="40" r="4" fill="#0F172A" />
          <circle cx="42" cy="40" r="4" fill="#0F172A" />
        </svg>
      );
    default:
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <rect x="14" y="19" width="24" height="19" rx="2.5" fill="#334155" />
          <path d="M38 25 H46 L50 31 V38 H38 V25 Z" fill="#005BDB" />
          <circle cx="22" cy="40" r="4" fill="#0F172A" />
          <circle cx="43" cy="40" r="4" fill="#0F172A" />
        </svg>
      );
  }
};

/* ── Road Preference Illustrations (Step 4, matching reference screenshot) ── */
export const IsoRoadIcon: React.FC<{
  id: WizardRoadPreferenceId;
  size?: number;
}> = ({ id, size = 48 }) => {
  switch (id) {
    case 'highways':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#DBEAFE" left="#93C5FD" right="#60A5FA" />
          <polygon points="32,27 52,38 32,49 12,38" fill="#1E293B" />
          <path d="M22 43 L42 32" stroke="#FFFFFF" strokeWidth="2" strokeDasharray="4 4" />
          {/* Green NH gantry sign */}
          <path d="M21 31 V19 M37 22 V13" stroke="#64748B" strokeWidth="2" />
          <polygon points="18,17 40,9 40,18 18,26" fill="#16A34A" stroke="#FFFFFF" strokeWidth="1" />
          <path d="M23 21 L23 17 M28 19 L28 15" stroke="#FFFFFF" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
      );
    case 'smooth_paved':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9AB4DC" />
          <polygon points="32,24 52,35 32,46 12,35" fill="#334155" />
          <polygon points="12,35 32,46 32,49 12,38" fill="#1E293B" />
          <polygon points="52,35 32,46 32,49 52,38" fill="#475569" />
          <path d="M22 40 L42 29" stroke="#FFFFFF" strokeWidth="2.2" strokeDasharray="4 4" />
          <path d="M18 35 L38 24 M26 44 L46 33" stroke="#94A3B8" strokeWidth="1" opacity="0.65" />
        </svg>
      );
    case 'avoid_narrow':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9AB4DC" />
          <polygon points="32,28 52,39 32,50 12,39" fill="#1E293B" />
          <path d="M22 44 L42 33" stroke="#FFFFFF" strokeWidth="1.8" strokeDasharray="4 4" />
          {/* Yellow/black striped barricade */}
          <path d="M19 25 L43 13 L43 22 L19 34 Z" fill="#FACC15" stroke="#854D0E" strokeWidth="1.2" />
          <path d="M24 23 L22 32 M31 19 L29 29 M38 16 L36 25" stroke="#1E293B" strokeWidth="3.5" />
          <path d="M20 34 V40 M40 24 V31" stroke="#475569" strokeWidth="2.2" />
          {/* Safety cone */}
          <polygon points="44,32 49,42 39,42" fill="#F97316" />
          <rect x="41.5" y="37" width="5" height="2" fill="#FFFFFF" />
        </svg>
      );
    case 'avoid_ghats':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#DCFCE7" left="#86EFAC" right="#4ADE80" />
          <polygon points="14,39 27,20 40,39" fill="#4ADE80" />
          <polygon points="28,39 40,18 52,39" fill="#64748B" />
          <polygon points="40,18 44,26 36,26" fill="#E2E8F0" />
          <path d="M22 42 C32 39, 26 34, 34 32 C41 30, 36 26, 40 24" stroke="#1E293B" strokeWidth="3.5" strokeLinecap="round" fill="none" />
          <path d="M22 42 C32 39, 26 34, 34 32 C41 30, 36 26, 40 24" stroke="#FFFFFF" strokeWidth="1" strokeDasharray="2 2.5" strokeLinecap="round" fill="none" />
        </svg>
      );
    default:
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#FEF9C3" left="#FDE047" right="#EAB308" />
          <path d="M20 40 V19 H26" stroke="#1D4ED8" strokeWidth="3" strokeLinecap="round" />
          <circle cx="26" cy="21" r="3" fill="#FEF08A" />
          <path d="M26 24 L17 40 H35 Z" fill="#FACC15" opacity="0.35" />
          <path d="M44 40 V19 H38" stroke="#1D4ED8" strokeWidth="3" strokeLinecap="round" />
          <circle cx="38" cy="21" r="3" fill="#FEF08A" />
          <path d="M38 24 L29 40 H47 Z" fill="#FACC15" opacity="0.35" />
        </svg>
      );
  }
};

/* ── Route Priority Illustrations (Step 5, matching reference screenshot) ── */
export const IsoPriorityIcon: React.FC<{
  id: WizardRoutePriorityId;
  size?: number;
}> = ({ id, size = 48 }) => {
  switch (id) {
    case 'safest':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <path
            d="M32 10 L47 16 V29 C47 39 40 46 32 49 C24 46 17 39 17 29 V16 L32 10 Z"
            fill="#005BDB"
            stroke="#93C5FD"
            strokeWidth="2"
          />
          <path
            d="M25 29 L30 34 L39 24"
            stroke="#FFFFFF"
            strokeWidth="3.5"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      );
    case 'fastest':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <circle cx="32" cy="29" r="16" fill="#005BDB" />
          <circle cx="32" cy="29" r="12" fill="#FFFFFF" />
          <path d="M32 21 V29 L38 33" stroke="#092C64" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
          <rect x="28" y="9" width="8" height="3.5" rx="1.5" fill="#1D4ED8" />
        </svg>
      );
    case 'avoid_traffic':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <polygon points="32,23 54,35 32,47 10,35" fill="#475569" />
          <rect x="19" y="30" width="12" height="7" rx="2" transform="rotate(-26 19 30)" fill="#005BDB" />
          <rect x="29" y="25" width="12" height="7" rx="2" transform="rotate(-26 29 25)" fill="#E2E8F0" stroke="#94A3B8" strokeWidth="1" />
          <rect x="39" y="20" width="12" height="7" rx="2" transform="rotate(-26 39 20)" fill="#DC2626" />
        </svg>
      );
    case 'avoid_tolls':
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#E6EEF9" left="#C0D2EC" right="#9BB6DE" />
          <circle cx="32" cy="27" r="13" fill="#005BDB" />
          <text x="32" y="32" textAnchor="middle" fill="#FFFFFF" fontSize="14" fontWeight="700" fontFamily="Inter, sans-serif">
            ₹
          </text>
          <path d="M22 37 L42 17" stroke="#DC2626" strokeWidth="3.5" strokeLinecap="round" />
        </svg>
      );
    default:
      return (
        <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
          <IsoPlate top="#DCFCE7" left="#86EFAC" right="#4ADE80" />
          <rect x="22" y="16" width="18" height="26" rx="3" fill="#059669" />
          <rect x="25" y="20" width="12" height="8" rx="1.5" fill="#D1FAE5" />
          <path d="M40 22 H44 V35 A3 3 0 0 1 40 38" stroke="#065F46" strokeWidth="2.5" strokeLinecap="round" fill="none" />
        </svg>
      );
  }
};

/* ── Step Hero Illustrations (Top-right of Wizard Header) ── */
export const IsoRouteHero: React.FC<{ size?: number }> = ({ size = 96 }) => (
  <svg width={size} height={size} viewBox="0 0 112 96" fill="none" aria-hidden="true">
    {/* Floating map slab */}
    <polygon points="56,84 12,60 56,36 100,60" fill="rgba(9,44,100,0.22)" />
    <polygon points="12,54 56,78 56,84 12,60" fill="#B8CBE8" />
    <polygon points="100,54 56,78 56,84 100,60" fill="#9BB5DC" />
    <polygon points="56,30 100,54 56,78 12,54" fill="#F1F5FB" />
    {/* Green park patch */}
    <polygon points="56,38 78,50 64,58 42,46" fill="#BBF7D0" opacity="0.7" />
    {/* Blue route path */}
    <path d="M29 52 C40 62, 52 68, 63 59 C73 51, 72 42, 82 40" stroke="#005BDB" strokeWidth="7" strokeLinecap="round" fill="none" />
    <path d="M29 52 C40 62, 52 68, 63 59 C73 51, 72 42, 82 40" stroke="#60A5FA" strokeWidth="2.5" strokeLinecap="round" fill="none" />
    {/* Blue start pin */}
    <path d="M29 52 C29 52 17 37 17 28 A12 12 0 1 1 41 28 C41 37 29 52 29 52 Z" fill="#2563EB" stroke="#FFFFFF" strokeWidth="2" />
    <circle cx="29" cy="28" r="5" fill="#FFFFFF" />
    {/* Red end pin */}
    <path d="M82 40 C82 40 70 25 70 16 A12 12 0 1 1 94 16 C94 25 82 40 82 40 Z" fill="#EF4444" stroke="#FFFFFF" strokeWidth="2" />
    <circle cx="82" cy="16" r="5" fill="#FFFFFF" />
  </svg>
);

export const IsoStepperIcon: React.FC<{
  step: 1 | 2 | 3 | 4 | 5;
  size?: number;
}> = ({ step, size = 34 }) => {
  switch (step) {
    case 1:
      return (
        <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
          <polygon points="24,40 6,30 24,20 42,30" fill="#BBF7D0" />
          <polygon points="24,36 10,28 24,20 38,28" fill="#86EFAC" />
          <path d="M24 30 C24 30 16 20 16 14 A8 8 0 1 1 32 14 C32 20 24 30 24 30 Z" fill="#2563EB" />
          <circle cx="24" cy="14" r="3" fill="#FFFFFF" />
        </svg>
      );
    case 2:
      return (
        <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
          <polygon points="24,40 6,30 24,20 42,30" fill="#DBEAFE" />
          <circle cx="19" cy="16" r="4" fill="#1D4ED8" />
          <path d="M13 28c0-5 2.5-8 6-8s6 3 6 8H13z" fill="#005BDB" />
          <circle cx="30" cy="18" r="3.5" fill="#60A5FA" />
          <path d="M25 29c0-4 2-7 5-7s5 3 5 7H25z" fill="#2563EB" />
        </svg>
      );
    case 3:
      return (
        <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
          <polygon points="24,40 6,30 24,20 42,30" fill="#BFDBFE" />
          <path d="M12 24 L17 15 H31 L36 24 V30 H12 V24 Z" fill="#005BDB" />
          <path d="M18 17 H30 L33 23 H15 L18 17 Z" fill="#DBEAFE" />
          <circle cx="18" cy="30" r="3.2" fill="#0F172A" />
          <circle cx="30" cy="30" r="3.2" fill="#0F172A" />
        </svg>
      );
    case 4:
      return (
        <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
          <polygon points="24,40 6,30 24,20 42,30" fill="#1E293B" />
          <path d="M17 33 L31 24" stroke="#FFFFFF" strokeWidth="1.5" strokeDasharray="3 3" />
          <path d="M13 20 L33 10 L33 17 L13 27 Z" fill="#FACC15" />
          <path d="M18 18 L16 25 M24 15 L22 22 M30 12 L28 19" stroke="#1E293B" strokeWidth="2.5" />
          <polygon points="35,24 39,32 31,32" fill="#F97316" />
        </svg>
      );
    default:
      return (
        <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
          <polygon points="24,40 6,30 24,20 42,30" fill="#E2E8F0" />
          <path d="M15 28 C21 34, 28 33, 33 23" stroke="#005BDB" strokeWidth="3.5" strokeLinecap="round" fill="none" />
          <circle cx="15" cy="21" r="4.5" fill="#2563EB" />
          <circle cx="33" cy="17" r="4.5" fill="#EF4444" />
        </svg>
      );
  }
};

/* ── Route Alternatives Traffic, Loading & Offline Illustrations ── */
export const IsoTrafficMini: React.FC<{ size?: number }> = ({ size = 28 }) => (
  <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
    <polygon points="24,38 6,28 24,18 42,28" fill="#CBD5E1" />
    <rect x="14" y="23" width="12" height="6" rx="2" transform="rotate(-24 14 23)" fill="#2563EB" />
    <rect x="24" y="18" width="12" height="6" rx="2" transform="rotate(-24 24 18)" fill="#EF4444" />
  </svg>
);

export const IsoOfflineWifi: React.FC<{ size?: number }> = ({ size = 116 }) => (
  <svg width={size} height={size} viewBox="0 0 132 104" fill="none" aria-hidden="true">
    {/* Soft ground shadow */}
    <polygon points="66,97 16,71 66,46 116,71" fill="rgba(13,71,161,0.09)" />
    {/* Tilted isometric tablet/phone base */}
    <polygon points="22,63 66,86 66,92 22,69" fill="#475569" />
    <polygon points="110,63 66,86 66,92 110,69" fill="#334155" />
    <polygon points="66,40 110,63 66,86 22,63" fill="#64748B" />
    {/* Screen inset with subtle map grid */}
    <polygon points="66,45 101,63 66,81 31,63" fill="#EBF3FF" />
    <path d="M44 57 L84 72 M52 52 L90 67 M50 71 L86 55" stroke="#BFDBFE" strokeWidth="2.5" strokeLinecap="round" />
    <path d="M62 49 L62 79" stroke="#93C5FD" strokeWidth="1.5" strokeDasharray="3 3" opacity="0.7" />
    {/* Home indicator bar on screen edge */}
    <line x1="36" y1="68" x2="45" y2="73" stroke="#94A3B8" strokeWidth="2.2" strokeLinecap="round" />
    {/* Blue 3D Wi-Fi arcs floating above tablet */}
    <path d="M36 33 C51 17, 81 17, 96 33" stroke="#1A73E8" strokeWidth="7.5" strokeLinecap="round" fill="none" />
    <path d="M46 43 C56 32, 76 32, 86 43" stroke="#3B82F6" strokeWidth="7.5" strokeLinecap="round" fill="none" />
    <circle cx="66" cy="54" r="5.5" fill="#0D47A1" />
    {/* Bold crimson diagonal slash with clean white halo */}
    <line x1="40" y1="15" x2="90" y2="62" stroke="#FFFFFF" strokeWidth="11" strokeLinecap="round" />
    <line x1="40" y1="15" x2="90" y2="62" stroke="#D32F2F" strokeWidth="5.5" strokeLinecap="round" />
  </svg>
);

export const IsoFindingRoute: React.FC<{ size?: number }> = ({ size = 168 }) => (
  <svg
    width={size}
    height={Math.round(size * 0.88)}
    viewBox="0 0 180 158"
    fill="none"
    aria-hidden="true"
  >
    {/* Ground soft contact shadow */}
    <polygon points="90,151 16,112 90,73 164,112" fill="rgba(9,44,100,0.08)" />

    {/* Extruded isometric diamond slab */}
    <polygon points="22,102 90,139 90,147 22,110" fill="#B5C7DC" />
    <polygon points="158,102 90,139 90,147 158,110" fill="#92ABC8" />
    <polygon points="90,65 158,102 90,139 22,102" fill="#DCE5F0" />

    {/* Dark asphalt crossroad surface */}
    <polygon points="90,71 149,102 90,133 31,102" fill="#E8EEF5" />
    <polygon points="48,111 114,76 132,86 66,121" fill="#64748B" />
    <polygon points="48,93 114,128 132,118 66,83" fill="#73849B" />
    {/* Road center dashes */}
    <line x1="60" y1="115" x2="119" y2="83" stroke="#FFFFFF" strokeWidth="2.5" strokeDasharray="8 8" strokeLinecap="round" opacity="0.92" />
    <line x1="59" y1="88" x2="118" y2="119" stroke="#FFFFFF" strokeWidth="2.5" strokeDasharray="8 8" strokeLinecap="round" opacity="0.82" />

    {/* Large blue 3D map pin behind the right side of the car */}
    <g>
      <ellipse cx="109" cy="83" rx="14" ry="7" fill="rgba(9,44,100,0.16)" />
      {/* Pin shadow bevel */}
      <path
        d="M111 81 C111 81 140 50 140 31 A30 30 0 0 0 110 1 L107 1 A30 30 0 0 0 80 31 C80 50 111 81 111 81 Z"
        fill="#1E4DB7"
      />
      {/* Pin front glossy face */}
      <path
        d="M107 80 C107 80 135 49 135 30 A28 28 0 1 0 79 30 C79 49 107 80 107 80 Z"
        fill="#3B82F6"
      />
      <circle cx="107" cy="30" r="12.5" fill="#FFFFFF" />
      <circle cx="107" cy="30" r="12.5" stroke="#1D4ED8" strokeWidth="1.5" opacity="0.25" />
    </g>

    {/* Right lollipop tree */}
    <g>
      <ellipse cx="132" cy="103" rx="10" ry="5" fill="rgba(9,44,100,0.18)" />
      <rect x="129" y="75" width="6" height="28" rx="2.5" fill="#5B3A29" />
      <circle cx="132" cy="60" r="19" fill="#15803D" />
      <circle cx="127" cy="55" r="14" fill="#4ADE80" opacity="0.7" />
      <circle cx="136" cy="63" r="12" fill="#166534" opacity="0.45" />
    </g>

    {/* Glossy isometric royal blue SUV/car facing front-left */}
    <g>
      {/* Car shadow */}
      <polygon points="55,103 94,124 123,109 84,88" fill="rgba(9,44,100,0.28)" />
      {/* Left front bumper & wheels */}
      <ellipse cx="78" cy="112" rx="6" ry="7" fill="#0F172A" />
      <ellipse cx="108" cy="96" rx="6" ry="7" fill="#0F172A" />
      <ellipse cx="62" cy="102" rx="4.5" ry="6" fill="#0F172A" />
      {/* Car lower body side (dark royal blue) */}
      <polygon points="54,84 85,101 85,113 54,96" fill="#0B3B91" />
      {/* Car lower body right side (mid royal blue) */}
      <polygon points="85,101 119,83 119,95 85,113" fill="#1D63DC" />
      {/* Car hood & headlights */}
      <polygon points="54,84 74,73 102,88 85,101" fill="#2563EB" />
      <polygon points="59,89 67,93.5 67,97 59,92.5" fill="#E0F2FE" />
      <polygon points="75,97.5 82,101 82,105 75,101.5" fill="#E0F2FE" />
      {/* Front grille */}
      <polygon points="68,94 74,97.5 74,101.5 68,98" fill="#092C64" />
      {/* Cabin base */}
      <polygon points="67,75 84,58 112,73 119,83 85,101" fill="#1E40AF" />
      {/* Windshield (bright ice blue) */}
      <polygon points="68,75 83,61 101,71 86,86" fill="#93C5FD" />
      {/* Right side windows */}
      <polygon points="89,86 104,72 114,77 101,91" fill="#BFDBFE" />
      <polygon points="103,72 112,77 116,81 106,86" fill="#60A5FA" />
      {/* Roof top highlight */}
      <polygon points="83,60 98,52 114,61 101,70" fill="#60A5FA" />
      <polygon points="86,60 98,54 110,61 99,67" fill="#93C5FD" opacity="0.65" />
    </g>

    {/* Left lollipop tree */}
    <g>
      <ellipse cx="44" cy="95" rx="9" ry="4.5" fill="rgba(9,44,100,0.18)" />
      <rect x="41" y="65" width="6" height="30" rx="2.5" fill="#5B3A29" />
      <circle cx="44" cy="49" r="19" fill="#16A34A" />
      <circle cx="38" cy="44" r="13" fill="#4ADE80" opacity="0.72" />
      <circle cx="49" cy="53" r="11" fill="#166534" opacity="0.4" />
    </g>
  </svg>
);

/* ── Explore Category Vibrant 3D Isometric Illustrations ── */
export const IsoExploreCategoryIcon: React.FC<{
  id: 'tourist_places' | 'temples_pilgrimage' | 'hill_stations' | 'beaches' | 'waterfalls' | 'historical_places';
  size?: number;
}> = ({ id, size = 76 }) => {
  switch (id) {
    case 'tourist_places':
      // Taj Mahal isometric illustration
      return (
        <svg width={size} height={size} viewBox="0 0 84 84" fill="none" aria-hidden="true">
          <polygon points="42,76 8,58 42,40 76,58" fill="rgba(13,71,161,0.10)" />
          <polygon points="12,54 42,70 42,74 12,58" fill="#B5CBE8" />
          <polygon points="72,54 42,70 42,74 72,58" fill="#92B2DB" />
          <polygon points="42,38 72,54 42,70 12,54" fill="#E8F1FC" />
          {/* Reflecting pool */}
          <polygon points="42,57 52,62 42,67 32,62" fill="#60A5FA" opacity="0.75" />
          {/* Marble platform */}
          <rect x="24" y="42" width="36" height="12" rx="1.5" fill="#FFFFFF" stroke="#DCE6F3" strokeWidth="1" />
          {/* Side arches */}
          <path d="M27 54V47a3 3 0 0 1 6 0v7H27zM51 54V47a3 3 0 0 1 6 0v7H51z" fill="#CBD5E1" />
          {/* Central archway */}
          <path d="M36 54V44a6 6 0 0 1 12 0v10H36z" fill="#94A3B8" />
          <path d="M38 54V45a4 4 0 0 1 8 0v9H38z" fill="#64748B" />
          {/* Central dome */}
          <path d="M31 42c0-10 5-17 11-20 6 3 11 10 11 20H31z" fill="#FFFFFF" stroke="#E2E8F0" strokeWidth="1" />
          <path d="M42 15v7" stroke="#D97706" strokeWidth="2" strokeLinecap="round" />
          <circle cx="42" cy="14" r="2" fill="#F59E0B" />
          {/* Small flanking domes */}
          <path d="M26 42c0-4 2.5-7 5-8 2.5 1 5 4 5 8H26zM48 42c0-4 2.5-7 5-8 2.5 1 5 4 5 8H48z" fill="#F8FAFC" stroke="#E2E8F0" strokeWidth="0.9" />
          {/* Minarets */}
          <rect x="17" y="31" width="4" height="23" rx="1" fill="#F1F5F9" stroke="#CBD5E1" strokeWidth="0.8" />
          <rect x="63" y="31" width="4" height="23" rx="1" fill="#F1F5F9" stroke="#CBD5E1" strokeWidth="0.8" />
          <path d="M17 31c0-2 2-3 2-3s2 1 2 3H17zM63 31c0-2 2-3 2-3s2 1 2 3H63z" fill="#F59E0B" />
        </svg>
      );
    case 'temples_pilgrimage':
      // Gopuram temple shrine isometric illustration
      return (
        <svg width={size} height={size} viewBox="0 0 84 84" fill="none" aria-hidden="true">
          <polygon points="42,76 8,58 42,40 76,58" fill="rgba(217,119,6,0.12)" />
          <polygon points="12,54 42,70 42,74 12,58" fill="#FCD34D" />
          <polygon points="72,54 42,70 42,74 72,58" fill="#F59E0B" />
          <polygon points="42,38 72,54 42,70 12,54" fill="#FEF3C7" />
          {/* Stepped terracotta gopuram tower */}
          <rect x="23" y="47" width="38" height="10" rx="1.5" fill="#C2410C" />
          <rect x="26" y="39" width="32" height="9" rx="1.5" fill="#EA580C" />
          <rect x="30" y="31" width="24" height="9" rx="1.5" fill="#F97316" />
          <rect x="34" y="23" width="16" height="9" rx="1.5" fill="#FB923C" />
          {/* Gold barrel roof & kalasams */}
          <path d="M32 23c0-4 4.5-6 10-6s10 2 10 6H32z" fill="#F59E0B" />
          <circle cx="37" cy="15" r="2" fill="#FBBF24" />
          <circle cx="42" cy="13" r="2.4" fill="#D97706" />
          <circle cx="47" cy="15" r="2" fill="#FBBF24" />
          {/* Entrance sanctum arch */}
          <path d="M37 57V49a5 5 0 0 1 10 0v8H37z" fill="#7C2D12" />
          <path d="M29 44h3M37 44h3M45 44h3M53 44h2" stroke="#FEF08A" strokeWidth="1.8" strokeLinecap="round" />
          <path d="M33 35h3M41 35h3M49 35h2" stroke="#FFEDD5" strokeWidth="1.6" strokeLinecap="round" />
          <path d="M37 27h3M44 27h3" stroke="#FEF3C7" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
      );
    case 'hill_stations':
      // Mist-capped green mountains
      return (
        <svg width={size} height={size} viewBox="0 0 84 84" fill="none" aria-hidden="true">
          <polygon points="42,76 8,58 42,40 76,58" fill="rgba(46,125,50,0.12)" />
          <polygon points="12,54 42,70 42,74 12,58" fill="#86EFAC" />
          <polygon points="72,54 42,70 42,74 72,58" fill="#4ADE80" />
          <polygon points="42,38 72,54 42,70 12,54" fill="#DCFCE7" />
          {/* Back tall peak */}
          <polygon points="42,16 66,54 18,54" fill="#15803D" />
          <polygon points="42,16 66,54 42,54" fill="#166534" />
          {/* Snow/mist cap */}
          <path d="M42 16l8 13-4-2-4 3-4-3-4 2 8-13z" fill="#F0FDF4" />
          {/* Front green hill */}
          <polygon points="29,31 46,58 12,58" fill="#22C55E" />
          <polygon points="56,34 71,56 41,56" fill="#2E7D32" />
          {/* Pine trees */}
          <polygon points="25,45 31,56 19,56" fill="#14532D" />
          <polygon points="59,46 65,57 53,57" fill="#15803D" />
          {/* Mist ribbon */}
          <rect x="20" y="34" width="22" height="5" rx="2.5" fill="#FFFFFF" opacity="0.72" />
          <rect x="44" y="29" width="18" height="4.5" rx="2.2" fill="#FFFFFF" opacity="0.65" />
        </svg>
      );
    case 'beaches':
      // Palm trees, golden shore, turquoise sea & beach umbrella
      return (
        <svg width={size} height={size} viewBox="0 0 84 84" fill="none" aria-hidden="true">
          <polygon points="42,76 8,58 42,40 76,58" fill="rgba(2,132,199,0.12)" />
          <polygon points="12,54 42,70 42,74 12,58" fill="#38BDF8" />
          <polygon points="72,54 42,70 42,74 72,58" fill="#0284C7" />
          <polygon points="42,38 72,54 42,70 12,54" fill="#FDE68A" />
          {/* Turquoise sea wave corner */}
          <path d="M42 54 L72 54 L42 70 L30 64 Q39 58 42 54 Z" fill="#0EA5E9" />
          <path d="M31 63 Q41 57 48 55" stroke="#E0F2FE" strokeWidth="2.5" strokeLinecap="round" fill="none" />
          {/* Palm tree */}
          <path d="M32 52 Q28 38 35 26" stroke="#92400E" strokeWidth="4.5" strokeLinecap="round" fill="none" />
          <path d="M35 26 Q24 22 18 30" stroke="#16A34A" strokeWidth="5" strokeLinecap="round" fill="none" />
          <path d="M35 26 Q32 14 23 16" stroke="#22C55E" strokeWidth="4.5" strokeLinecap="round" fill="none" />
          <path d="M35 26 Q46 18 52 25" stroke="#15803D" strokeWidth="5" strokeLinecap="round" fill="none" />
          <path d="M35 26 Q46 29 50 37" stroke="#22C55E" strokeWidth="4.5" strokeLinecap="round" fill="none" />
          {/* Beach umbrella */}
          <line x1="51" y1="53" x2="54" y2="39" stroke="#475569" strokeWidth="2" strokeLinecap="round" />
          <path d="M42 42 Q54 31 66 42 Z" fill="#EF4444" />
          <path d="M48 42 Q54 32 60 42 Z" fill="#FFFFFF" />
          {/* Sun */}
          <circle cx="60" cy="20" r="6" fill="#FBBF24" />
        </svg>
      );
    case 'waterfalls':
      // Cascading cyan waterfall over cliff with lush trees
      return (
        <svg width={size} height={size} viewBox="0 0 84 84" fill="none" aria-hidden="true">
          <polygon points="42,76 8,58 42,40 76,58" fill="rgba(14,165,233,0.12)" />
          <polygon points="12,54 42,70 42,74 12,58" fill="#7DD3FC" />
          <polygon points="72,54 42,70 42,74 72,58" fill="#0284C7" />
          <polygon points="42,38 72,54 42,70 12,54" fill="#BAE6FD" />
          {/* Cliff walls */}
          <polygon points="18,48 34,20 50,20 66,48 42,56" fill="#64748B" />
          <polygon points="50,20 66,48 42,56 42,20" fill="#475569" />
          {/* Top green forest cap */}
          <ellipse cx="42" cy="21" rx="16" ry="6" fill="#16A34A" />
          {/* Cascading waterfall streams */}
          <path d="M35 23 H49 V53 H35 Z" fill="#38BDF8" />
          <path d="M38 24 V51 M43 24 V49 M46 26 V52" stroke="#E0F2FE" strokeWidth="2.2" strokeLinecap="round" />
          {/* Splash foam pool */}
          <ellipse cx="42" cy="54" rx="16" ry="6" fill="#0EA5E9" />
          <ellipse cx="38" cy="53" rx="6" ry="2.5" fill="#FFFFFF" opacity="0.82" />
          <ellipse cx="47" cy="55" rx="5" ry="2" fill="#FFFFFF" opacity="0.72" />
          {/* Lush framing trees */}
          <circle cx="22" cy="40" r="8" fill="#15803D" />
          <circle cx="62" cy="42" r="8" fill="#16A34A" />
          <circle cx="20" cy="38" r="5" fill="#4ADE80" opacity="0.65" />
        </svg>
      );
    case 'historical_places':
      // Ancient sandstone fortress / heritage monument
      return (
        <svg width={size} height={size} viewBox="0 0 84 84" fill="none" aria-hidden="true">
          <polygon points="42,76 8,58 42,40 76,58" fill="rgba(180,83,9,0.12)" />
          <polygon points="12,54 42,70 42,74 12,58" fill="#FDBA74" />
          <polygon points="72,54 42,70 42,74 72,58" fill="#EA580C" />
          <polygon points="42,38 72,54 42,70 12,54" fill="#FFEDD5" />
          {/* Main fort wall */}
          <rect x="21" y="34" width="42" height="22" rx="1.5" fill="#C2410C" />
          {/* Battlements */}
          <rect x="21" y="29" width="7" height="6" fill="#B45309" />
          <rect x="33" y="29" width="7" height="6" fill="#B45309" />
          <rect x="44" y="29" width="7" height="6" fill="#B45309" />
          <rect x="56" y="29" width="7" height="6" fill="#B45309" />
          {/* Side turrets */}
          <rect x="17" y="25" width="9" height="31" rx="2" fill="#9A3412" />
          <rect x="58" y="25" width="9" height="31" rx="2" fill="#9A3412" />
          <path d="M17 25c0-4 4.5-6 4.5-6s4.5 2 4.5 6H17zM58 25c0-4 4.5-6 4.5-6s4.5 2 4.5 6H58z" fill="#D97706" />
          {/* Arch gate */}
          <path d="M35 56V44a7 7 0 0 1 14 0v12H35z" fill="#431407" />
          <path d="M38 56V45a4 4 0 0 1 8 0v11H38z" fill="#7C2D12" />
          {/* Flag */}
          <line x1="42" y1="29" x2="42" y2="15" stroke="#78350F" strokeWidth="2" />
          <polygon points="42,15 53,19 42,23" fill="#F59E0B" />
        </svg>
      );
  }
};

/* ── Emergency Help 3D Isometric Icons ── */
export const IsoEmergencySiren: React.FC<{ size?: number }> = ({ size = 56 }) => (
  <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true" className="cr-siren-pulse">
    {/* Radiant alert arcs */}
    <path d="M32 7v6M13 17l5 4M51 17l-5 4M9 32h6M49 32h6" stroke="#EF4444" strokeWidth="3.2" strokeLinecap="round" />
    {/* Outer glow halo */}
    <circle cx="32" cy="34" r="17" fill="#FCA5A5" opacity="0.35" />
    {/* Siren dome */}
    <path d="M19 44V31a13 13 0 0 1 26 0v13H19z" fill="#D32F2F" />
    <path d="M23 42V31a9 9 0 0 1 9-9c-2.5 2-4 5-4 9v11h-5z" fill="#FF8A80" opacity="0.55" />
    {/* Metallic collar base */}
    <rect x="15" y="42" width="34" height="7" rx="3" fill="#8E1C1C" />
    <rect x="18" y="44" width="28" height="2" rx="1" fill="#FCA5A5" opacity="0.35" />
    <rect x="12" y="48" width="40" height="5" rx="2.5" fill="#475569" />
  </svg>
);

export const IsoHospitalBuilding: React.FC<{ size?: number }> = ({ size = 48 }) => (
  <svg width={size} height={size} viewBox="0 0 64 64" fill="none" aria-hidden="true">
    <IsoPlate top="#FEE2E2" left="#FECACA" right="#FCA5A5" shadow="rgba(198,40,40,0.12)" />
    {/* Main building block */}
    <rect x="17" y="18" width="30" height="26" rx="3" fill="#FFFFFF" stroke="#E2E8F0" strokeWidth="1.5" />
    <rect x="14" y="14" width="36" height="6" rx="2" fill="#D32F2F" />
    {/* Red medical cross */}
    <rect x="29.5" y="22" width="5" height="12" rx="1" fill="#D32F2F" />
    <rect x="26" y="25.5" width="12" height="5" rx="1" fill="#D32F2F" />
    {/* Entrance & windows */}
    <rect x="27" y="37" width="10" height="7" rx="1" fill="#93C5FD" />
    <rect x="20" y="30" width="4" height="5" rx="0.8" fill="#BFDBFE" />
    <rect x="40" y="30" width="4" height="5" rx="0.8" fill="#BFDBFE" />
  </svg>
);

export const IsoHelplineIcon: React.FC<{
  kind: '112' | '108' | '100' | '1033';
  size?: number;
}> = ({ kind, size = 42 }) => {
  const palette: Record<typeof kind, { bg: string; fg: string; accent: string }> = {
    '112': { bg: '#FEE4E2', fg: '#C62828', accent: '#EF4444' },
    '108': { bg: '#ECFDF3', fg: '#15803D', accent: '#22C55E' },
    '100': { bg: '#EBF3FF', fg: '#0D47A1', accent: '#1A73E8' },
    '1033': { bg: '#FFF7ED', fg: '#C2410C', accent: '#F57C00' },
  };
  const p = palette[kind];
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
      <rect width="48" height="48" rx="14" fill={p.bg} />
      {kind === '112' && (
        <>
          <path d="M24 10l12 5v9c0 8-5 13-12 15-7-2-12-7-12-15v-9l12-5z" fill={p.fg} />
          <path d="M24 17v9M24 30h.02" stroke="#FFFFFF" strokeWidth="3.2" strokeLinecap="round" />
        </>
      )}
      {kind === '108' && (
        <>
          <rect x="11" y="18" width="18" height="14" rx="2.5" fill="#FFFFFF" stroke={p.fg} strokeWidth="2" />
          <path d="M29 22h6l3 4v6h-9V22z" fill={p.accent} />
          <path d="M20 21v8M16 25h8" stroke="#D32F2F" strokeWidth="2.8" strokeLinecap="round" />
          <circle cx="17" cy="34" r="3" fill="#1E293B" />
          <circle cx="33" cy="34" r="3" fill="#1E293B" />
        </>
      )}
      {kind === '100' && (
        <>
          <path d="M24 11l11 4.5v8.5c0 7-4.5 11.5-11 13.5-6.5-2-11-6.5-11-13.5v-8.5L24 11z" fill={p.fg} />
          <path d="M24 17l2.2 4.5 5 .7-3.6 3.5.8 5-4.4-2.3-4.4 2.3.8-5-3.6-3.5 5-.7L24 17z" fill="#FBBF24" />
        </>
      )}
      {kind === '1033' && (
        <>
          <polygon points="15,36 21,12 27,12 33,36" fill="#334155" />
          <path d="M24 16v4M24 24v4M24 31v3" stroke="#FDE047" strokeWidth="2.4" strokeLinecap="round" />
          <rect x="11" y="13" width="26" height="8" rx="2" fill={p.accent} stroke="#FFFFFF" strokeWidth="1.5" />
          <path d="M16 17h16" stroke="#FFFFFF" strokeWidth="1.8" strokeLinecap="round" />
        </>
      )}
    </svg>
  );
};

export const IsoLocationTarget: React.FC<{ size?: number }> = ({ size = 40 }) => (
  <svg width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
    <rect width="48" height="48" rx="14" fill="#EBF3FF" />
    <circle cx="24" cy="24" r="10" stroke="#1A73E8" strokeWidth="3" />
    <circle cx="24" cy="24" r="4" fill="#0066FF" />
    <path d="M24 9v5M24 34v5M9 24h5M34 24h5" stroke="#1A73E8" strokeWidth="2.8" strokeLinecap="round" />
  </svg>
);

