/**
 * The browser only talks to this Next.js server (port 3000). Every request to /api/* is forwarded
 * to the Spring Boot backend, so frontend and backend look like ONE website to the browser:
 * the login cookie works and there are no CORS problems.
 */
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

/**
 * Protective headers for the pages (the /api responses get their own from Spring Security):
 * - frame-ancestors / X-Frame-Options: no other website may show our pages inside a frame (clickjacking)
 * - nosniff: the browser must not guess file types
 * - Referrer-Policy: other sites only see our domain, not the full page address
 *   (YouTube embeds still get the origin they need)
 * - Permissions-Policy: the app never needs camera, microphone or location
 */
const securityHeaders = [
  { key: "Content-Security-Policy", value: "frame-ancestors 'none'" },
  { key: "X-Frame-Options", value: "DENY" },
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
  { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
];

/** @type {import('next').NextConfig} */
const nextConfig = {
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${backendUrl}/api/:path*` }];
  },
  async headers() {
    return [
      { source: "/", headers: securityHeaders },
      { source: "/:path((?!api/).*)", headers: securityHeaders }, // every page, but not the /api proxy
    ];
  },
  poweredByHeader: false, // don't advertise "X-Powered-By: Next.js"
  eslint: { ignoreDuringBuilds: true },
};

export default nextConfig;
