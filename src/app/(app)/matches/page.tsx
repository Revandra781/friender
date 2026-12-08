"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { LangSwitch } from "@/components/lang-switch";
import { ProfileArt, Spinner } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import type { MatchSummary } from "@/lib/types";
import { useAgo } from "@/lib/use-ago";

export default function Matches() {
  const { t } = useI18n();
  const ago = useAgo();
  const [list, setList] = useState<MatchSummary[] | null>(null);
  const [myId, setMyId] = useState<string | null>(null);

  useEffect(() => {
    store.matches().then(setList);
    store.myId().then(setMyId);
  }, []);

  return (
    <main className="flex flex-1 flex-col px-4 pt-[max(1rem,env(safe-area-inset-top))]">
      <header className="flex items-center justify-between gap-3 py-3">
        <h1 className="text-[2rem] font-extrabold">{t("matches.title")}</h1>
        <LangSwitch />
      </header>
      {list === null ? (
        <Spinner label={t("matches.title")} />
      ) : list.length === 0 ? (
        <div className="flex flex-1 flex-col items-center justify-center pb-10 text-center">
          <h2 className="text-2xl font-bold">{t("matches.empty.title")}</h2>
          <p className="mt-2 max-w-xs text-muted">{t("matches.empty.body")}</p>
          <Link href="/discover" className="btn-primary mt-6">{t("matches.empty.cta")}</Link>
        </div>
      ) : (
        <ul className="panel divide-y divide-line overflow-hidden">
          {list.map((m) => {
            const last = m.lastMessage;
            const preview = !last ? t("matches.new") : last.sender === myId ? t("matches.you", { msg: last.body }) : last.body;
            return (
              <li key={m.id}>
                <Link href={`/chat/${m.id}`} className="flex items-center gap-3 px-4 py-3.5 transition-colors hover:bg-ground">
                  <ProfileArt id={m.other.id} palette={m.other.palette} className="h-14 w-14 shrink-0 rounded-2xl" />
                  <div className="min-w-0 flex-1">
                    <div className="flex items-baseline justify-between gap-2">
                      <p className="truncate font-display text-lg font-bold">{m.other.nickname}</p>
                      <time className="shrink-0 text-xs text-muted" dateTime={last?.createdAt ?? m.createdAt}>{ago(last?.createdAt ?? m.createdAt)}</time>
                    </div>
                    <p className="text-sm font-semibold text-muted">
                      {m.other.uniShort}
                      {m.crossUni && <span className="ml-2 rounded-full bg-blue-soft px-2 py-0.5 text-xs text-blue">{t("matches.other")}</span>}
                    </p>
                    <p className={`mt-0.5 truncate text-[0.95rem] ${last ? "text-ink" : "font-semibold text-coral-ink"}`}>{preview}</p>
                  </div>
                </Link>
              </li>
            );
          })}
        </ul>
      )}
    </main>
  );
}
