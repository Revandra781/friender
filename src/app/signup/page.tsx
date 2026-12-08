"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { CodeStep } from "@/components/code-step";
import { LangSwitch } from "@/components/lang-switch";
import { Icon, Logo } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import type { University } from "@/lib/types";

type Step = "email" | "notfound" | "code" | "id";

// Format check only, so the hint can appear while typing; the backend decides which domains are allowed.
const emailDomain = (e: string) => /^[^\s@]+@([a-z0-9.-]+\.[a-z]{2,})$/i.exec(e.trim())?.[1].toLowerCase() ?? null;

export default function Signup() {
  const { t } = useI18n();
  const router = useRouter();
  const [step, setStep] = useState<Step>("email");
  const [email, setEmail] = useState("");

  useEffect(() => {
    const q = new URLSearchParams(location.search).get("step");
    store.me().then((me) => {
      if (me?.idVerified) router.replace(me.profile ? "/discover" : "/onboarding");
      // Resume a half-finished sign-up.
      else if (me || q === "id" || q === "id-done") setStep("id");
    });
    if (q !== "id-done") return;
    // Back from the provider: the decision arrives by webhook, usually within a minute.
    const poll = setInterval(async () => {
      if ((await store.me())?.idVerified) router.replace("/onboarding");
    }, 3000);
    return () => clearInterval(poll);
  }, [router]);

  const n = step === "id" ? 2 : 1;
  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col px-5 pt-[max(1rem,env(safe-area-inset-top))] pb-[max(1.5rem,env(safe-area-inset-bottom))]">
      <header className="flex items-center justify-between py-2">
        {step === "email" ? (
          <Link href="/welcome" className="-ml-2 grid h-11 w-11 place-items-center rounded-full hover:bg-card" aria-label={t("common.back")}><Icon name="back" /></Link>
        ) : step === "code" || step === "notfound" ? (
          <button type="button" onClick={() => setStep("email")} className="-ml-2 grid h-11 w-11 place-items-center rounded-full hover:bg-card" aria-label={t("common.back")}><Icon name="back" /></button>
        ) : <Logo size={24} />}
        <LangSwitch />
      </header>
      <p className="mt-4 text-sm font-semibold text-muted">{t("signup.step", { n })}</p>
      <div className="mt-2 mb-8 flex gap-1.5" aria-hidden="true">
        {[1, 2, 3].map((i) => <span key={i} className={`h-1.5 flex-1 rounded-full ${i <= n ? "bg-blue" : "bg-line"}`} />)}
      </div>

      {step === "email" && <EmailStep email={email} setEmail={setEmail} onSent={() => setStep("code")} onUnknown={() => setStep("notfound")} />}
      {step === "notfound" && <NotFound email={email} />}
      {step === "code" && <CodeStep email={email} onBack={() => setStep("email")} onDone={() => setStep("id")} />}
      {step === "id" && <IdStep onDone={() => router.push("/onboarding")} />}
    </main>
  );
}

function EmailStep({ email, setEmail, onSent, onUnknown }: { email: string; setEmail: (v: string) => void; onSent: () => void; onUnknown: () => void }) {
  const { t } = useI18n();
  const [uni, setUni] = useState<University | null>(null);
  const [consent, setConsent] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const d = emailDomain(email);
    if (!d) return;
    const id = setTimeout(() => store.matchUniversity(email).then(setUni), 300);
    return () => clearTimeout(id);
  }, [email]);
  const shownUni = emailDomain(email) ? uni : null;

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setErr(null);
    if (!emailDomain(email)) return setErr(t("signup.email.invalid"));
    const match = await store.matchUniversity(email);
    if (!match) return onUnknown();
    if (!consent) return setErr(t("signup.consent.needed"));
    setBusy(true);
    try {
      await store.sendCode(email);
      onSent();
    } catch {
      setErr(t("common.error"));
    } finally {
      setBusy(false);
    }
  }

  const [before, after] = t("signup.consent").split("{link}");
  return (
    <form onSubmit={submit} noValidate className="flex flex-1 flex-col">
      <h1 className="text-[2rem] font-extrabold">{t("signup.email.title")}</h1>
      <div className="mt-6">
        <label htmlFor="email" className="label">{t("signup.email.label")}</label>
        <input id="email" type="email" inputMode="email" autoComplete="email" autoCapitalize="none" spellCheck={false}
          className="field" placeholder="name@student.uni.edu.my" value={email} onChange={(e) => setEmail(e.target.value)}
          aria-describedby="email-hint" />
        {shownUni ? (
          <p id="email-hint" className="mt-2 inline-flex items-center gap-1.5 rounded-full bg-green-soft px-3 py-1 text-sm font-semibold text-green">
            <Icon name="check" size={16} />{t("signup.email.found", { uni: shownUni.shortName })}
          </p>
        ) : <p id="email-hint" className="hint">{t("signup.email.hint")}</p>}
      </div>

      <label className="mt-6 flex cursor-pointer items-start gap-3 rounded-[var(--radius-control)] bg-card p-4">
        <input type="checkbox" checked={consent} onChange={(e) => setConsent(e.target.checked)} className="mt-0.5 h-6 w-6 shrink-0 accent-blue" />
        <span className="text-[0.95rem]">
          {before}<Link href="/privacy" target="_blank" className="font-semibold text-blue underline underline-offset-2">{t("signup.consent.link")}</Link>{after}
        </span>
      </label>
      {err && <p role="alert" className="err">{err}</p>}

      <div className="mt-auto pt-8">
        <button type="submit" className="btn-primary w-full text-lg" disabled={busy}>{t("signup.send")}</button>
      </div>
    </form>
  );
}

function NotFound({ email }: { email: string }) {
  const { t } = useI18n();
  const [name, setName] = useState("");
  const [domain, setDomain] = useState(emailDomain(email) ?? "");
  const [sent, setSent] = useState(false);
  const [err, setErr] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (name.trim().length < 3 || !emailDomain(`x@${domain.trim()}`)) return setErr(true);
    await store.requestUniversity(name.trim(), domain.trim());
    setSent(true);
  }

  return (
    <div className="flex flex-1 flex-col">
      <span className="grid h-14 w-14 place-items-center rounded-2xl bg-coral-soft text-coral-ink"><Icon name="flag" size={26} /></span>
      <h1 className="mt-5 text-[2rem] font-extrabold">{t("signup.notfound.title")}</h1>
      <p className="mt-3 text-muted">{t("signup.notfound.body")}</p>
      {sent ? (
        <p role="status" className="mt-8 rounded-[var(--radius-control)] bg-green-soft p-4 font-medium text-green">{t("signup.notfound.sent", { domain })}</p>
      ) : (
        <form onSubmit={submit} noValidate className="mt-8 flex flex-1 flex-col gap-5">
          <div>
            <label htmlFor="uni" className="label">{t("signup.notfound.name")}</label>
            <input id="uni" className="field" value={name} onChange={(e) => setName(e.target.value)} placeholder="Universiti ..." />
          </div>
          <div>
            <label htmlFor="domain" className="label">{t("signup.notfound.domain")}</label>
            <input id="domain" className="field" value={domain} onChange={(e) => setDomain(e.target.value)} autoCapitalize="none" spellCheck={false} placeholder="student.uni.edu.my" />
          </div>
          {err && <p role="alert" className="err">{t("common.error")}</p>}
          <button type="submit" className="btn-primary mt-auto w-full text-lg">{t("signup.notfound.send")}</button>
        </form>
      )}
    </div>
  );
}

function IdStep({ onDone }: { onDone: () => void }) {
  const { t } = useI18n();
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState(false);

  async function start() {
    setBusy(true);
    setErr(false);
    try {
      const url = await store.startIdVerification();
      if (url) location.href = url;
      else onDone();
    } catch {
      setErr(true);
      setBusy(false);
    }
  }

  const points: [Parameters<typeof Icon>[0]["name"], "signup.id.keep" | "signup.id.never" | "signup.id.once"][] = [
    ["lock", "signup.id.keep"], ["shield", "signup.id.never"], ["check", "signup.id.once"],
  ];
  return (
    <div className="flex flex-1 flex-col">
      <span className="grid h-14 w-14 place-items-center rounded-2xl bg-blue-soft text-blue"><Icon name="card" size={28} /></span>
      <h1 className="mt-5 text-[2rem] font-extrabold">{t("signup.id.title")}</h1>
      <p className="mt-3 text-muted">{t("signup.id.body")}</p>
      <ul className="panel mt-6 divide-y divide-line px-4">
        {points.map(([icon, k]) => (
          <li key={k} className="flex gap-3 py-4 text-[0.95rem]">
            <Icon name={icon} size={20} className="mt-0.5 shrink-0 text-green" />{t(k)}
          </li>
        ))}
      </ul>
      {err && <p role="alert" className="err">{t("signup.id.unavailable")}</p>}
      <div className="mt-auto pt-8">
        {store.mode === "demo" && <p className="mb-3 text-center text-sm text-muted">{t("signup.id.demo")}</p>}
        <button type="button" onClick={start} className="btn-primary w-full text-lg" disabled={busy} aria-live="polite">
          {busy ? t("signup.id.working") : t("signup.id.start")}
        </button>
      </div>
    </div>
  );
}
