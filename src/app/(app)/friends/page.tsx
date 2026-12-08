"use client";
import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { CampusMap, type Pin } from "@/components/campus-map";
import { LangSwitch } from "@/components/lang-switch";
import { useWhere } from "@/components/profile-card";
import { Icon, ProfileArt, Spinner } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import type { MatchSummary, University } from "@/lib/types";
import { useMe } from "@/lib/use-me";

// Friends are mutual matches, placed at their campus. A student's own location never leaves the database.
export default function Friends() {
  const { t } = useI18n();
  const where = useWhere();
  const { me } = useMe();
  const [list, setList] = useState<MatchSummary[] | null>(null);
  const [unis, setUnis] = useState<University[]>([]);
  const [selected, setSelected] = useState<string | null>(null);

  useEffect(() => {
    store.matches().then(setList);
    store.universities().then(setUnis);
  }, []);

  const myUni = me?.university.id;
  const byUni = useMemo(() => {
    const g = new Map<string, MatchSummary[]>();
    for (const m of list ?? []) g.set(m.other.uniId, [...(g.get(m.other.uniId) ?? []), m]);
    return g;
  }, [list]);

  // Your campus first, then the busiest.
  const campuses = useMemo(
    () => unis
      .filter((u) => byUni.has(u.id) || u.id === myUni)
      .sort((a, b) => Number(b.id === myUni) - Number(a.id === myUni) || (byUni.get(b.id)?.length ?? 0) - (byUni.get(a.id)?.length ?? 0)),
    [unis, byUni, myUni],
  );

  const count = useCallback((n: number) => (n === 1 ? t("friends.count.one") : t("friends.count.many", { n })), [t]);
  const pins: Pin[] = useMemo(() => campuses.map((u) => {
    const n = byUni.get(u.id)?.length ?? 0;
    const mine = u.id === myUni;
    return { id: u.id, lat: u.lat, lng: u.lng, count: n, mine, label: `${u.shortName}${mine ? ` (${t("friends.you")})` : ""}: ${count(n)}` };
  }), [campuses, byUni, myUni, t, count]);

  const shown = selected ? campuses.filter((u) => u.id === selected) : campuses.filter((u) => byUni.has(u.id));

  return (
    <main className="flex flex-1 flex-col gap-4 px-4 pt-[max(1rem,env(safe-area-inset-top))] pb-6">
      <header className="flex items-center justify-between gap-3 pt-3">
        <h1 className="text-[2rem] font-extrabold">{t("friends.title")}</h1>
        <LangSwitch />
      </header>

      {list === null ? (
        <Spinner label={t("friends.title")} />
      ) : list.length === 0 ? (
        <div className="flex flex-1 flex-col items-center justify-center pb-10 text-center">
          <h2 className="text-2xl font-bold">{t("friends.empty.title")}</h2>
          <p className="mt-2 max-w-xs text-muted">{t("friends.empty.body")}</p>
          <Link href="/discover" className="btn-primary mt-6">{t("matches.empty.cta")}</Link>
        </div>
      ) : (
        <>
          <CampusMap pins={pins} selected={selected} onSelect={(id) => setSelected((s) => (s === id ? null : id))} label={t("friends.map")} />
          <p className="flex gap-2 text-sm text-muted"><Icon name="lock" size={18} className="mt-px shrink-0 text-green" />{t("friends.note")}</p>

          {selected && <button type="button" onClick={() => setSelected(null)} className="btn-text self-start">{t("friends.all")}</button>}

          {shown.map((u) => {
            const friends = byUni.get(u.id) ?? [];
            return (
              <section key={u.id} aria-labelledby={`c-${u.id}`} className="panel overflow-hidden">
                <button type="button" onClick={() => setSelected((s) => (s === u.id ? null : u.id))} aria-pressed={selected === u.id}
                  className="flex min-h-14 w-full items-center gap-3 px-4 py-3 text-left hover:bg-ground">
                  <span className={`h-3 w-3 shrink-0 rounded-full ${u.id === myUni ? "bg-coral-ink" : "bg-blue"}`} aria-hidden="true" />
                  <span className="min-w-0 flex-1">
                    <span id={`c-${u.id}`} className="block truncate font-semibold">{u.name}</span>
                    <span className="block text-sm text-muted">{u.city}, {u.state}{u.id === myUni ? ` · ${t("friends.you")}` : ""}</span>
                  </span>
                  <span className="shrink-0 text-sm font-semibold text-muted">{count(friends.length)}</span>
                </button>
                {friends.length > 0 && (
                  <ul className="divide-y divide-line border-t border-line">
                    {friends.map((m) => (
                      <li key={m.id}>
                        <Link href={`/chat/${m.id}`} className="flex items-center gap-3 px-4 py-3 hover:bg-ground">
                          <ProfileArt id={m.other.id} palette={m.other.palette} className="h-11 w-11 shrink-0 rounded-xl" />
                          <span className="min-w-0 flex-1">
                            <span className="block truncate font-display text-lg font-bold">{m.other.nickname}</span>
                            <span className="block text-sm text-muted">{where(m.other)}</span>
                          </span>
                          <Icon name="chats" size={20} className="shrink-0 text-blue" />
                        </Link>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            );
          })}
        </>
      )}
    </main>
  );
}
