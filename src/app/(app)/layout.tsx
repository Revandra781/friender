"use client";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Icon, Spinner } from "@/components/ui";
import { useI18n } from "@/lib/i18n";
import { useMe } from "@/lib/use-me";

const TABS = [
  { href: "/discover", icon: "compass", key: "nav.discover" },
  { href: "/friends", icon: "friends", key: "nav.friends" },
  { href: "/matches", icon: "chats", key: "nav.matches" },
  { href: "/safety", icon: "shield", key: "nav.safety" },
] as const;

export default function AppLayout({ children }: { children: React.ReactNode }) {
  const { t } = useI18n();
  const path = usePathname();
  const { me } = useMe();
  const inChat = path.startsWith("/chat/");

  if (!me?.profile) return <Spinner label="Friender" />;

  return (
    <div className="mx-auto flex min-h-dvh max-w-md flex-col">
      <div className={`flex flex-1 flex-col ${inChat ? "" : "pb-[calc(4.5rem+env(safe-area-inset-bottom))]"}`}>{children}</div>
      {!inChat && (
        <nav aria-label="Main" className="fixed inset-x-0 bottom-0 z-20 border-t border-line bg-card/95 backdrop-blur">
          <ul className="mx-auto grid max-w-md grid-cols-4 pb-[env(safe-area-inset-bottom)]">
            {TABS.map((tab) => {
              const active = path.startsWith(tab.href);
              return (
                <li key={tab.href}>
                  <Link href={tab.href} aria-current={active ? "page" : undefined}
                    className={`flex h-[4.5rem] flex-col items-center justify-center gap-1 text-xs font-semibold transition-colors ${active ? "text-blue" : "text-muted hover:text-ink"}`}>
                    <span className={`grid h-8 w-14 place-items-center rounded-full transition-colors ${active ? "bg-blue-soft" : ""}`}>
                      <Icon name={tab.icon} size={22} />
                    </span>
                    {t(tab.key)}
                  </Link>
                </li>
              );
            })}
          </ul>
        </nav>
      )}
    </div>
  );
}
