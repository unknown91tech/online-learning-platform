/**
 * The browser only talks to this Next.js server (port 3000). Every request to /api/* is forwarded
 * to the Spring Boot backend, so frontend and backend look like ONE website to the browser:
 * the login cookie works and there are no CORS problems.
 */
const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";

/** @type {import('next').NextConfig} */
const nextConfig = {
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${backendUrl}/api/:path*` }];
  },
  eslint: { ignoreDuringBuilds: true },
};

export default nextConfig;
