// The frontend's only link to the Java backend (backend/). Every call is POST /api/<action> with JSON;
// next.config.ts forwards /api/* to the Java server, and the session rides in an HttpOnly cookie.
import type { Message, MatchSummary, SendResult } from "../types";
import type { Store } from "./types";

// The Java demo build sends no email; FrienderService.DEMO_CODE is the code for every sign-in.
export const DEMO_CODE = "246810";

/** Calls one backend action. Throws Error(code) with the backend's error code, e.g. "rate_limited". */
export async function call<T>(action: string, body: object = {}): Promise<T> {
  const res = await fetch(`/api/${action}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
    credentials: "same-origin",
  });
  const data = await res.json().catch(() => ({ error: "server_error" }));
  if (!res.ok) throw new Error((data as { error?: string }).error ?? "server_error");
  return data as T;
}

const done = () => undefined;

function toDataUrl(blob: Blob): Promise<string> {
  return new Promise((ok, fail) => {
    const r = new FileReader();
    r.onload = () => ok(r.result as string);
    r.onerror = fail;
    r.readAsDataURL(blob);
  });
}

export const javaStore: Store = {
  mode: "demo",
  me: () => call("me"),
  myId: async () => (await call<{ id: string | null }>("my-id")).id,
  universities: () => call("universities"),
  interests: () => call("interests"),
  matchUniversity: (email) => call("match-university", { email }),
  requestUniversity: (uniName, domain) => call("request-university", { uniName, domain }).then(done),
  sendCode: (email) => call("send-code", { email }).then(done),
  verifyCode: async (email, code) => (await call<{ ok: boolean }>("verify-code", { email, code })).ok,
  startIdVerification: async () => (await call<{ url: string | null }>("start-id")).url,
  randomNickname: async () => (await call<{ nickname: string }>("nickname")).nickname,
  saveProfile: (p) => call("save-profile", p).then(done),
  updateSettings: (s) => call("update-settings", s).then(done),
  setLocation: (lat, lng) => call("set-location", { lat, lng }).then(done),
  discover: (o) => call("discover", o),
  swipe: (id, action) => call<MatchSummary | null>("swipe", { id, action }),
  matches: () => call("matches"),
  messages: (matchId) => call("messages", { matchId }),
  sendMessage: (matchId, body) => call<SendResult>("send-message", { matchId, body }),
  // The backend has no push channel; poll for messages from the other student.
  onMessage(matchId, cb) {
    const seen = new Set<string>();
    let first = true;
    const tick = async () => {
      const list = await call<Message[]>("messages", { matchId }).catch(() => []);
      for (const m of list) {
        if (!seen.has(m.id) && !first) cb(m);
        seen.add(m.id);
      }
      first = false;
    };
    tick();
    const id = setInterval(tick, 3000);
    return () => clearInterval(id);
  },
  consentReveal: (matchId) => call("consent-reveal", { matchId }).then(done),
  photo: async (userId) => (await call<{ url: string | null }>("photo", { userId })).url,
  uploadPhoto: async (jpeg) => call("upload-photo", { dataUrl: await toDataUrl(jpeg) }).then(done),
  removePhoto: () => call("remove-photo").then(done),
  report: (userId, reason, details, matchId) => call("report", { userId, reason, details, matchId }).then(done),
  block: (userId) => call("block", { userId }).then(done),
  blockedCount: async () => (await call<{ count: number }>("blocked-count")).count,
  signOut: () => call("sign-out").then(done),
  deleteAccount: () => call("delete-account").then(done),
  admin: {
    overview: () => call("admin/overview"),
    setStatus: (userId, status) => call("admin/set-status", { userId, status }).then(done),
    resolveReport: (id) => call("admin/resolve-report", { id }).then(done),
    addDomain: (universityId, domain) => call("admin/add-domain", { universityId, domain }).then(done),
    approveRequest: (id, uni) => call("admin/approve-request", { id, uni }).then(done),
    rejectRequest: (id) => call("admin/reject-request", { id }).then(done),
  },
};
