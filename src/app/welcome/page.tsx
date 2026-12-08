"use client";
import Link from "next/link";
import { LangSwitch } from "@/components/lang-switch";
import { Icon, Logo, ProfileArt } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";

// Three seed cards, shown small, so the first screen is the product itself. Static copy: no backend call before sign-in.
const PREVIEW = [
  { id: "s03", name: "Brave Hornbill", uni: "UKM", km: 1.5, tags: [{ en: "Badminton", ms: "Badminton" }, { en: "Mamak sessions", ms: "Lepak mamak" }], palette: 3 },
  { id: "s01", name: "Quiet Comet", uni: "UM", km: 0, tags: [{ en: "Coding", ms: "Pengaturcaraan" }, { en: "Board games", ms: "Permainan papan" }], palette: 1 },
  { id: "s22", name: "Gentle Comet", uni: "USM", km: null, tags: [{ en: "Cooking", ms: "Memasak" }, { en: "Café hopping", ms: "Lepak kafe" }], palette: 2 },
] as const;

export default function Welcome() {
  const { t, lang } = useI18n();
  return (
    <main className="mx-auto flex min-h-dvh max-w-5xl flex-col px-5 pt-[max(1rem,env(safe-area-inset-top))] sm:pb-10 lg:px-10">
      <header className="flex items-center justify-between py-2">
        <Logo />
        <LangSwitch />
      </header>

      <div className="flex flex-1 flex-col gap-8 py-4 lg:grid lg:grid-cols-[1fr_400px] lg:items-center lg:gap-16">
        <section className="order-2 lg:order-1">
          <h1 className="text-[2.15rem] font-extrabold sm:text-5xl lg:text-6xl">{t("welcome.title")}</h1>
          <p className="mt-4 max-w-md text-lg text-muted">{t("welcome.body")}</p>
          <ul className="mt-6 space-y-3">
            {(["welcome.fact1", "welcome.fact2", "welcome.fact3"] as const).map((k, i) => (
              <li key={k} className="flex items-center gap-3 font-medium">
                <span className={`grid h-9 w-9 shrink-0 place-items-center rounded-full ${["bg-green-soft text-green", "bg-coral-soft text-coral-ink", "bg-blue-soft text-blue"][i]}`}>
                  <Icon name={(["shield", "lock", "pin"] as const)[i]} size={18} />
                </span>
                {t(k)}
              </li>
            ))}
          </ul>
          <div className="sticky bottom-0 -mx-5 mt-8 flex flex-col gap-1 bg-ground px-5 pt-3 pb-[max(0.75rem,env(safe-area-inset-bottom))] sm:static sm:mx-0 sm:flex-row sm:items-center sm:gap-3 sm:bg-transparent sm:p-0">
            <Link href="/signup" className="btn-primary w-full text-lg sm:w-auto">
              <Icon name="mail" size={20} />
              {t("welcome.cta")}
            </Link>
            <Link href="/privacy" className="btn-text justify-center">{t("welcome.privacy")}</Link>
          </div>
          {store.mode === "demo" && <p className="mt-5 text-sm text-muted">{t("common.demo")}</p>}
        </section>

        <div className="order-1 lg:order-2" aria-hidden="true">
          <div className="relative mx-auto h-[200px] max-w-sm sm:h-[260px] lg:h-[420px]">
            {PREVIEW.map((p, i) => (
              <div key={p.id}
                className="panel absolute inset-x-0 flex items-center gap-3 p-3 pr-4"
                style={{ top: `${i * 31}%`, marginLeft: `${[0, 8, 4][i]}%`, marginRight: `${[8, 0, 12][i]}%`, zIndex: 3 - i }}>
                <ProfileArt id={p.id} palette={p.palette} className="h-14 w-14 shrink-0 rounded-2xl" />
                <div className="min-w-0">
                  <p className="truncate font-display text-lg font-bold">{p.name}</p>
                  <p className="text-sm text-muted">{p.uni} · {p.km === null ? "Penang" : p.km ? t("card.km", { km: p.km }) : t("card.under500")}</p>
                </div>
                <div className="ml-auto hidden flex-col items-end gap-1 min-[400px]:flex">
                  {p.tags.map((tag) => (
                    <span key={tag.en} className="rounded-full bg-blue px-2.5 py-0.5 text-xs font-semibold whitespace-nowrap text-white">{tag[lang]}</span>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </main>
  );
}
