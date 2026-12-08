import { javaStore } from "./java";

// All data and rules live in the Java backend (backend/). This file only picks the client for it.
export const store = javaStore;
export type { Me, ProfileInput, Settings, AdminOverview } from "./types";
