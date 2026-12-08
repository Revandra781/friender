"use client";
// Draft notice. Have it reviewed by a lawyer before launch; contact details are placeholders.
import { useRouter } from "next/navigation";
import { LangSwitch } from "@/components/lang-switch";
import { Icon } from "@/components/ui";
import { useI18n } from "@/lib/i18n";

type Section = [string, string[]];

const EN: { title: string; updated: string; sections: Section[] } = {
  title: "Privacy notice",
  updated: "Last updated 8 December 2026. Issued under the Personal Data Protection Act 2010, as amended in 2024.",
  sections: [
    ["Who we are", ["Friender is the data controller for the personal data described here. You can reach our data protection officer at privacy@friender.example."]],
    ["What we collect", [
      "Your university email address, to confirm you are a student. We check it again once a year.",
      "The result of your matric card and selfie check: a yes or no, your university, and a scrambled (hashed) copy of your matric number. Our verification partner handles the images. We never receive or store them.",
      "Your profile: nickname, faculty, year, interests, prompt and what you're looking for.",
      "An approximate location, rounded to about 500 m. We never store or share your exact position.",
      "Your matches, messages, reports and blocks.",
    ]],
    ["Why we use it", [
      "To keep Friender limited to verified students, show you people nearby or across Malaysia, run chat, and keep users safe through reports, blocks and rate limits.",
      "We don't sell your data, show ads, or use your messages for anything except safety reviews when someone reports them.",
    ]],
    ["Who we share it with", [
      "Our identity verification provider, only for the matric card and selfie check.",
      "Our hosting provider, which stores data in Singapore. We transfer it there under contract terms that protect it to the standard the PDPA requires.",
      "Our AI provider (Anthropic, in the United States), to order the cards in Discover and to suggest chat openers. It receives your prompt, interests and what you're looking for. Never your messages, location, email, university or verification details.",
      "Other students see only your card: nickname, university, faculty (unless hidden), year, prompt, interests and a rounded distance.",
    ]],
    ["How long we keep it", [
      "While your account is active. If you delete your account, we erase your profile, matches and messages within 30 days.",
      "If an account is banned, we keep a hash of the email and matric number so the same person can't sign up again. Nothing else is kept.",
    ]],
    ["Your rights", [
      "You can see and correct your data, withdraw consent, and ask for a copy of your data in a portable format.",
      "You can delete your account and all your data at any time from Safety > Delete my account.",
    ]],
    ["If something goes wrong", [
      "If we have a data breach, we will notify the Personal Data Protection Commissioner within 72 hours, and tell affected users without unnecessary delay where the breach is likely to cause significant harm.",
    ]],
  ],
};

const MS: typeof EN = {
  title: "Notis privasi",
  updated: "Kemas kini terakhir 8 Disember 2026. Dikeluarkan di bawah Akta Perlindungan Data Peribadi 2010, seperti dipinda pada 2024.",
  sections: [
    ["Siapa kami", ["Friender ialah pengawal data bagi data peribadi yang diterangkan di sini. Anda boleh menghubungi pegawai perlindungan data kami di privacy@friender.example."]],
    ["Data yang kami kumpul", [
      "Alamat e-mel universiti anda, untuk mengesahkan anda pelajar. Kami menyemaknya semula sekali setahun.",
      "Keputusan semakan kad matrik dan swafoto anda: ya atau tidak, universiti anda, dan salinan nombor matrik yang telah dikodkan (hash). Rakan pengesahan kami yang mengendalikan imej itu. Kami tidak pernah menerima atau menyimpannya.",
      "Profil anda: nama samaran, fakulti, tahun, minat, ayat anda dan apa yang anda cari.",
      "Anggaran lokasi yang dibundarkan kepada kira-kira 500 m. Kami tidak pernah menyimpan atau berkongsi kedudukan tepat anda.",
      "Padanan, mesej, laporan dan sekatan anda.",
    ]],
    ["Tujuan kami menggunakannya", [
      "Untuk memastikan Friender terhad kepada pelajar yang disahkan, menunjukkan orang berdekatan atau di seluruh Malaysia, menjalankan sembang, dan menjaga keselamatan pengguna melalui laporan, sekatan dan had kadar.",
      "Kami tidak menjual data anda, tidak memaparkan iklan, dan tidak menggunakan mesej anda kecuali untuk semakan keselamatan apabila ada laporan.",
    ]],
    ["Dengan siapa kami berkongsi", [
      "Penyedia pengesahan identiti kami, hanya untuk semakan kad matrik dan swafoto.",
      "Penyedia hos kami, yang menyimpan data di Singapura. Kami memindahkannya ke sana di bawah terma kontrak yang melindunginya mengikut standard yang dikehendaki PDPA.",
      "Penyedia AI kami (Anthropic, di Amerika Syarikat), untuk menyusun kad dalam Teroka dan mencadangkan pembuka sembang. Ia menerima ayat, minat dan apa yang anda cari. Tidak pernah mesej, lokasi, e-mel, universiti atau butiran pengesahan anda.",
      "Pelajar lain hanya melihat kad anda: nama samaran, universiti, fakulti (jika tidak disembunyikan), tahun, ayat anda, minat dan jarak yang dibundarkan.",
    ]],
    ["Berapa lama kami menyimpannya", [
      "Selagi akaun anda aktif. Jika anda memadam akaun, kami memadam profil, padanan dan mesej anda dalam masa 30 hari.",
      "Jika akaun diharamkan, kami menyimpan hash e-mel dan nombor matrik supaya orang yang sama tidak boleh mendaftar semula. Tiada data lain disimpan.",
    ]],
    ["Hak anda", [
      "Anda boleh melihat dan membetulkan data anda, menarik balik persetujuan, dan meminta salinan data anda dalam format mudah alih.",
      "Anda boleh memadam akaun dan semua data anda pada bila-bila masa melalui Keselamatan > Padam akaun dan data saya.",
    ]],
    ["Jika berlaku masalah", [
      "Jika berlaku pelanggaran data, kami akan memaklumkan Pesuruhjaya Perlindungan Data Peribadi dalam masa 72 jam, dan memberitahu pengguna yang terjejas tanpa kelewatan yang tidak wajar jika pelanggaran itu mungkin menyebabkan kemudaratan yang ketara.",
    ]],
  ],
};

export default function Privacy() {
  const { lang, t } = useI18n();
  const router = useRouter();
  const doc = lang === "ms" ? MS : EN;
  return (
    <main className="mx-auto max-w-2xl px-5 pt-[max(1rem,env(safe-area-inset-top))] pb-16">
      <header className="flex items-center justify-between py-2">
        <button type="button" onClick={() => (history.length > 1 ? router.back() : router.push("/welcome"))} className="-ml-2 grid h-11 w-11 place-items-center rounded-full hover:bg-card" aria-label={t("common.back")}><Icon name="back" /></button>
        <LangSwitch />
      </header>
      <h1 className="mt-4 text-4xl font-extrabold">{doc.title}</h1>
      <p className="mt-3 text-muted">{doc.updated}</p>
      <div className="mt-8 space-y-8">
        {doc.sections.map(([h, paras]) => (
          <section key={h}>
            <h2 className="text-xl font-bold">{h}</h2>
            <ul className="mt-3 list-disc space-y-2 pl-5 marker:text-blue">{paras.map((p) => <li key={p}>{p}</li>)}</ul>
          </section>
        ))}
      </div>
    </main>
  );
}
