"use client";
import { useEffect, useId, useRef } from "react";

export function Logo({ size = 28 }: { size?: number }) {
  return (
    <span className="inline-flex items-center gap-2" aria-label="friender">
      <svg width={size * 1.45} height={size} viewBox="0 0 41 28" aria-hidden="true">
        <circle cx="14" cy="14" r="11" fill="none" stroke="var(--color-blue)" strokeWidth="3.2" />
        <circle cx="27" cy="14" r="11" fill="none" stroke="var(--color-coral)" strokeWidth="3.2" />
      </svg>
      <span className="font-display text-[1.45rem] font-bold leading-none tracking-[-0.03em] text-ink" aria-hidden="true">
        friender
      </span>
    </span>
  );
}

const paths: Record<string, React.ReactNode> = {
  compass: (<><circle cx="12" cy="12" r="9" /><path d="m15.5 8.5-2 5-5 2 2-5 5-2Z" /></>),
  friends: (<><circle cx="9" cy="8.5" r="3.5" /><path d="M2.5 19.5c.8-3.2 3.3-5 6.5-5s5.7 1.8 6.5 5" /><circle cx="17" cy="8" r="2.6" /><path d="M16.5 13.2c2.5.1 4.4 1.7 5 4.3" /></>),
  chats: (<><path d="M20 12a8 8 0 0 1-11.6 7.1L4 20l1-4.2A8 8 0 1 1 20 12Z" /></>),
  shield: (<><path d="M12 3 5 6v5c0 4.5 3 8.3 7 10 4-1.7 7-5.5 7-10V6l-7-3Z" /><path d="m9 12 2 2 4-4" /></>),
  x: (<><path d="M6 6l12 12M18 6 6 18" /></>),
  pen: (<><path d="M4 20h4L19 9l-4-4L4 16v4Z" /><path d="m13.5 6.5 4 4" /></>),
  check: (<><path d="m5 12.5 4.5 4.5L19 7.5" /></>),
  back: (<><path d="M15 5 8 12l7 7" /></>),
  flag: (<><path d="M5 21V4M5 4h11l-2 4 2 4H5" /></>),
  send: (<><path d="M4 12 20 4l-6 16-3-7-7-1Z" /></>),
  shuffle: (<><path d="M4 7h3c5 0 5 10 10 10h3M4 17h3c1.6 0 2.7-1 3.6-2.4M14 9.4C14.9 8 16 7 17 7h3M17 4l3 3-3 3M17 14l3 3-3 3" /></>),
  globe: (<><circle cx="12" cy="12" r="9" /><path d="M3 12h18M12 3c2.5 2.7 3.6 5.7 3.6 9s-1.1 6.3-3.6 9c-2.5-2.7-3.6-5.7-3.6-9S9.5 5.7 12 3Z" /></>),
  pin: (<><path d="M12 21s7-6.2 7-12a7 7 0 1 0-14 0c0 5.8 7 12 7 12Z" /><circle cx="12" cy="9" r="2.5" /></>),
  image: (<><rect x="3.5" y="5" width="17" height="14" rx="3" /><circle cx="9" cy="10" r="1.8" /><path d="m4 17 5-4.5 4 3.5 3-2.5 4 3.5" /></>),
  lock: (<><rect x="5" y="10.5" width="14" height="10" rx="2.5" /><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5" /></>),
  mail: (<><rect x="3.5" y="5.5" width="17" height="13" rx="2.5" /><path d="m4.5 7 7.5 6 7.5-6" /></>),
  card: (<><rect x="3" y="5.5" width="18" height="13" rx="2.5" /><circle cx="8.5" cy="11" r="2" /><path d="M6 15.5c.5-1.2 1.4-1.8 2.5-1.8s2 .6 2.5 1.8M14 10h4M14 13.5h3" /></>),
};

export function Icon({ name, size = 22, className = "" }: { name: keyof typeof paths; size?: number; className?: string }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" className={className}>
      {paths[name]}
    </svg>
  );
}

function hash(s: string) {
  let h = 2166136261;
  for (const c of s) h = Math.imul(h ^ c.charCodeAt(0), 16777619);
  return h >>> 0;
}

/** Stands in for a face: the profile's pastel with a few circles placed from its id. */
export function ProfileArt({ id, palette, className = "" }: { id: string; palette: number; className?: string }) {
  const h = hash(id);
  const big = 30 + (h % 12);
  const bx = 34 + ((h >> 4) % 32);
  const by = 34 + ((h >> 9) % 30);
  const rx = 100 - bx + ((h >> 13) % 16) - 8;
  const ry = 100 - by + ((h >> 17) % 16) - 8;
  return (
    <svg viewBox="0 0 100 100" className={className} aria-hidden="true" style={{ background: `var(--color-p${palette})` }}>
      <circle cx={bx} cy={by} r={big} fill={`var(--color-p${palette}s)`} opacity="0.9" />
      <circle cx={rx} cy={ry} r={big * 0.62} fill="none" stroke="var(--color-ink)" strokeWidth="3" />
      <circle cx={(h >> 21) % 2 ? 18 : 82} cy={(h >> 22) % 2 ? 20 : 80} r="5" fill="var(--color-ink)" />
    </svg>
  );
}

export function Toggle({ label, desc, checked, onChange, locked, lockedLabel }: {
  label: string; desc: string; checked: boolean; onChange?: (v: boolean) => void; locked?: boolean; lockedLabel?: string;
}) {
  const id = useId();
  return (
    <div className="flex items-start gap-4 py-4">
      <div className="min-w-0 flex-1">
        <label htmlFor={id} className="block font-semibold text-ink">{label}</label>
        <p id={`${id}-d`} className="mt-0.5 text-sm text-muted">{desc}</p>
      </div>
      <button
        id={id}
        type="button"
        role="switch"
        aria-checked={checked}
        aria-describedby={`${id}-d`}
        aria-disabled={locked || undefined}
        onClick={() => !locked && onChange?.(!checked)}
        className={`relative mt-0.5 h-11 w-[60px] shrink-0 rounded-full transition-colors ${checked ? "bg-blue" : "bg-edge"} ${locked ? "cursor-not-allowed opacity-70" : ""}`}
      >
        <span className={`absolute top-1.5 left-1.5 grid h-8 w-8 place-items-center rounded-full bg-white shadow transition-transform ${checked ? "translate-x-4" : ""}`}>
          {locked && <Icon name="lock" size={14} className="text-muted" />}
        </span>
        {locked && <span className="sr-only">{lockedLabel}</span>}
      </button>
    </div>
  );
}

export function Chip({ selected, onClick, children, shared }: { selected?: boolean; onClick?: () => void; children: React.ReactNode; shared?: boolean }) {
  const base = "inline-flex min-h-11 items-center gap-1.5 rounded-full px-4 text-[0.95rem] font-medium transition-colors";
  if (!onClick) {
    return (
      <span className={`${base} min-h-9 px-3 text-sm ${shared ? "bg-blue text-white" : "bg-ground text-ink"}`}>
        {shared && <Icon name="check" size={14} />}
        {children}
      </span>
    );
  }
  return (
    <button type="button" aria-pressed={selected} onClick={onClick}
      className={`${base} border ${selected ? "border-blue bg-blue text-white" : "border-edge bg-card text-ink hover:border-ink"}`}>
      {selected && <Icon name="check" size={16} />}
      {children}
    </button>
  );
}

/** Bottom sheet dialog using the native <dialog>, so focus trap and Escape come free. */
export function Sheet({ open, onClose, title, children }: { open: boolean; onClose: () => void; title: string; children: React.ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const d = ref.current;
    if (!d) return;
    if (open && !d.open) d.showModal();
    if (!open && d.open) d.close();
  }, [open]);
  return (
    <dialog
      ref={ref}
      onClose={onClose}
      onClick={(e) => e.target === ref.current && onClose()}
      aria-label={title}
      className="m-0 mt-auto max-h-[90dvh] w-full max-w-none rounded-t-[28px] bg-card p-0 text-ink backdrop:bg-ink/50 sm:m-auto sm:max-w-md sm:rounded-[28px]"
    >
      <div className="px-5 pt-3 pb-[max(1.25rem,env(safe-area-inset-bottom))]">
        <div className="mx-auto mb-3 h-1.5 w-10 rounded-full bg-line sm:hidden" aria-hidden="true" />
        <div className="mb-4 flex items-start justify-between gap-3">
          <h2 className="pt-2 text-xl font-bold">{title}</h2>
          <button type="button" onClick={onClose} className="grid h-11 w-11 shrink-0 place-items-center rounded-full hover:bg-ground" aria-label="Close">
            <Icon name="x" />
          </button>
        </div>
        {children}
      </div>
    </dialog>
  );
}

export function Spinner({ label }: { label: string }) {
  return (
    <div role="status" className="flex flex-col items-center gap-3 py-16 text-muted">
      <svg className="h-8 w-8 animate-spin" viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="12" cy="12" r="9" fill="none" stroke="var(--color-line)" strokeWidth="3" />
        <path d="M21 12a9 9 0 0 0-9-9" fill="none" stroke="var(--color-blue)" strokeWidth="3" strokeLinecap="round" />
      </svg>
      <span className="text-sm font-medium">{label}</span>
    </div>
  );
}
