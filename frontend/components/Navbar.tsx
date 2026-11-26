"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";
import { useAuth } from "./AuthProvider";

const ROLE_LABEL = { STUDENT: "Student", INSTRUCTOR: "Instructor", ADMIN: "Admin" } as const;

export function Navbar() {
  const { user, logout } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const [open, setOpen] = useState(false);

  const links: { href: string; label: string }[] = [{ href: "/courses", label: "Courses" }];
  if (user?.role === "STUDENT") {
    links.push({ href: "/my-courses", label: "My learning" }, { href: "/certificates", label: "Certificates" });
  }
  if (user?.role === "INSTRUCTOR") links.push({ href: "/instructor", label: "My teaching" });
  if (user?.role === "ADMIN") links.push({ href: "/admin", label: "Admin" });

  async function onLogout() {
    await logout();
    router.push("/");
  }

  const initials = user ? `${user.firstName[0] ?? ""}${user.lastName[0] ?? ""}`.toUpperCase() : "";

  return (
    <nav className="navbar navbar-expand-md sticky-top site-nav py-2">
      <div className="container">
        <Link className="wordmark me-4" href="/">
          eLearn<span className="dot">.</span>
        </Link>
        <button
          className="navbar-toggler border-0"
          type="button"
          aria-label="Open menu"
          aria-expanded={open}
          onClick={() => setOpen(!open)}
        >
          <span className="navbar-toggler-icon" />
        </button>
        <div className={`collapse navbar-collapse ${open ? "show" : ""}`}>
          <ul className="navbar-nav me-auto gap-md-1">
            {links.map((l) => (
              <li className="nav-item" key={l.href}>
                <Link
                  className={`nav-link ${pathname.startsWith(l.href) ? "active" : ""}`}
                  aria-current={pathname.startsWith(l.href) ? "page" : undefined}
                  href={l.href}
                  onClick={() => setOpen(false)}
                >
                  {l.label}
                </Link>
              </li>
            ))}
          </ul>
          <div className="d-flex align-items-center gap-2 py-2 py-md-0">
            {user ? (
              <>
                <span className="avatar" aria-hidden="true">
                  {initials}
                </span>
                <span className="lh-sm me-2">
                  <span className="d-block small fw-semibold">{user.fullName}</span>
                  <span className="d-block small text-secondary">{ROLE_LABEL[user.role]}</span>
                </span>
                <button className="btn-text small" onClick={onLogout}>
                  Log out
                </button>
              </>
            ) : (
              <>
                <Link className="btn-text small text-decoration-none" href="/login">
                  Log in
                </Link>
                <Link className="btn btn-primary btn-sm" href="/register">
                  Create account
                </Link>
              </>
            )}
          </div>
        </div>
      </div>
    </nav>
  );
}
