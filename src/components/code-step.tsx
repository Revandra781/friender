"use client";
import { useState } from "react";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import { DEMO_CODE } from "@/lib/store/java";

export const CONSENT_VERSION = "2026-12";

export function CodeStep({ email, onBack, onDone }: { email: string; onBack?: () => void; onDone: () => void }) {
  const { t } = useI18n();
  const [code, setCode] = useState("");
  const [err, setErr] = useState(false);
  const [busy, setBusy] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    const ok = await store.verifyCode(email, code, CONSENT_VERSION);
    setBusy(false);
    if (ok) onDone();
    else setErr(true);
  }

  return (
    <form onSubmit={submit} className="flex flex-1 flex-col">
      <h1 className="text-[2rem] font-extrabold">{t("signup.code.title")}</h1>
      <p className="mt-3 text-muted">{t("signup.code.body", { email })}</p>
      <div className="mt-6">
        <label htmlFor="code" className="label">{t("signup.code.label")}</label>
        <input id="code" className="field text-center font-display text-2xl tracking-[0.4em]" inputMode="numeric" autoComplete="one-time-code"
          maxLength={6} value={code} onChange={(e) => { setCode(e.target.value.replace(/\D/g, "")); setErr(false); }}
          aria-invalid={err} aria-describedby={err ? "code-err" : undefined} />
        {err && <p id="code-err" role="alert" className="err">{t("signup.code.wrong")}</p>}
        {store.mode === "demo" && <p className="hint">{t("signup.code.demo", { code: DEMO_CODE })}</p>}
      </div>
      {onBack && <button type="button" onClick={onBack} className="btn-text mt-3 self-start">{t("signup.code.other")}</button>}
      <div className="mt-auto pt-8">
        <button type="submit" className="btn-primary w-full text-lg" disabled={code.length !== 6 || busy}>{t("signup.code.verify")}</button>
      </div>
    </form>
  );
}
