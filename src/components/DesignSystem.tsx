import { ReactNode } from 'react';
import { ArrowLeft, Check, ChevronRight } from 'lucide-react';
import { PremiumIconKey } from '../assets/premiumAssets';
import { PremiumIsometricIcon } from './PremiumIcons';

/**
 * Consistent Material 3 / Apple Maps top app bar.
 * Guarantees 44x44px minimum touch target for navigation affordances.
 */
export function ScreenHeader({
  title,
  subtitle,
  onBack,
  rightSlot,
  progress,
}: {
  title: string;
  subtitle?: string;
  onBack?: () => void;
  rightSlot?: ReactNode;
  progress?: number;
}) {
  return (
    <header className="shrink-0 bg-white/95 dark:bg-[#111b29]/95 backdrop-blur-md border-b border-[#e3e8f0] dark:border-[#1f2e42] z-20">
      <div className="h-[58px] px-2 sm:px-4 max-w-6xl mx-auto flex items-center gap-2">
        {onBack && (
          <button
            type="button"
            onClick={onBack}
            aria-label="Go back"
            className="w-11 h-11 rounded-full flex items-center justify-center text-[#1c2431] dark:text-[#edf1f7] hover:bg-[#f4f7fc] dark:hover:bg-[#1c2b40] cr-press cursor-pointer shrink-0"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
        )}
        <div className="min-w-0 flex-1 pl-0.5">
          <h1 className="text-[17px] font-bold font-display tracking-[-0.015em] text-[#0f1e36] dark:text-[#f3f6fb] truncate leading-tight">
            {title}
          </h1>
          {subtitle && (
            <p className="text-xs font-medium text-[#566070] dark:text-[#aeb8c7] truncate mt-0.5">
              {subtitle}
            </p>
          )}
        </div>
        {rightSlot && <div className="shrink-0 flex items-center gap-1.5 pr-1">{rightSlot}</div>}
      </div>
      {typeof progress === 'number' && (
        <div className="w-full h-[3px] bg-[#edf2f9] dark:bg-[#1c2b40]">
          <div
            className="h-full bg-[#1a73e8] dark:bg-[#8ab4f8] transition-all duration-300 ease-out"
            style={{ width: `${Math.max(0, Math.min(100, progress))}%` }}
          />
        </div>
      )}
    </header>
  );
}

/**
 * Clean single-elevation rounded-2xl surface container.
 */
export function SurfaceCard({
  children,
  className = '',
  padding = 'p-4',
}: {
  children: ReactNode;
  className?: string;
  padding?: string;
}) {
  return (
    <div
      className={`rounded-2xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-sm ${padding} ${className}`}
    >
      {children}
    </div>
  );
}

/**
 * Editorial section title with optional single-line action.
 */
export function SectionHeading({
  title,
  subtitle,
  actionLabel,
  onAction,
}: {
  title: string;
  subtitle?: string;
  actionLabel?: string;
  onAction?: () => void;
}) {
  return (
    <div className="flex items-end justify-between gap-3">
      <div className="min-w-0">
        <h2 className="text-[18px] font-bold font-display tracking-[-0.015em] text-[#0f1e36] dark:text-[#f3f6fb] leading-snug">
          {title}
        </h2>
        {subtitle && (
          <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5">{subtitle}</p>
        )}
      </div>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="text-xs font-semibold text-[#1a73e8] dark:text-[#8ab4f8] hover:underline whitespace-nowrap shrink-0 min-h-[32px] px-1 cursor-pointer"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}

/**
 * Tactile selection row using approved isometric icons.
 * Used across the 5-step planner, preferences, and profile lists.
 */
export function OptionRow({
  icon,
  title,
  description,
  selected = false,
  trailing,
  onClick,
  iconSize = 42,
}: {
  icon: PremiumIconKey;
  title: string;
  description?: string;
  selected?: boolean;
  trailing?: 'check' | 'chevron' | 'none';
  onClick: () => void;
  iconSize?: number;
}) {
  const showTrailing = trailing ?? (selected ? 'check' : 'none');

  return (
    <button
      type="button"
      onClick={onClick}
      className={`w-full min-h-[62px] rounded-2xl px-3.5 py-2.5 flex items-center gap-3.5 text-left border cr-press cursor-pointer ${
        selected
          ? 'bg-[#e8f0fe]/70 dark:bg-[#1a73e8]/18 border-[#1a73e8] dark:border-[#8ab4f8] cr-shadow-sm'
          : 'bg-white dark:bg-[#111b29] border-[#e3e8f0] dark:border-[#1f2e42] hover:bg-[#f4f7fc] dark:hover:bg-[#162233]'
      }`}
    >
      <div
        className={`rounded-xl p-1 shrink-0 transition-colors ${
          selected ? 'bg-white dark:bg-[#0b121c]' : 'bg-[#f4f7fc] dark:bg-[#162233]'
        }`}
      >
        <PremiumIsometricIcon icon={icon} size={iconSize} active={selected} />
      </div>
      <div className="flex-1 min-w-0">
        <p className="text-[15px] font-semibold text-[#0f1e36] dark:text-[#f3f6fb] leading-snug">
          {title}
        </p>
        {description && (
          <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5 leading-relaxed">
            {description}
          </p>
        )}
      </div>
      {showTrailing === 'check' && (
        <span
          className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 transition-colors ${
            selected
              ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c]'
              : 'bg-[#edf2f9] dark:bg-[#1c2b40] border border-[#cfd8e3] dark:border-[#2c3d54]'
          }`}
        >
          {selected && <Check className="w-3.5 h-3.5 stroke-[2.6]" />}
        </span>
      )}
      {showTrailing === 'chevron' && (
        <ChevronRight className="w-4 h-4 text-[#737e8f] shrink-0" />
      )}
    </button>
  );
}

/**
 * Clean interactive segmented control bar (Material 3 / Apple Maps style).
 */
export function SegmentedTabs<T extends string>({
  options,
  value,
  onChange,
  className = '',
}: {
  options: { id: T; label: string; icon?: ReactNode }[];
  value: T;
  onChange: (val: T) => void;
  className?: string;
}) {
  return (
    <div
      className={`p-1 rounded-xl bg-[#edf2f9] dark:bg-[#162233] border border-[#e3e8f0]/60 dark:border-[#1f2e42] flex items-center gap-1 ${className}`}
    >
      {options.map((opt) => {
        const active = opt.id === value;
        return (
          <button
            key={opt.id}
            type="button"
            onClick={() => onChange(opt.id)}
            className={`flex-1 min-h-[38px] px-3 rounded-lg text-xs font-semibold flex items-center justify-center gap-1.5 whitespace-nowrap cr-press cursor-pointer ${
              active
                ? 'bg-white dark:bg-[#0b121c] text-[#1a73e8] dark:text-[#8ab4f8] cr-shadow-sm'
                : 'text-[#566070] dark:text-[#aeb8c7] hover:text-[#1c2431] dark:hover:text-[#edf1f7]'
            }`}
          >
            {opt.icon}
            {opt.label}
          </button>
        );
      })}
    </div>
  );
}

/**
 * Tactile Material 3 primary / secondary buttons with >= 44px height.
 */
export function PrimaryButton({
  children,
  onClick,
  disabled = false,
  className = '',
  type = 'button',
}: {
  children: ReactNode;
  onClick?: () => void;
  disabled?: boolean;
  className?: string;
  type?: 'button' | 'submit';
}) {
  return (
    <button
      type={type}
      disabled={disabled}
      onClick={onClick}
      className={`h-12 px-5 rounded-xl bg-[#1a73e8] hover:bg-[#155ec2] dark:bg-[#8ab4f8] dark:hover:bg-[#a1c4fa] text-white dark:text-[#0b121c] font-semibold text-sm flex items-center justify-center gap-2 disabled:opacity-45 disabled:cursor-not-allowed cr-press cr-shadow-sm cursor-pointer whitespace-nowrap ${className}`}
    >
      {children}
    </button>
  );
}

export function SecondaryButton({
  children,
  onClick,
  disabled = false,
  className = '',
  type = 'button',
}: {
  children: ReactNode;
  onClick?: () => void;
  disabled?: boolean;
  className?: string;
  type?: 'button' | 'submit';
}) {
  return (
    <button
      type={type}
      disabled={disabled}
      onClick={onClick}
      className={`h-12 px-4 rounded-xl bg-white dark:bg-[#111b29] hover:bg-[#f4f7fc] dark:hover:bg-[#162233] border border-[#cfd8e3] dark:border-[#2c3d54] text-[#1c2431] dark:text-[#edf1f7] font-semibold text-sm flex items-center justify-center gap-2 disabled:opacity-45 disabled:cursor-not-allowed cr-press cursor-pointer whitespace-nowrap ${className}`}
    >
      {children}
    </button>
  );
}

/**
 * Sticky bottom action dock with crisp border separation.
 */
export function StickyBottomBar({
  children,
  maxWidthClass = 'max-w-5xl',
}: {
  children: ReactNode;
  maxWidthClass?: string;
}) {
  return (
    <div className="shrink-0 bg-white/95 dark:bg-[#111b29]/95 backdrop-blur-md border-t border-[#e3e8f0] dark:border-[#1f2e42]">
      <div className={`${maxWidthClass} mx-auto px-4 py-3 flex items-center gap-3`}>
        {children}
      </div>
    </div>
  );
}
