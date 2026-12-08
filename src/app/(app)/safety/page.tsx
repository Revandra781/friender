"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { LangSwitch } from "@/components/lang-switch";
import { PhotoBox, PhotoButton } from "@/components/photo";
import { Icon, ProfileArt, Sheet, Toggle } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { store, type Settings } from "@/lib/store";
import { useMe } from "@/lib/use-me";

export default function Safety() {
  const { t, lang } = useI18n();
  const router = useRouter();
  const { me, reload } = useMe();
  const [blocked, setBlocked] = useState<number | null>(null);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [photo, setPhoto] = useState<string | null>(null);
  const loadPhoto = () => store.myId().then((id) => (id ? store.photo(id) : null)).then(setPhoto);

  useEffect(() => {
    store.blockedCount().then(setBlocked);
    loadPhoto();
  }, []);

  const p = me?.profile;
  if (!p) return null;

  async function set(patch: Partial<Settings>) {
    await store.updateSettings(patch);
    await reload();
  }

  async function setPalette(palette: number) {
    const { nickname, faculty, year, lookingFor, prompt, interests } = p!;
    await store.saveProfile({ nickname, faculty, year, lookingFor, prompt, interests, palette });
    await reload();
  }

  const due = new Date(me.reverifyDue).toLocaleDateString(lang === "ms" ? "ms-MY" : "en-MY", { day: "numeric", month: "long", year: "numeric" });

  return (
    <main className="flex flex-1 flex-col gap-5 px-4 pt-[max(1rem,env(safe-area-inset-top))] pb-6">
      <h1 className="pt-3 text-[2rem] font-extrabold">{t("safety.title")}</h1>

      <section className="panel p-4" aria-labelledby="pic">
        <h2 id="pic" className="font-sans text-base font-semibold tracking-normal">{t("profile.title")}</h2>
        <div className="mt-3 flex items-center gap-4">
          <ProfileArt id={p.id} palette={p.palette} className="h-20 w-20 shrink-0 rounded-[22px]" />
          <div className="min-w-0">
            <p className="truncate font-display text-xl font-bold">{p.nickname}</p>
            <p className="mt-0.5 text-sm text-muted">{t("profile.art.d")}</p>
          </div>
        </div>
        <fieldset className="mt-4">
          <legend className="sr-only">{t("onb.colour")}</legend>
          <div className="grid max-w-[22rem] grid-cols-7 gap-1.5">
            {[0, 1, 2, 3, 4, 5, 6].map((c) => (
              <label key={c} className={`grid aspect-square w-full cursor-pointer place-items-center rounded-full border-2 has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-blue ${p.palette === c ? "border-ink" : "border-transparent"}`} style={{ background: `var(--color-p${c})` }}>
                <input type="radio" name="palette" className="sr-only" checked={p.palette === c} onChange={() => setPalette(c)} aria-label={`${t("onb.colour")} ${c + 1}`} />
                <span className="h-4 w-4 rounded-full" style={{ background: `var(--color-p${c}s)` }} />
              </label>
            ))}
          </div>
        </fieldset>

        <h3 className="mt-6 font-semibold">{t("profile.photo")}</h3>
        <p className="mt-0.5 text-sm text-muted">{t("profile.photo.d")}</p>
        <div className="mt-3 flex items-start gap-4">
          <PhotoBox src={photo} alt={t("chat.photo.alt", { name: p.nickname })} className="!w-24 shrink-0" />
          <div className="flex min-w-0 flex-col items-start gap-1">
            <PhotoButton has={!!photo} onDone={loadPhoto} />
            {photo && <button type="button" className="btn-text text-coral-ink" onClick={async () => { await store.removePhoto(); setPhoto(null); }}>{t("profile.photo.remove")}</button>}
          </div>
        </div>
      </section>

      <section className="panel divide-y divide-line px-4" aria-label={t("safety.title")}>
        <Toggle label={t("safety.unlimited")} desc={t("safety.unlimited.d")} checked={p.unlimitedRange} onChange={(v) => set({ unlimitedRange: v })} />
        <Toggle label={t("safety.approx")} desc={t("safety.approx.d")} checked locked lockedLabel={t("safety.always")} />
        <Toggle label={t("safety.verified")} desc={t("safety.verified.d")} checked locked lockedLabel={t("safety.always")} />
        <Toggle label={t("safety.ownuni")} desc={t("safety.ownuni.d")} checked={p.ownUniOnly} onChange={(v) => set({ ownUniOnly: v })} />
        <Toggle label={t("safety.reveal")} desc={t("safety.reveal.d")} checked={p.allowPhotoReveal} onChange={(v) => set({ allowPhotoReveal: v })} />
        <Toggle label={t("safety.hidefac")} desc={t("safety.hidefac.d")} checked={p.hideFaculty} onChange={(v) => set({ hideFaculty: v })} />
      </section>

      <section className="panel flex gap-3 p-4">
        <span className="grid h-11 w-11 shrink-0 place-items-center rounded-full bg-coral-soft text-coral-ink"><Icon name="flag" size={20} /></span>
        <div>
          <p className="font-semibold">{blocked === 1 ? t("safety.blocked.one") : t("safety.blocked", { n: blocked ?? "–" })}</p>
          <p className="mt-1 text-sm text-muted">{t("safety.reports")}</p>
        </div>
      </section>

      <section className="panel flex items-center justify-between gap-3 p-4">
        <h2 className="font-sans text-base font-semibold tracking-normal">{t("safety.lang")}</h2>
        <LangSwitch />
      </section>

      <section className="panel p-4">
        <h2 className="font-sans text-base font-semibold tracking-normal">{t("safety.account")}</h2>
        <p className="mt-1 text-sm text-muted">{me.email} · {me.university.shortName}</p>
        <p className="mt-2 text-sm text-muted">{t("safety.reverify", { date: due })}</p>
        <div className="mt-3 flex flex-col items-start">
          <Link href="/privacy" className="btn-text">{t("safety.notice")}</Link>
          {me.isAdmin && <Link href="/admin" className="btn-text">{t("safety.admin")}</Link>}
          <button type="button" className="btn-text" onClick={async () => { await store.signOut(); router.replace("/welcome"); }}>{t("safety.signout")}</button>
          <button type="button" className="btn-text text-coral-ink" onClick={() => setConfirmDelete(true)}>{t("safety.delete")}</button>
        </div>
      </section>

      <Sheet open={confirmDelete} onClose={() => setConfirmDelete(false)} title={t("safety.delete")}>
        <p>{t("safety.delete.confirm")}</p>
        {store.mode === "demo" && <p className="mt-2 text-sm text-muted">{t("safety.demo.reset")}</p>}
        <div className="mt-5 grid grid-cols-2 gap-2">
          <button type="button" className="btn-quiet" onClick={() => setConfirmDelete(false)}>{t("common.cancel")}</button>
          <button type="button" className="btn bg-coral-ink text-white hover:brightness-110" onClick={async () => { await store.deleteAccount(); router.replace("/welcome"); }}>
            {t("safety.delete.yes")}
          </button>
        </div>
      </Sheet>
    </main>
  );
}
