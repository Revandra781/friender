"use client";
// Admin tools are English only: the moderation team works from one language.
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { Icon, Logo, Spinner } from "@/components/ui";
import { store, type AdminOverview } from "@/lib/store";
import { call } from "@/lib/store/java";
import type { UniRequest } from "@/lib/types";

const TABS = ["Reports", "Accounts", "Universities", "Requests"] as const;
const STATUS_STYLE = { active: "bg-green-soft text-green", suspended: "bg-coral-soft text-coral-ink", banned: "bg-ink text-white" };

export default function Admin() {
  const router = useRouter();
  const [data, setData] = useState<AdminOverview | null>(null);
  const [tab, setTab] = useState<(typeof TABS)[number]>("Reports");
  const [allowed, setAllowed] = useState<boolean | null>(null);
  const [saved, setSaved] = useState<string | null>(null);

  const load = useCallback(() => store.admin.overview().then(setData), []);
  useEffect(() => {
    store.me().then((m) => {
      setAllowed(!!m?.isAdmin);
      if (!m?.isAdmin) router.replace("/discover");
      else load();
    });
  }, [load, router]);

  if (!allowed || !data) return <Spinner label="Admin" />;
  const open = data.reports.filter((r) => r.status === "open").length;

  return (
    <main className="mx-auto min-h-dvh max-w-5xl px-4 py-4 sm:px-6">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3"><Logo size={22} /><span className="rounded-full bg-ink px-2.5 py-1 text-xs font-semibold text-white">Admin</span></div>
        <div className="flex flex-wrap items-center gap-2">
          <button type="button" className="btn-quiet min-h-11 px-4 text-sm"
            onClick={() => call<{ file: string }>("admin/export-report").then((r) => setSaved(r.file), () => setSaved(""))}>Save report to file</button>
          <Link href="/safety" className="btn-text"><Icon name="back" size={18} />Back to app</Link>
        </div>
      </header>
      {saved !== null && (
        <p role="status" className={`mt-3 break-all text-sm ${saved ? "text-muted" : "err"}`}>{saved ? `Report saved to ${saved}` : "Could not save the report."}</p>
      )}
      {store.mode === "demo" && <p className="mt-3 text-sm text-muted">Demo mode. Actions change local test data only.</p>}

      <div role="group" aria-label="Admin sections" className="mt-5 grid grid-cols-2 gap-1 rounded-[22px] bg-card p-1 sm:flex sm:rounded-full">
        {TABS.map((t) => (
          <button key={t} type="button" aria-pressed={tab === t} onClick={() => setTab(t)}
            className={`min-h-11 shrink-0 rounded-full px-4 text-sm font-semibold ${tab === t ? "bg-blue text-white" : "text-ink hover:bg-ground"}`}>
            {t}{t === "Reports" && open > 0 && <span className="ml-1.5 rounded-full bg-coral px-1.5 text-ink">{open}</span>}
            {t === "Requests" && data.requests.length > 0 && <span className="ml-1.5 rounded-full bg-coral px-1.5 text-ink">{data.requests.length}</span>}
          </button>
        ))}
      </div>

      <section aria-label={tab} className="mt-5">
        {tab === "Reports" && (
          data.reports.length === 0 ? <EmptyNote text="No reports yet. Reports from the chat screen land here and must be reviewed within 24 hours." /> : (
            <ul className="grid gap-3">
              {data.reports.map((r) => (
                <li key={r.id} className="panel flex flex-wrap items-start justify-between gap-3 p-4">
                  <div className="min-w-0">
                    <p className="font-semibold">{r.reportedName} <span className="font-normal text-muted">reported by {r.reporterName}</span></p>
                    <p className="mt-1 text-sm"><span className="rounded-full bg-coral-soft px-2 py-0.5 font-semibold text-coral-ink">{r.reason}</span>
                      <span className="ml-2 text-muted">{new Date(r.createdAt).toLocaleString("en-MY")}</span></p>
                    {r.details && <p className="mt-2 text-sm">{r.details}</p>}
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {r.status === "open" ? (
                      <>
                        <button className="btn-quiet min-h-11 px-3 text-sm" onClick={() => store.admin.setStatus(r.reported, "suspended").then(load)}>Suspend</button>
                        <button className="btn-quiet min-h-11 px-3 text-sm" onClick={() => store.admin.setStatus(r.reported, "banned").then(load)}>Ban</button>
                        <button className="btn-primary min-h-11 px-3 text-sm" onClick={() => store.admin.resolveReport(r.id).then(load)}>Mark reviewed</button>
                      </>
                    ) : <span className="text-sm font-semibold text-green">Reviewed</span>}
                  </div>
                </li>
              ))}
            </ul>
          )
        )}

        {tab === "Accounts" && (
          <div className="panel overflow-x-auto">
            <table className="w-full min-w-[560px] text-left text-sm">
              <thead className="text-muted"><tr><th className="p-3 font-semibold">Nickname</th><th className="p-3 font-semibold">Uni</th><th className="p-3 font-semibold">ID check</th><th className="p-3 font-semibold">Reports</th><th className="p-3 font-semibold">Status</th><th className="p-3"><span className="sr-only">Actions</span></th></tr></thead>
              <tbody className="divide-y divide-line">
                {data.accounts.map((a) => (
                  <tr key={a.id}>
                    <td className="p-3 font-semibold">{a.nickname}</td>
                    <td className="p-3">{a.uniShort}</td>
                    <td className="p-3">{a.idVerified ? <span className="font-semibold text-green">Verified</span> : <span className="text-coral-ink">Pending</span>}</td>
                    <td className="p-3">{a.reports}</td>
                    <td className="p-3"><span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${STATUS_STYLE[a.status]}`}>{a.status}</span></td>
                    <td className="p-3 text-right">
                      <select aria-label={`Change status for ${a.nickname}`} className="field min-h-11 w-auto px-2 text-sm" value={a.status}
                        onChange={(e) => store.admin.setStatus(a.id, e.target.value as typeof a.status).then(load)}>
                        <option value="active">Active</option><option value="suspended">Suspended</option><option value="banned">Banned</option>
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {tab === "Universities" && (
          <ul className="grid gap-3 sm:grid-cols-2">
            {data.universities.map((u) => <UniRow key={u.id} u={u} onChange={load} />)}
          </ul>
        )}

        {tab === "Requests" && (
          data.requests.length === 0 ? <EmptyNote text="No pending requests. Students whose email domain isn't listed can request their university from the sign-up screen." /> : (
            <ul className="grid gap-3">{data.requests.map((r) => <RequestRow key={r.id} r={r} onChange={load} />)}</ul>
          )
        )}
      </section>
    </main>
  );
}

function EmptyNote({ text }: { text: string }) {
  return <p className="panel p-6 text-muted">{text}</p>;
}

function UniRow({ u, onChange }: { u: AdminOverview["universities"][number]; onChange: () => void }) {
  const [domain, setDomain] = useState("");
  const [err, setErr] = useState(false);
  return (
    <li className="panel p-4">
      <p className="font-display text-lg font-bold">{u.shortName}</p>
      <p className="text-sm text-muted">{u.name} · {u.city}, {u.state}</p>
      <p className="mt-2 flex flex-wrap gap-1.5">{u.domains.map((d) => <code key={d} className="rounded-md bg-ground px-2 py-0.5 text-sm">{d}</code>)}</p>
      <form className="mt-3 flex gap-2" onSubmit={async (e) => {
        e.preventDefault();
        try { await store.admin.addDomain(u.id, domain); setDomain(""); setErr(false); onChange(); } catch { setErr(true); }
      }}>
        <label htmlFor={`d-${u.id}`} className="sr-only">Add student domain for {u.shortName}</label>
        <input id={`d-${u.id}`} className="field min-h-11 text-sm" placeholder="student domain" value={domain} onChange={(e) => setDomain(e.target.value)} />
        <button className="btn-quiet min-h-11 shrink-0 px-3 text-sm" disabled={!domain.trim()}>Add</button>
      </form>
      {err && <p className="err">That domain is not valid or already exists.</p>}
    </li>
  );
}

function RequestRow({ r, onChange }: { r: UniRequest; onChange: () => void }) {
  const [f, setF] = useState({ name: r.uniName, shortName: "", state: "", city: "", lat: "", lng: "" });
  const ready = f.name && f.shortName && f.state && f.city && +f.lat && +f.lng;
  const field = (k: keyof typeof f, label: string) => (
    <div>
      <label htmlFor={`${r.id}-${k}`} className="label text-xs text-muted">{label}</label>
      <input id={`${r.id}-${k}`} className="field min-h-11 text-sm" value={f[k]} onChange={(e) => setF({ ...f, [k]: e.target.value })} />
    </div>
  );
  return (
    <li className="panel p-4">
      <p className="font-semibold">{r.uniName}</p>
      <p className="text-sm text-muted">Domain <code className="rounded bg-ground px-1.5">{r.domain}</code> · {new Date(r.createdAt).toLocaleDateString("en-MY")}</p>
      <p className="mt-2 text-sm">Confirm with the university that this is a student-only domain before approving.</p>
      <div className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-3">
        {field("name", "Full name")}{field("shortName", "Short name")}{field("state", "State")}{field("city", "City")}{field("lat", "Campus latitude")}{field("lng", "Campus longitude")}
      </div>
      <div className="mt-3 flex gap-2">
        <button className="btn-primary min-h-11 px-4 text-sm" disabled={!ready}
          onClick={() => store.admin.approveRequest(r.id, { name: f.name, shortName: f.shortName, state: f.state, city: f.city, lat: +f.lat, lng: +f.lng }).then(onChange)}>Approve</button>
        <button className="btn-quiet min-h-11 px-4 text-sm" onClick={() => store.admin.rejectRequest(r.id).then(onChange)}>Reject</button>
      </div>
    </li>
  );
}
