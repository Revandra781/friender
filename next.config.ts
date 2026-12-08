import type { NextConfig } from "next";

// The app is client-rendered behind a sign-in gate, so Cache Components and instant-navigation checks don't apply.
// All /api/* calls go to the Java backend (backend/), so the browser sees one origin and the session cookie just works.
const BACKEND = process.env.BACKEND_URL ?? "http://127.0.0.1:8080";

const nextConfig: NextConfig = {
  rewrites: async () => [{ source: "/api/:path*", destination: `${BACKEND}/api/:path*` }],
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
