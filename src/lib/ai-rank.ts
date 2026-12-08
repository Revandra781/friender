// Client side of the Java backend's ai/rank action. Scores are cached for the session, so moving the slider doesn't pay twice.
import { call } from "./store/java";
import type { Card, Lang } from "./types";

export type Pick = { score: number; reason: string };

const cache = new Map<string, Pick>();
let off = false; // the backend's AI fell back once: stop asking until reload

/** Sends only card ids; the backend builds the prompt from its own data and drops anyone you can't see. */
export async function rankCards(cards: Card[], lang: Lang): Promise<Map<string, Pick>> {
  const key = (id: string) => `${lang}:${id}`;
  const todo = cards.filter((c) => !cache.has(key(c.id))).slice(0, 20);
  if (todo.length && !off) {
    try {
      const res = await call<{ ranked: ({ id: string } & Pick)[]; fallback: string | null }>("ai/rank", { lang, ids: todo.map((c) => c.id) });
      if (res.fallback) off = true;
      for (const r of res.ranked) cache.set(key(r.id), r);
    } catch {
      // network error: keep the backend's own order
    }
  }
  return known(cards, lang);
}

/** True once the backend answered with its AIServiceException fallback. */
export const aiFellBack = () => off;

/** Scores already in the cache, without a request. */
export function known(cards: Card[], lang: Lang): Map<string, Pick> {
  return new Map(cards.flatMap((c) => (cache.has(`${lang}:${c.id}`) ? [[c.id, cache.get(`${lang}:${c.id}`)!] as const] : [])));
}

/** Highest score first; unscored cards keep the backend's order after the scored ones. */
export const byScore = (picks: Map<string, Pick>) => (a: Card, b: Card) => (picks.get(b.id)?.score ?? -1) - (picks.get(a.id)?.score ?? -1);
