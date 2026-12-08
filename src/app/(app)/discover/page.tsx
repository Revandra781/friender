"use client";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { LangSwitch } from "@/components/lang-switch";
import { ProfileCard } from "@/components/profile-card";
import { Icon, Logo, ProfileArt, Sheet, Spinner } from "@/components/ui";
import { aiFellBack, byScore, known, rankCards, type Pick } from "@/lib/ai-rank";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import type { Card, Interest, LookingFor, MatchSummary, University } from "@/lib/types";
import { useMe } from "@/lib/use-me";

const fmtKm = (m: number) => (m < 1000 ? `${m} m` : `${m / 1000} km`);

const LOOKING: LookingFor[] = ["study", "sports", "hackathon", "talk", "explore", "gym", "music"];

export default function Discover() {
  const { t, lang } = useI18n();
  const router = useRouter();
  const { me, reload } = useMe();
  const [radius, setRadius] = useState(2000);
  const [state, setState] = useState("");
  const [uniId, setUniId] = useState("");
  const [interest, setInterest] = useState("");
  const [looking, setLooking] = useState<LookingFor | "">("");
  const [cards, setCards] = useState<Card[] | null>(null);
  const [interests, setInterests] = useState<Map<string, Interest>>(new Map());
  const [unis, setUnis] = useState<University[]>([]);
  const [leaving, setLeaving] = useState<"pass" | "connect" | null>(null);
  const [match, setMatch] = useState<MatchSummary | null>(null);
  const [rateLimited, setRateLimited] = useState(false);
  const [picks, setPicks] = useState<Map<string, Pick>>(new Map());
  const [aiOff, setAiOff] = useState(false);
  const unlimited = !!me?.profile?.unlimitedRange;

  useEffect(() => {
    store.interests().then((list) => setInterests(new Map(list.map((i) => [i.id, i]))));
    store.universities().then(setUnis);
    // Live mode asks for location once; the backend snaps it to the 500 m grid before storing it.
    if (store.mode === "live" && "geolocation" in navigator) {
      navigator.geolocation.getCurrentPosition((p) => store.setLocation(p.coords.latitude, p.coords.longitude).catch(() => {}));
    }
  }, []);

  const profile = me?.profile;
  const load = useCallback(async () => {
    setCards(null);
    const list = await store.discover({ radiusM: radius, unlimited, state: state || undefined, universityId: uniId || undefined,
      interest: interest || undefined, lookingFor: looking || undefined });
    const cached = known(list, lang);
    setPicks(cached);
    setCards([...list].sort(byScore(cached)));
    if (!profile) return;
    // AI scores arrive after the first card is on screen: keep that card, reorder the queue behind it.
    const p = await rankCards(list, lang);
    setAiOff(aiFellBack());
    setPicks((prev) => new Map([...prev, ...p]));
    setCards((c) => c && c.length > 1 ? [c[0], ...c.slice(1).sort(byScore(p))] : c);
  }, [radius, unlimited, state, uniId, interest, looking, profile, lang]);

  useEffect(() => {
    if (!me?.profile) return;
    const id = setTimeout(load, 250); // the slider fires on every step
    return () => clearTimeout(id);
  }, [me?.profile, load]);

  async function setUnlimited(v: boolean) {
    await store.updateSettings({ unlimitedRange: v });
    if (!v) { setState(""); setUniId(""); }
    await reload();
  }

  async function act(action: "pass" | "connect") {
    const card = cards?.[0];
    if (!card || leaving) return;
    setRateLimited(false);
    try {
      setLeaving(action);
      const [m] = await Promise.all([store.swipe(card.id, action), new Promise((r) => setTimeout(r, 220))]);
      setCards((c) => c?.slice(1) ?? null);
      if (m) setMatch(m);
    } catch (e) {
      if ((e as Error).message.includes("rate_limited")) setRateLimited(true);
    } finally {
      setLeaving(null);
    }
  }

  const states = useMemo(() => [...new Set(unis.map((u) => u.state))].sort(), [unis]);
  const card = cards?.[0];

  return (
    <main className="flex flex-1 flex-col px-4 pt-[max(0.75rem,env(safe-area-inset-top))]">
      <header className="flex items-center justify-between py-2">
        <h1 className="sr-only">{t("disc.title")}</h1>
        <Logo size={24} />
        <div className="flex items-center gap-2">
          {me?.university && <span className="rounded-full bg-card px-3 py-1.5 text-sm font-semibold text-muted">{me.university.shortName}</span>}
          <LangSwitch />
        </div>
      </header>

      {profile && <MyPost prompt={profile.prompt} onSaved={reload} />}

      <section aria-label={t("disc.distance")} className="panel mt-2 px-4 py-3">
        <div className="flex items-center justify-between gap-3">
          <label htmlFor="unl" className="flex min-w-0 items-center gap-2 font-semibold">
            <Icon name="globe" size={20} className={unlimited ? "text-blue" : "text-muted"} />
            {t("disc.unlimited")}
          </label>
          <button id="unl" type="button" role="switch" aria-checked={unlimited} aria-describedby="unl-h" onClick={() => setUnlimited(!unlimited)}
            className={`relative h-11 w-[60px] shrink-0 rounded-full transition-colors ${unlimited ? "bg-blue" : "bg-edge"}`}>
            <span className={`absolute top-1.5 left-1.5 h-8 w-8 rounded-full bg-white shadow transition-transform ${unlimited ? "translate-x-4" : ""}`} />
          </button>
        </div>
        <p id="unl-h" className="sr-only">{t("disc.unlimited.hint")}</p>

        {!unlimited ? (
          <div className="mt-2">
            <div className="flex items-baseline justify-between">
              <label htmlFor="radius" className="text-sm font-semibold text-muted">{t("disc.distance")}</label>
              <output htmlFor="radius" className="font-display text-lg font-bold">{t("disc.upto", { km: fmtKm(radius) })}</output>
            </div>
            <input id="radius" type="range" min={500} max={5000} step={500} value={radius} onChange={(e) => setRadius(+e.target.value)}
              className="h-11 w-full accent-blue" aria-valuetext={fmtKm(radius)} />
          </div>
        ) : (
          <div className="mt-2">
            <p className="font-display text-lg font-bold">{t("disc.all")}</p>
            <p className="text-sm text-muted">{t("disc.unlimited.hint")}</p>
            <div className="mt-3 grid grid-cols-2 gap-2">
              <div>
                <label htmlFor="st" className="label text-xs text-muted">{t("disc.state")}</label>
                <select id="st" className="field min-h-11 px-3 text-sm" value={state} onChange={(e) => { setState(e.target.value); setUniId(""); }}>
                  <option value="">{t("disc.any")}</option>
                  {states.map((s) => <option key={s}>{s}</option>)}
                </select>
              </div>
              <div>
                <label htmlFor="un" className="label text-xs text-muted">{t("disc.uni")}</label>
                <select id="un" className="field min-h-11 px-3 text-sm" value={uniId} onChange={(e) => setUniId(e.target.value)}>
                  <option value="">{t("disc.any")}</option>
                  {unis.filter((u) => !state || u.state === state).map((u) => <option key={u.id} value={u.id}>{u.shortName}</option>)}
                </select>
              </div>
            </div>
          </div>
        )}
      </section>
      <section aria-label={t("disc.search")} className="panel mt-2 grid grid-cols-2 gap-2 px-4 py-3">
        <div>
          <label htmlFor="f-int" className="label text-xs text-muted">{t("disc.search.interest")}</label>
          <select id="f-int" className="field min-h-11 px-3 text-sm" value={interest} onChange={(e) => setInterest(e.target.value)}>
            <option value="">{t("disc.any")}</option>
            {[...interests.values()].sort((a, b) => a[lang].localeCompare(b[lang])).map((i) => <option key={i.id} value={i.id}>{i[lang]}</option>)}
          </select>
        </div>
        <div>
          <label htmlFor="f-lf" className="label text-xs text-muted">{t("disc.search.looking")}</label>
          <select id="f-lf" className="field min-h-11 px-3 text-sm" value={looking} onChange={(e) => setLooking(e.target.value as LookingFor | "")}>
            <option value="">{t("disc.any")}</option>
            {LOOKING.map((l) => <option key={l} value={l}>{t(`lf.${l}`)}</option>)}
          </select>
        </div>
      </section>
      {aiOff && <p role="status" className="mt-2 px-1 text-xs text-muted">{t("disc.ai.fallback")}</p>}

      {store.mode === "demo" && <p className="mt-3 px-1 text-xs text-muted">{t("common.demo")}</p>}

      <section aria-live="polite" className="mt-3 flex flex-1 flex-col">
        {cards === null ? (
          <Spinner label={t("disc.loading")} />
        ) : card ? (
          <>
            <div className={`transition-[transform,opacity] duration-200 ease-out ${leaving === "pass" ? "-translate-x-8 -rotate-2 opacity-0" : leaving === "connect" ? "translate-x-8 rotate-2 opacity-0" : ""}`}>
              <ProfileCard key={card.id} card={card} interests={interests} reason={picks.get(card.id)?.reason} />
            </div>
            {cards.length > 1 && <p className="mt-2 text-center text-xs font-medium text-muted">{t("disc.left", { n: cards.length - 1 })}</p>}
            {rateLimited && <p role="alert" className="mt-3 rounded-[var(--radius-control)] bg-coral-soft p-3 text-sm font-medium text-coral-ink">{t("disc.rate")}</p>}
            <div className="sticky bottom-[calc(4.5rem+env(safe-area-inset-bottom))] mt-auto grid grid-cols-2 gap-3 bg-ground py-3">
              <button type="button" onClick={() => act("pass")} disabled={!!leaving} className="btn-quiet min-h-14 text-lg">
                <Icon name="x" /> {t("card.pass")}
              </button>
              <button type="button" onClick={() => act("connect")} disabled={!!leaving} className="btn-primary min-h-14 text-lg">
                <Icon name="check" /> {t("card.connect")}
              </button>
            </div>
          </>
        ) : (
          <Empty unlimited={unlimited} radius={radius} filtered={!!(state || uniId || interest || looking)}
            onWiden={() => setRadius(5000)} onUnlimited={() => setUnlimited(true)}
            onClear={() => { setState(""); setUniId(""); setInterest(""); setLooking(""); }} />
        )}
      </section>

      <Sheet open={!!match} onClose={() => setMatch(null)} title={t("match.title")}>
        {match && (
          <div className="text-center">
            <div className="mx-auto flex w-fit items-center" aria-hidden="true">
              <ProfileArt id={me!.profile!.id} palette={me!.profile!.palette} className="h-24 w-24 rounded-full ring-4 ring-white" />
              <ProfileArt id={match.other.id} palette={match.other.palette} className="-ml-6 h-24 w-24 rounded-full ring-4 ring-white" />
            </div>
            <p className="mt-4 text-lg">{t("match.body", { name: match.other.nickname })}</p>
            <div className="mt-6 grid gap-2">
              <button type="button" className="btn-coral text-lg" onClick={() => router.push(`/chat/${match.id}`)}>{t("match.sayhi")}</button>
              <button type="button" className="btn-quiet" onClick={() => setMatch(null)}>{t("match.later")}</button>
            </div>
          </div>
        )}
      </Sheet>
    </main>
  );
}

function Empty({ unlimited, radius, filtered, onWiden, onUnlimited, onClear }: {
  unlimited: boolean; radius: number; filtered: boolean; onWiden: () => void; onUnlimited: () => void; onClear: () => void;
}) {
  const { t } = useI18n();
  return (
    <div className="flex flex-1 flex-col items-center justify-center px-4 py-10 text-center">
      <svg viewBox="0 0 120 80" className="h-20 w-32" aria-hidden="true">
        <circle cx="45" cy="40" r="28" fill="none" stroke="var(--color-blue)" strokeWidth="5" strokeDasharray="6 8" />
        <circle cx="75" cy="40" r="28" fill="none" stroke="var(--color-coral)" strokeWidth="5" />
      </svg>
      {unlimited ? (
        <>
          <h2 className="mt-5 text-2xl font-bold">{t("disc.empty.all")}</h2>
          <p className="mt-2 max-w-xs text-muted">{t("disc.empty.allbody")}</p>
          {filtered && <button type="button" onClick={onClear} className="btn-quiet mt-6">{t("disc.clear")}</button>}
        </>
      ) : (
        <>
          <h2 className="mt-5 text-2xl font-bold">{t("disc.empty.title", { km: fmtKm(radius) })}</h2>
          <p className="mt-2 max-w-xs text-muted">{t("disc.empty.body")}</p>
          <div className="mt-6 grid w-full max-w-xs gap-2">
            {radius < 5000 && <button type="button" onClick={onWiden} className="btn-quiet">{t("disc.empty.widen")}</button>}
            <button type="button" onClick={onUnlimited} className="btn-primary"><Icon name="globe" size={20} />{t("disc.empty.unlimited")}</button>
            {filtered && <button type="button" onClick={onClear} className="btn-quiet">{t("disc.clear")}</button>}
          </div>
        </>
      )}
    </div>
  );
}

/** The student's own short post: the prompt other students read on their card. */
function MyPost({ prompt, onSaved }: { prompt: string; onSaved: () => void }) {
  const { t } = useI18n();
  const { me } = useMe();
  const [open, setOpen] = useState(false);
  const [text, setText] = useState(prompt);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function start() {
    setText(prompt);
    setError(null);
    setOpen(true);
  }

  async function save(e: React.FormEvent) {
    e.preventDefault();
    const p = me?.profile;
    if (!p) return;
    if (text.trim().length < 10) return setError(t("onb.err.prompt"));
    setBusy(true);
    try {
      // The backend saves the whole profile, so the other fields go back unchanged.
      await store.saveProfile({ nickname: p.nickname, faculty: p.faculty, year: p.year, lookingFor: p.lookingFor, prompt: text.trim(), interests: p.interests, palette: p.palette });
      setOpen(false);
      onSaved();
    } catch {
      setError(t("common.error"));
    } finally {
      setBusy(false);
    }
  }

  return (
    <section aria-labelledby="mypost" className="panel mt-2 flex items-center gap-3 px-4 py-3">
      <div className="min-w-0 flex-1">
        <h2 id="mypost" className="text-xs font-semibold text-muted">{t("disc.post.title")}</h2>
        <p className="line-clamp-2 text-sm">{prompt}</p>
      </div>
      <button type="button" onClick={start} className="btn-quiet min-h-11 shrink-0 px-4 text-sm">
        <Icon name="pen" size={18} />{t("disc.post.edit")}
      </button>
      <Sheet open={open} onClose={() => setOpen(false)} title={t("disc.post.sheet")}>
        <form onSubmit={save} noValidate>
          <label htmlFor="post" className="label">{t("disc.post.label")}</label>
          <textarea id="post" rows={4} maxLength={200} className="field py-3" placeholder={t("disc.post.placeholder")} value={text}
            onChange={(e) => setText(e.target.value)} aria-invalid={!!error} aria-describedby="post-h" />
          <p id="post-h" className={error ? "err" : "hint"} role={error ? "alert" : undefined}>{error ?? t("onb.prompt.hint", { n: text.length })}</p>
          <button type="submit" disabled={busy} className="btn-primary mt-4 min-h-12 w-full">{busy ? t("disc.post.saving") : t("disc.post.save")}</button>
        </form>
      </Sheet>
    </section>
  );
}
