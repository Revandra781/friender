"use client";
import { useI18n } from "@/lib/i18n";
import type { Card, Interest } from "@/lib/types";
import { Chip, Icon, ProfileArt } from "./ui";

export function useWhere() {
  const { t } = useI18n();
  return (c: Pick<Card, "distanceKm" | "uniShort" | "uniState">) =>
    c.distanceKm == null ? `${c.uniShort} · ${c.uniState}` : c.distanceKm === 0 ? t("card.under500") : t("card.km", { km: c.distanceKm });
}

export function ProfileCard({ card, interests, reason }: { card: Card; interests: Map<string, Interest>; reason?: string }) {
  const { t, lang } = useI18n();
  const where = useWhere();
  const label = (id: string) => interests.get(id)?.[lang] ?? id;
  const shared = new Set(card.shared);
  const n = card.shared.length;
  // Shared interests lead, so the reason to connect is the first thing read.
  const ordered = [...card.interests].sort((a, b) => Number(shared.has(b)) - Number(shared.has(a)));

  return (
    <article className="panel overflow-hidden" aria-label={card.nickname}>
      <div className="relative flex items-end gap-4 p-5 pb-4" style={{ background: `var(--color-p${card.palette})` }}>
        <ProfileArt id={card.id} palette={card.palette} className="h-20 w-20 shrink-0 rounded-[22px] ring-4 ring-white/70" />
        <div className="min-w-0 pb-1">
          <p className="inline-flex items-center gap-1 rounded-full bg-white/80 px-2.5 py-1 text-xs font-semibold text-green">
            <Icon name="shield" size={14} />
            {t("card.verified", { uni: card.uniShort })}
          </p>
          <h2 className="mt-2 truncate text-[1.75rem] font-extrabold">{card.nickname}</h2>
          {n > 0 && (
            <p className="mt-1.5 inline-flex rounded-full bg-ink px-2.5 py-1 text-xs font-semibold text-white">
              {n === 1 ? t("card.shared.one") : t("card.shared.many", { n })}
            </p>
          )}
        </div>
      </div>

      <div className="space-y-5 p-5">
        <dl className="flex flex-wrap gap-x-4 gap-y-1 text-[0.95rem] text-muted">
          <div className="inline-flex items-center gap-1.5 font-semibold text-ink">
            <dt className="sr-only">{t("card.dt.where")}</dt>
            <Icon name={card.distanceKm == null ? "globe" : "pin"} size={17} />
            <dd>{where(card)}</dd>
          </div>
          <div><dt className="sr-only">{t("card.dt.faculty")}</dt><dd>{card.faculty ?? t("card.facultyHidden")}</dd></div>
          <div><dt className="sr-only">{t("card.dt.year")}</dt><dd>{t("card.year", { n: card.year })}</dd></div>
        </dl>

        <p className="font-display text-[1.35rem] leading-snug font-semibold text-ink">{card.prompt}</p>

        {reason && (
          <p className="rounded-[var(--radius-control)] bg-blue-soft px-4 py-3 text-[0.95rem] text-ink">
            <span className="font-semibold text-blue">{t("card.ai")}</span> {reason}
          </p>
        )}

        <div>
          <h3 className="mb-2 text-sm font-semibold text-muted">{t("card.looking")}</h3>
          <p className="flex flex-wrap gap-2">
            {card.lookingFor.map((l) => (
              <span key={l} className="rounded-full bg-coral-soft px-3 py-1.5 text-sm font-semibold text-coral-ink">{t(`lf.${l}`)}</span>
            ))}
          </p>
        </div>

        <div>
          <h3 className="mb-2 text-sm font-semibold">
            <span className={n ? "text-blue" : "text-muted"}>
              {n === 0 ? t("card.shared.none") : n === 1 ? t("card.shared.one") : t("card.shared.many", { n })}
            </span>
          </h3>
          <p className="flex flex-wrap gap-2">
            {ordered.map((i) => <Chip key={i} shared={shared.has(i)}>{label(i)}</Chip>)}
          </p>
        </div>
      </div>
    </article>
  );
}
