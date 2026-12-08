"use client";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { LangSwitch } from "@/components/lang-switch";
import { Chip, Icon, Logo, ProfileArt } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import type { Interest, LookingFor } from "@/lib/types";
import { useMe } from "@/lib/use-me";

const LOOKING: LookingFor[] = ["study", "sports", "hackathon", "talk", "explore", "gym", "music"];

export default function Onboarding() {
  const { t, lang } = useI18n();
  const router = useRouter();
  const { me } = useMe("any");
  const [all, setAll] = useState<Interest[]>([]);
  const [step, setStep] = useState<"interests" | "about">("interests");
  const [picked, setPicked] = useState<string[]>([]);
  const [nickname, setNickname] = useState("");
  const [faculty, setFaculty] = useState("");
  const [year, setYear] = useState(1);
  const [looking, setLooking] = useState<LookingFor[]>([]);
  const [prompt, setPrompt] = useState("");
  const [palette, setPalette] = useState(1);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    store.interests().then(setAll);
    store.randomNickname().then(setNickname);
  }, []);
  useEffect(() => {
    if (me === null) router.replace("/welcome");
    else if (me && !me.idVerified) router.replace("/signup?step=id");
  }, [me, router]);

  const toggle = <T,>(list: T[], v: T) => (list.includes(v) ? list.filter((x) => x !== v) : [...list, v]);

  async function save(e: React.FormEvent) {
    e.preventDefault();
    const errs: Record<string, string> = {};
    if (nickname.trim().length < 3 || nickname.trim().length > 30) errs.nickname = t("onb.err.nickname");
    if (faculty.trim().length < 2) errs.faculty = t("onb.err.faculty");
    if (!looking.length) errs.looking = t("onb.err.looking");
    if (prompt.trim().length < 10) errs.prompt = t("onb.err.prompt");
    setErrors(errs);
    if (Object.keys(errs).length) {
      document.getElementById(Object.keys(errs)[0])?.focus();
      return;
    }
    setBusy(true);
    await store.saveProfile({ nickname: nickname.trim(), faculty: faculty.trim(), year, lookingFor: looking, prompt: prompt.trim(), interests: picked, palette });
    router.replace("/discover");
  }

  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col px-5 pt-[max(1rem,env(safe-area-inset-top))]">
      <header className="flex items-center justify-between py-2">
        {step === "about" ? (
          <button type="button" onClick={() => setStep("interests")} className="-ml-2 grid h-11 w-11 place-items-center rounded-full hover:bg-card" aria-label={t("common.back")}><Icon name="back" /></button>
        ) : <Logo size={24} />}
        <LangSwitch />
      </header>
      <p className="mt-4 text-sm font-semibold text-muted">{t("signup.step", { n: 3 })}</p>
      <div className="mt-2 mb-8 flex gap-1.5" aria-hidden="true">{[1, 2, 3].map((i) => <span key={i} className="h-1.5 flex-1 rounded-full bg-blue" />)}</div>

      {step === "interests" ? (
        <section className="flex flex-1 flex-col">
          <h1 className="text-[2rem] font-extrabold">{t("onb.interests.title")}</h1>
          <p className="mt-3 text-muted">{t("onb.interests.body")}</p>
          <div className="mt-6 flex flex-wrap gap-2" role="group" aria-label={t("onb.interests.title")}>
            {all.map((i) => (
              <Chip key={i.id} selected={picked.includes(i.id)} onClick={() => setPicked((p) => toggle(p, i.id))}>{i[lang]}</Chip>
            ))}
          </div>
          <div className="sticky bottom-0 mt-auto -mx-5 bg-ground/95 px-5 pt-4 pb-[max(1.25rem,env(safe-area-inset-bottom))] backdrop-blur">
            <button type="button" className="btn-primary w-full text-lg" disabled={picked.length < 3} onClick={() => { setStep("about"); scrollTo(0, 0); }}>
              {t("common.continue")} <span className="font-medium opacity-80">· {t("onb.interests.count", { n: picked.length })}</span>
            </button>
          </div>
        </section>
      ) : (
        <form onSubmit={save} noValidate className="flex flex-1 flex-col gap-6">
          <div>
            <h1 className="text-[2rem] font-extrabold">{t("onb.about.title")}</h1>
            <p className="mt-3 text-muted">{t("onb.about.body")}</p>
          </div>

          <div className="flex items-end gap-3">
            <ProfileArt id={nickname || "x"} palette={palette} className="h-12 w-12 shrink-0 rounded-[14px]" />
            <div className="min-w-0 flex-1">
              <label htmlFor="nickname" className="label">{t("onb.nickname")}</label>
              <div className="flex gap-2">
                <input id="nickname" className="field" value={nickname} maxLength={30} onChange={(e) => setNickname(e.target.value)} aria-describedby="nickname-h" aria-invalid={!!errors.nickname} />
                <button type="button" onClick={() => store.randomNickname().then(setNickname)} className="btn-quiet shrink-0 px-3" aria-label={t("onb.shuffle")}><Icon name="shuffle" size={20} /></button>
              </div>
            </div>
          </div>
          <p id="nickname-h" className={errors.nickname ? "err -mt-4" : "hint -mt-4"}>{errors.nickname ?? t("onb.nickname.hint")}</p>

          <fieldset>
            <legend className="label">{t("onb.colour")}</legend>
            <div className="grid max-w-[22rem] grid-cols-7 gap-1.5">
              {[0, 1, 2, 3, 4, 5, 6].map((p) => (
                <label key={p} className={`grid aspect-square w-full place-items-center rounded-full border-2 ${palette === p ? "border-ink" : "border-transparent"}`} style={{ background: `var(--color-p${p})` }}>
                  <input type="radio" name="palette" className="sr-only" checked={palette === p} onChange={() => setPalette(p)} aria-label={`${t("onb.colour")} ${p + 1}`} />
                  <span className="h-4 w-4 rounded-full" style={{ background: `var(--color-p${p}s)` }} />
                </label>
              ))}
            </div>
          </fieldset>

          <div className="grid grid-cols-[1fr_6.5rem] gap-3">
            <div>
              <label htmlFor="faculty" className="label">{t("onb.faculty")}</label>
              <input id="faculty" className="field" value={faculty} maxLength={80} onChange={(e) => setFaculty(e.target.value)} aria-invalid={!!errors.faculty} aria-describedby={errors.faculty ? "faculty-e" : undefined} />
            </div>
            <div>
              <label htmlFor="year" className="label">{t("onb.year")}</label>
              <select id="year" className="field" value={year} onChange={(e) => setYear(+e.target.value)}>
                {[1, 2, 3, 4, 5, 6, 7].map((y) => <option key={y} value={y}>{y}</option>)}
              </select>
            </div>
          </div>
          {errors.faculty && <p id="faculty-e" className="err -mt-4">{errors.faculty}</p>}

          <fieldset id="looking" tabIndex={-1}>
            <legend className="label">{t("onb.looking")}</legend>
            <p className="-mt-1 mb-2 text-sm text-muted">{t("onb.looking.hint")}</p>
            <div className="flex flex-wrap gap-2">
              {LOOKING.map((l) => <Chip key={l} selected={looking.includes(l)} onClick={() => setLooking((x) => toggle(x, l))}>{t(`lf.${l}`)}</Chip>)}
            </div>
            {errors.looking && <p className="err">{errors.looking}</p>}
          </fieldset>

          <div>
            <label htmlFor="prompt" className="label">{t("onb.prompt")}</label>
            <textarea id="prompt" rows={3} maxLength={200} className="field py-3" placeholder={t("onb.prompt.placeholder")} value={prompt}
              onChange={(e) => setPrompt(e.target.value)} aria-invalid={!!errors.prompt} aria-describedby="prompt-h" />
            <p id="prompt-h" className={errors.prompt ? "err" : "hint"}>{errors.prompt ?? t("onb.prompt.hint", { n: prompt.length })}</p>
          </div>

          <div className="sticky bottom-0 mt-auto -mx-5 bg-ground/95 px-5 pt-4 pb-[max(1.25rem,env(safe-area-inset-bottom))] backdrop-blur">
            <button type="submit" className="btn-primary w-full text-lg" disabled={busy}>{t("onb.save")}</button>
          </div>
        </form>
      )}
    </main>
  );
}
