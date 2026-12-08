"use client";
import { useI18n } from "@/lib/i18n";
import type { Lang } from "@/lib/types";

export function LangSwitch() {
  const { lang, setLang } = useI18n();
  const opts: [Lang, string, string][] = [["en", "EN", "English"], ["ms", "BM", "Bahasa Melayu"]];
  return (
    <div role="group" aria-label="Language / Bahasa" className="inline-flex rounded-full border border-edge bg-card p-1">
      {opts.map(([v, short, full]) => (
        <button key={v} type="button" aria-pressed={lang === v} aria-label={full} onClick={() => setLang(v)}
          className={`min-h-11 min-w-12 rounded-full px-3 text-sm font-semibold transition-colors ${lang === v ? "bg-ink text-white" : "text-ink hover:bg-ground"}`}>
          {short}
        </button>
      ))}
    </div>
  );
}
