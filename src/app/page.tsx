"use client";
import { Spinner } from "@/components/ui";
import { useMe } from "@/lib/use-me";
import { useRouter } from "next/navigation";
import { useEffect } from "react";

export default function Home() {
  const { me } = useMe();
  const router = useRouter();
  useEffect(() => {
    if (me?.profile) router.replace("/discover");
  }, [me, router]);
  return <Spinner label="Friender" />;
}
