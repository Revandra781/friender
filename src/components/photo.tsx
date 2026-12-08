"use client";
import { useState } from "react";
import { useI18n } from "@/lib/i18n";
import { store } from "@/lib/store";
import { Icon } from "./ui";

// Re-encode to a small JPEG: drops EXIF (phone GPS included) and keeps uploads light.
async function toJpeg(file: File): Promise<Blob> {
  const img = await createImageBitmap(file);
  const scale = Math.min(1, 720 / Math.max(img.width, img.height));
  const c = document.createElement("canvas");
  c.width = Math.round(img.width * scale);
  c.height = Math.round(img.height * scale);
  c.getContext("2d")!.drawImage(img, 0, 0, c.width, c.height);
  return new Promise((ok, fail) => c.toBlob((b) => (b ? ok(b) : fail(new Error("encode"))), "image/jpeg", 0.85));
}

export function PhotoBox({ src, alt, className = "" }: { src: string | null; alt: string; className?: string }) {
  const { t } = useI18n();
  if (!src) {
    return (
      <div className={`grid aspect-square place-content-center justify-items-center gap-1 rounded-xl bg-ground text-xs text-muted ${className}`}>
        <Icon name="image" size={28} />{t("chat.photo.none")}
      </div>
    );
  }
  // eslint-disable-next-line @next/next/no-img-element -- signed or data URL, nothing for the image optimizer to do
  return <img src={src} alt={alt} className={`aspect-square w-full rounded-xl object-cover ${className}`} />;
}

/** File picker styled as a button. Uploads your reveal photo, then calls onDone. */
export function PhotoButton({ has, onDone, className = "" }: { has: boolean; onDone: () => void; className?: string }) {
  const { t } = useI18n();
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState(false);

  async function pick(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    setBusy(true);
    setErr(false);
    try {
      await store.uploadPhoto(await toJpeg(file));
      onDone();
    } catch {
      setErr(true);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <label className={`btn-quiet min-h-11 cursor-pointer px-3 text-sm has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-blue ${className}`}>
        <input type="file" accept="image/jpeg,image/png,image/webp" className="sr-only" onChange={pick} disabled={busy} />
        {busy ? t("chat.photo.uploading") : has ? t("chat.photo.change") : t("chat.photo.add")}
      </label>
      {err && <p role="alert" className="err">{t("chat.photo.err")}</p>}
    </>
  );
}
