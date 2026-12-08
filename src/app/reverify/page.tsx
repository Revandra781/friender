"use client";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { CodeStep } from "@/components/code-step";
import { LangSwitch } from "@/components/lang-switch";
import { Icon, Logo, Spinner } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import { useMe } from "@/lib/use-me";

// Yearly student check: same email, new code. The DB refuses every other action until it passes.
export default function Reverify() {
  const { t } = useI18n();
  const router = useRouter();
  const { me } = useMe("any");
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState(false);

  useEffect(() => {
    if (me === null) router.replace("/welcome");
  }, [me, router]);
  if (!me) return <Spinner label="" />;

  async function send() {
    setBusy(true);
    setErr(false);
    try {
      await store.sendCode(me!.email);
      setSent(true);
    } catch {
      setErr(true);
    } finally {
      setBusy(false);
    }
  }

  async function signOut() {
    await store.signOut();
    router.replace("/welcome");
  }

  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col px-5 pt-[max(1rem,env(safe-area-inset-top))] pb-[max(1.5rem,env(safe-area-inset-bottom))]">
      <header className="flex items-center justify-between py-2">
        <Logo size={24} />
        <LangSwitch />
      </header>
      <div className="mt-8 flex flex-1 flex-col">
        {sent ? (
          <CodeStep email={me.email} onDone={() => router.replace("/discover")} />
        ) : (
          <>
            <span className="grid h-14 w-14 place-items-center rounded-2xl bg-blue-soft text-blue"><Icon name="mail" size={28} /></span>
            <h1 className="mt-5 text-[2rem] font-extrabold">{t("reverify.title")}</h1>
            <p className="mt-3 text-muted">{t("reverify.body", { email: me.email })}</p>
            {err && <p role="alert" className="err">{t("common.error")}</p>}
            <div className="mt-auto grid gap-2 pt-8">
              <button type="button" onClick={send} className="btn-primary w-full text-lg" disabled={busy}>{t("reverify.send")}</button>
              <button type="button" onClick={signOut} className="btn-text">{t("safety.signout")}</button>
            </div>
          </>
        )}
      </div>
    </main>
  );
}
