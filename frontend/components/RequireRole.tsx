"use client";

import { useEffect } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "./AuthProvider";
import type { Role } from "@/lib/types";
import { Spinner } from "./ui";

/** Shows the page only to logged-in users with one of the given roles (the backend checks again). */
export function RequireRole({ roles, children }: { roles: Role[]; children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (!loading && !user) router.replace(`/login?next=${encodeURIComponent(pathname)}`);
  }, [loading, user, router, pathname]);

  if (loading || !user) return <Spinner />;
  if (!roles.includes(user.role)) {
    return (
      <div className="alert alert-warning mt-4">
        This page is only for {roles.map((r) => r.toLowerCase()).join(" and ")} accounts, and you&apos;re logged in as
        {user.role === "ADMIN" ? " an " : " a "}
        {user.role.toLowerCase()}.
      </div>
    );
  }
  return <>{children}</>;
}
