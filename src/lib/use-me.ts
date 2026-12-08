"use client";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { store, type Me } from "./store";

/** Loads the signed-in student and sends them to the step they still owe. */
export function useMe(require: "any" | "full" = "full") {
  const router = useRouter();
  const [me, setMe] = useState<Me | null | undefined>(undefined);
  const reload = useCallback(async () => {
    const m = await store.me();
    setMe(m);
    return m;
  }, []);
  useEffect(() => {
    store.me().then((m) => {
      setMe(m);
      if (require === "any") return;
      if (!m) router.replace("/welcome");
      else if (Date.parse(m.reverifyDue) < Date.now()) router.replace("/reverify");
      else if (!m.idVerified) router.replace("/signup?step=id");
      else if (!m.profile) router.replace("/onboarding");
    });
  }, [require, router]);
  return { me, reload };
}
