"use client";
import { useI18n } from "./i18n";

export function useAgo() {
  const { lang } = useI18n();
  const rtf = new Intl.RelativeTimeFormat(lang === "ms" ? "ms-MY" : "en-MY", { numeric: "auto" });
  return (iso: string) => {
    const mins = Math.round((Date.parse(iso) - Date.now()) / 60000);
    if (Math.abs(mins) < 60) return rtf.format(mins, "minute");
    if (Math.abs(mins) < 1440) return rtf.format(Math.round(mins / 60), "hour");
    return rtf.format(Math.round(mins / 1440), "day");
  };
}
