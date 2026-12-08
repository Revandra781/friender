export type Lang = "en" | "ms";

export type University = {
  id: string;
  name: string;
  shortName: string;
  state: string;
  city: string;
  lat: number;
  lng: number;
  domains: string[]; // student domains only
};

export type Interest = { id: string; en: string; ms: string };

export type LookingFor = "study" | "sports" | "hackathon" | "talk" | "explore" | "gym" | "music";

export type AccountStatus = "active" | "suspended" | "banned";

export type Profile = {
  id: string;
  universityId: string;
  nickname: string;
  faculty: string;
  year: number;
  lookingFor: LookingFor[];
  prompt: string;
  interests: string[];
  palette: number;
  unlimitedRange: boolean;
  ownUniOnly: boolean;
  allowPhotoReveal: boolean;
  hideFaculty: boolean;
  createdAt: string;
  status: AccountStatus;
  idVerified: boolean;
  // Rounded to the ~500 m grid before it is ever stored.
  lat: number | null;
  lng: number | null;
};

export type Card = {
  id: string;
  nickname: string;
  uniId: string;
  uniShort: string;
  uniState: string;
  faculty: string | null;
  year: number;
  lookingFor: LookingFor[];
  prompt: string;
  interests: string[];
  shared: string[];
  palette: number;
  // Rounded to 0.5 km; null when shown by uni and state only.
  distanceKm: number | null;
  sameUni: boolean;
};

export type DiscoverOptions = {
  radiusM: number;
  unlimited: boolean;
  state?: string;
  universityId?: string;
  interest?: string;
  lookingFor?: LookingFor;
};

export type Message = { id: string; matchId: string; sender: string; body: string; createdAt: string };

export type MatchSummary = {
  id: string;
  other: Card;
  crossUni: boolean;
  createdAt: string;
  lastMessage: Message | null;
  revealMine: boolean;
  revealTheirs: boolean;
};

export type ReportReason = "harassment" | "spam" | "fake" | "underage" | "unsafe" | "other";

export type Report = {
  id: string;
  reporter: string;
  reported: string;
  reason: ReportReason;
  details: string;
  createdAt: string;
  status: "open" | "resolved";
};

export type UniRequest = { id: string; uniName: string; domain: string; createdAt: string; status: "pending" | "approved" | "rejected" };

export type SendResult = { ok: true; message: Message } | { ok: false; error: "harassment" | "contact" | "rate" | "blocked" | "empty" };
