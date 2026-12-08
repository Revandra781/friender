"use client";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { PhotoBox, PhotoButton } from "@/components/photo";
import { Icon, ProfileArt, Sheet, Spinner } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import { call } from "@/lib/store/java";
import type { Card, MatchSummary, Message, ReportReason } from "@/lib/types";
import { useAgo } from "@/lib/use-ago";

const REASONS: ReportReason[] = ["harassment", "spam", "fake", "underage", "unsafe", "other"];

export default function Chat() {
  const { id } = useParams<{ id: string }>();
  const { t } = useI18n();
  const router = useRouter();
  const ago = useAgo();
  const [match, setMatch] = useState<MatchSummary | null | undefined>(undefined);
  const [msgs, setMsgs] = useState<Message[]>([]);
  const [myId, setMyId] = useState<string | null>(null);
  const [allowReveal, setAllowReveal] = useState(true);
  const [draft, setDraft] = useState("");
  const [err, setErr] = useState<string | null>(null);
  const [reportOpen, setReportOpen] = useState(false);
  const end = useRef<HTMLDivElement>(null);

  useEffect(() => {
    store.matches().then((all) => setMatch(all.find((m) => m.id === id) ?? null));
    store.messages(id).then(setMsgs);
    store.myId().then(setMyId);
    store.me().then((m) => setAllowReveal(m?.profile?.allowPhotoReveal ?? true));
    return store.onMessage(id, (m) => setMsgs((list) => (list.some((x) => x.id === m.id) ? list : [...list, m])));
  }, [id]);

  useEffect(() => {
    end.current?.scrollIntoView({ block: "end" });
  }, [msgs.length]);

  async function send(e: React.FormEvent) {
    e.preventDefault();
    setErr(null);
    const r = await store.sendMessage(id, draft);
    if (r.ok) {
      setMsgs((list) => (list.some((x) => x.id === r.message.id) ? list : [...list, r.message]));
      setDraft("");
    } else setErr(t(`chat.err.${r.error}`));
  }

  async function reveal() {
    await store.consentReveal(id);
    setMatch((m) => m && { ...m, revealMine: true });
  }

  if (match === undefined) return <Spinner label="" />;
  if (match === null) {
    return (
      <main className="flex flex-1 flex-col items-center justify-center px-6 text-center">
        <p className="text-lg font-semibold">{t("chat.err.blocked")}</p>
        <Link href="/matches" className="btn-quiet mt-6">{t("common.back")}</Link>
      </main>
    );
  }

  const name = match.other.nickname;
  return (
    <main className="flex h-dvh flex-col">
      <header className="z-10 border-b border-line bg-card px-2 pt-[env(safe-area-inset-top)]">
        <div className="flex items-center gap-2 py-2">
          <Link href="/matches" className="grid h-11 w-11 shrink-0 place-items-center rounded-full hover:bg-ground" aria-label={t("common.back")}><Icon name="back" /></Link>
          <ProfileArt id={match.other.id} palette={match.other.palette} className="h-10 w-10 shrink-0 rounded-xl" />
          <div className="min-w-0 flex-1">
            <h1 className="truncate font-display text-lg font-bold">{name}</h1>
            <p className="truncate text-xs font-medium text-muted">{match.other.uniShort}{match.other.faculty ? ` · ${match.other.faculty}` : ""}</p>
          </div>
          <button type="button" onClick={() => setReportOpen(true)} aria-label={t("chat.report")} className="inline-flex min-h-11 shrink-0 items-center gap-1.5 rounded-full bg-coral-soft px-3 text-sm font-semibold text-coral-ink hover:brightness-95">
            <Icon name="flag" size={18} />{t("chat.report.short")}
          </button>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto px-4 py-4">
        <div role="note" className="rounded-[var(--radius-control)] bg-green-soft px-4 py-3 text-sm text-green">
          <p className="flex gap-2 font-medium"><Icon name="shield" size={18} className="mt-px shrink-0" />{t("chat.tip")}</p>
          {match.crossUni && <p className="mt-1.5 pl-[26px]">{t("chat.tip.cross")}</p>}
        </div>

        <RevealRow match={match} name={name} allow={allowReveal} onReveal={reveal} myId={myId} />

        <p className="my-6 text-center text-xs text-muted">{t("chat.start", { when: ago(match.createdAt) })}</p>
        <ol className="space-y-2">
          {msgs.map((m) => {
            const mine = m.sender === myId;
            return (
              <li key={m.id} className={`flex ${mine ? "justify-end" : "justify-start"}`}>
                <p className={`max-w-[80%] rounded-[20px] px-4 py-2.5 text-[0.97rem] break-words ${mine ? "rounded-br-md bg-blue text-white" : "rounded-bl-md bg-card text-ink shadow-[var(--shadow-card)]"}`}>
                  <span className="sr-only">{mine ? "You: " : `${name}: `}</span>{m.body}
                </p>
              </li>
            );
          })}
        </ol>
        {myId && !msgs.some((m) => m.sender === myId) && (
          <Icebreakers card={match.other} onPick={(s) => { setDraft(s); document.getElementById("msg")?.focus(); }} />
        )}
        <div ref={end} />
      </div>

      <form onSubmit={send} className="border-t border-line bg-card px-3 pt-2 pb-[max(0.5rem,env(safe-area-inset-bottom))]">
        {err && <p role="alert" className="mb-2 rounded-xl bg-coral-soft px-3 py-2 text-sm font-medium text-coral-ink">{err}</p>}
        <div className="flex items-end gap-2">
          <label htmlFor="msg" className="sr-only">{t("chat.placeholder")}</label>
          <textarea id="msg" rows={1} maxLength={1000} value={draft} placeholder={t("chat.placeholder")}
            onChange={(e) => { setDraft(e.target.value); setErr(null); }}
            onKeyDown={(e) => { if (e.key === "Enter" && !e.shiftKey) { e.preventDefault(); e.currentTarget.form?.requestSubmit(); } }}
            className="field max-h-32 min-h-12 resize-none py-3 field-sizing-content" />
          <button type="submit" disabled={!draft.trim()} className="btn-primary h-12 w-12 shrink-0 px-0" aria-label={t("chat.send")}><Icon name="send" /></button>
        </div>
      </form>

      <ReportSheet open={reportOpen} onClose={() => setReportOpen(false)} name={name} userId={match.other.id} matchId={id}
        onDone={() => router.replace("/matches")} />
    </main>
  );
}

function RevealRow({ match, name, allow, onReveal, myId }: {
  match: MatchSummary; name: string; allow: boolean; onReveal: () => void; myId: string | null;
}) {
  const { t } = useI18n();
  const both = match.revealMine && match.revealTheirs;
  let body: React.ReactNode;
  if (both) body = <p className="font-medium text-green">{t("chat.reveal.done")}</p>;
  else if (!allow) body = <p className="text-muted">{t("chat.reveal.off")}</p>;
  else if (match.revealMine) body = <p className="text-muted">{t("chat.reveal.waiting", { name })}</p>;
  else body = (
    <>
      <p className="min-w-0 flex-1 font-medium">{match.revealTheirs ? t("chat.reveal.ask", { name }) : t("chat.reveal.hint")}</p>
      <button type="button" onClick={onReveal} className="btn-quiet min-h-11 shrink-0 px-4 text-sm">{match.revealTheirs ? t("chat.reveal.agree") : t("chat.reveal")}</button>
    </>
  );
  return (
    <div className="mt-3 rounded-[var(--radius-control)] bg-card px-4 py-2 text-sm">
      <div className="flex items-center gap-3">
        <Icon name="image" size={20} className="shrink-0 text-muted" />
        {body}
      </div>
      {match.revealMine && allow && myId && <Photos match={match} name={name} myId={myId} />}
    </div>
  );
}

function Photos({ match, name, myId }: { match: MatchSummary; name: string; myId: string }) {
  const { t } = useI18n();
  const [mine, setMine] = useState<string | null>(null);
  const [theirs, setTheirs] = useState<string | null>(null);
  const both = match.revealMine && match.revealTheirs;

  useEffect(() => {
    store.photo(myId).then(setMine);
    if (both) store.photo(match.other.id).then(setTheirs);
  }, [myId, both, match.other.id]);

  const you = t("chat.photo.you");
  return (
    <div className="grid grid-cols-2 gap-3 pt-3 pb-2">
      <figure>
        <PhotoBox src={mine} alt={t("chat.photo.alt", { name: you })} />
        <figcaption className="mt-1.5 font-semibold">{you}</figcaption>
        <PhotoButton has={!!mine} onDone={() => store.photo(myId).then(setMine)} className="mt-2 w-full" />
      </figure>
      <figure>
        {both ? <PhotoBox src={theirs} alt={t("chat.photo.alt", { name })} /> : (
          <div className="grid aspect-square place-items-center rounded-xl bg-ground px-3 text-center text-muted">{t("chat.reveal.waiting", { name })}</div>
        )}
        <figcaption className="mt-1.5 truncate font-semibold">{name}</figcaption>
      </figure>
      <p className="col-span-2 text-xs text-muted">{t("chat.photo.note", { name })}</p>
    </div>
  );
}

// Asks the server for three openers based on their public card; the student edits before sending.
function Icebreakers({ card, onPick }: { card: Card; onPick: (s: string) => void }) {
  const { t, lang } = useI18n();
  const [state, setState] = useState<"idle" | "busy" | "error">("idle");
  const [openers, setOpeners] = useState<string[]>([]);
  const [fallback, setFallback] = useState(false);
  const box = useRef<HTMLElement>(null);
  useEffect(() => {
    if (openers.length) box.current?.scrollIntoView({ block: "nearest" });
  }, [openers]);

  async function load() {
    setState("busy");
    // The backend reads their card itself; only the match partner's id goes over.
    try {
      // fallback is set when the backend's AIHelper threw AIServiceException and sent simple openers instead.
      const res = await call<{ openers: string[]; fallback: string | null }>("ai/icebreakers", { lang, userId: card.id });
      setOpeners(res.openers);
      setFallback(!!res.fallback);
      setState("idle");
    } catch {
      setState("error");
    }
  }

  return (
    <section ref={box} aria-labelledby="ice" className="mt-6 rounded-[var(--radius-control)] bg-card p-4 text-sm">
      <div className="flex items-center gap-3">
        <h2 id="ice" className="min-w-0 flex-1 font-semibold">{t("chat.ice.title")}</h2>
        <button type="button" onClick={load} disabled={state === "busy"} aria-live="polite" className="btn-quiet min-h-11 shrink-0 px-4 text-sm">
          {state === "busy" ? t("chat.ice.busy") : openers.length ? t("chat.ice.again") : t("chat.ice.get")}
        </button>
      </div>
      {state === "error" && <p role="alert" className="err">{t("common.error")}</p>}
      {openers.length > 0 && (
        <>
          <ul className="mt-3 grid gap-2">
            {openers.map((o) => (
              <li key={o}>
                <button type="button" onClick={() => onPick(o)} className="min-h-11 w-full rounded-xl border border-edge px-3 py-2.5 text-left text-[0.95rem] hover:border-blue hover:bg-blue-soft">{o}</button>
              </li>
            ))}
          </ul>
          <p className="mt-2 text-xs text-muted">{t(fallback ? "chat.ice.fallback" : "chat.ice.note")}</p>
        </>
      )}
    </section>
  );
}

function ReportSheet({ open, onClose, name, userId, matchId, onDone }: {
  open: boolean; onClose: () => void; name: string; userId: string; matchId: string; onDone: () => void;
}) {
  const { t } = useI18n();
  const [reason, setReason] = useState<ReportReason | null>(null);
  const [details, setDetails] = useState("");
  const [done, setDone] = useState(false);
  const [err, setErr] = useState(false);

  async function report() {
    if (!reason) return setErr(true);
    await store.report(userId, reason, details.trim(), matchId);
    setDone(true);
  }
  async function block() {
    await store.block(userId);
    setDone(true);
  }

  return (
    <Sheet open={open} onClose={done ? onDone : onClose} title={t("report.title", { name })}>
      {done ? (
        <div>
          <p role="status" className="rounded-[var(--radius-control)] bg-green-soft p-4 font-medium text-green">{t("report.done")}</p>
          <button type="button" className="btn-primary mt-4 w-full" onClick={onDone}>{t("common.continue")}</button>
        </div>
      ) : (
        <div>
          <fieldset>
            <legend className="label">{t("report.why")}</legend>
            <div className="grid gap-2">
              {REASONS.map((r) => (
                <label key={r} className={`flex min-h-12 items-center gap-3 rounded-[var(--radius-control)] border px-4 ${reason === r ? "border-blue bg-blue-soft" : "border-edge"}`}>
                  <input type="radio" name="reason" value={r} checked={reason === r} onChange={() => { setReason(r); setErr(false); }} className="h-5 w-5 accent-blue" />
                  {t(`report.${r}`)}
                </label>
              ))}
            </div>
          </fieldset>
          {err && <p role="alert" className="err">{t("report.pick")}</p>}
          <label htmlFor="details" className="label mt-4">{t("report.details")}</label>
          <textarea id="details" rows={2} maxLength={500} className="field py-3" value={details} onChange={(e) => setDetails(e.target.value)} />
          <div className="mt-5 grid grid-cols-2 gap-2">
            <button type="button" className="btn-quiet" onClick={block}>{t("report.block")}</button>
            <button type="button" className="btn-coral" onClick={report}>{t("report.submit")}</button>
          </div>
        </div>
      )}
    </Sheet>
  );
}
