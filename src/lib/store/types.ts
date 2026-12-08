import type {
  Card, DiscoverOptions, Interest, LookingFor, MatchSummary, Message, Profile, Report, ReportReason, SendResult, UniRequest, University,
} from "../types";

export type Me = {
  email: string;
  university: University;
  idVerified: boolean;
  profile: Profile | null;
  isAdmin: boolean;
  reverifyDue: string;
};

export type ProfileInput = {
  nickname: string;
  faculty: string;
  year: number;
  lookingFor: LookingFor[];
  prompt: string;
  interests: string[];
  palette: number;
};

export type Settings = Pick<Profile, "unlimitedRange" | "ownUniOnly" | "allowPhotoReveal" | "hideFaculty">;

export type AdminAccount = {
  id: string;
  nickname: string;
  uniShort: string;
  idVerified: boolean;
  status: Profile["status"];
  reports: number;
};

export type AdminOverview = {
  reports: (Report & { reportedName: string; reporterName: string })[];
  accounts: AdminAccount[];
  universities: University[];
  requests: UniRequest[];
};

export interface Store {
  mode: "demo" | "live";
  me(): Promise<Me | null>;
  universities(): Promise<University[]>;
  interests(): Promise<Interest[]>;
  matchUniversity(email: string): Promise<University | null>;
  requestUniversity(uniName: string, domain: string): Promise<void>;
  sendCode(email: string): Promise<void>;
  verifyCode(email: string, code: string, consentVersion: string): Promise<boolean>;
  /** Returns a provider URL to open, or null when verification already finished. */
  startIdVerification(): Promise<string | null>;
  randomNickname(): Promise<string>;
  saveProfile(p: ProfileInput): Promise<void>;
  updateSettings(s: Partial<Settings>): Promise<void>;
  setLocation(lat: number, lng: number): Promise<void>;
  discover(o: DiscoverOptions): Promise<Card[]>;
  swipe(id: string, action: "pass" | "connect"): Promise<MatchSummary | null>;
  matches(): Promise<MatchSummary[]>;
  messages(matchId: string): Promise<Message[]>;
  sendMessage(matchId: string, body: string): Promise<SendResult>;
  onMessage(matchId: string, cb: (m: Message) => void): () => void;
  consentReveal(matchId: string): Promise<void>;
  /** URL of a student's reveal photo, or null when there is none or you may not see it yet. */
  photo(userId: string): Promise<string | null>;
  uploadPhoto(jpeg: Blob): Promise<void>;
  removePhoto(): Promise<void>;
  report(userId: string, reason: ReportReason, details: string, matchId?: string): Promise<void>;
  block(userId: string): Promise<void>;
  blockedCount(): Promise<number>;
  myId(): Promise<string | null>;
  signOut(): Promise<void>;
  deleteAccount(): Promise<void>;
  admin: {
    overview(): Promise<AdminOverview>;
    setStatus(userId: string, status: Profile["status"]): Promise<void>;
    resolveReport(id: string): Promise<void>;
    addDomain(universityId: string, domain: string): Promise<void>;
    approveRequest(id: string, uni: Omit<University, "id" | "domains">): Promise<void>;
    rejectRequest(id: string): Promise<void>;
  };
}
