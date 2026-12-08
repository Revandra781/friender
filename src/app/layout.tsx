import type { Metadata, Viewport } from "next";
import { Bricolage_Grotesque, Figtree } from "next/font/google";
import { I18nProvider } from "@/lib/i18n";
import "./globals.css";

// Bricolage's ink traps give headings a voice when there are no photos to carry the page; Figtree stays clear at 14px.
const display = Bricolage_Grotesque({ variable: "--font-bricolage", subsets: ["latin"], weight: ["600", "700", "800"] });
const body = Figtree({ variable: "--font-figtree", subsets: ["latin"], weight: ["400", "500", "600", "700"] });

export const metadata: Metadata = {
  title: "Friender: make friends at uni",
  description: "Meet verified university students across Malaysia through shared interests. No profile photos.",
  applicationName: "Friender",
  appleWebApp: { capable: true, title: "Friender", statusBarStyle: "default" },
};

export const viewport: Viewport = {
  themeColor: "#f4f6fa",
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en" className={`${display.variable} ${body.variable} antialiased`}>
      <body className="min-h-dvh">
        <I18nProvider>{children}</I18nProvider>
      </body>
    </html>
  );
}
