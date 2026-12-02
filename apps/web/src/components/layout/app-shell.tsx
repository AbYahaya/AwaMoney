// Primary responsive application shell with sidebar navigation and session header controls.
"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import { env } from "@/lib/config/env";
import { StatusBadge } from "@/components/ui/status-badge";

const NAV_ITEMS = [
  { href: "/", label: "Overview", badge: "Live" },
  { href: "/organizations", label: "Organizations", badge: "Live" },
  { href: "/funds", label: "Temporary Funds", badge: "P4" },
  { href: "/ledger", label: "Ledger & Balances", badge: "P5" },
  { href: "/withdrawals", label: "Withdrawals", badge: "P7" },
  { href: "/audit", label: "Audit & Reports", badge: "P8" },
] as const;

export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { user, loading, logout } = useAuth();

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 lg:grid lg:grid-cols-[260px_1fr]">
      <aside className="border-b border-slate-200 bg-white lg:border-r lg:border-b-0">
        <div className="flex h-16 items-center justify-between border-b border-slate-200 px-5">
          <Link href="/" className="flex items-center gap-2.5">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-900 text-sm font-bold text-white">
              A
            </span>
            <div>
              <div className="text-sm font-semibold tracking-tight text-slate-900">
                AwaMoney
              </div>
              <div className="text-[11px] text-slate-500">
                Financial Governance
              </div>
            </div>
          </Link>
        </div>

        <nav aria-label="Primary navigation" className="p-3">
          <ul className="flex gap-1 overflow-x-auto lg:flex-col">
            {NAV_ITEMS.map((item) => {
              const isActive =
                item.href === "/"
                  ? pathname === "/"
                  : pathname.startsWith(item.href);
              return (
                <li key={item.href} className="shrink-0">
                  <Link
                    href={item.href}
                    className={`flex items-center justify-between gap-2 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                      isActive
                        ? "bg-slate-900 text-white"
                        : "text-slate-600 hover:bg-slate-100 hover:text-slate-900"
                    }`}
                  >
                    <span>{item.label}</span>
                    <span
                      className={`rounded px-1.5 py-0.5 text-[10px] font-semibold ${
                        isActive
                          ? "bg-slate-700 text-slate-100"
                          : "bg-slate-100 text-slate-500"
                      }`}
                    >
                      {item.badge}
                    </span>
                  </Link>
                </li>
              );
            })}
          </ul>
        </nav>

        <div className="hidden border-t border-slate-200 p-4 text-xs text-slate-500 lg:block">
          <div className="font-medium text-slate-700">API Target</div>
          <div className="mt-1 truncate font-mono text-[11px]">{env.apiBaseUrl}</div>
        </div>
      </aside>

      <div className="flex min-w-0 flex-col">
        <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-6">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-slate-400">
              Local-First Modular Monolith
            </p>
            <p className="text-sm font-medium text-slate-700">
              Workspace Dashboard
            </p>
          </div>
          <div className="flex items-center gap-3">
            <StatusBadge label="Local Sandbox" variant="neutral" />
            {!loading && user ? (
              <div className="flex items-center gap-2.5">
                <span className="hidden text-xs font-medium text-slate-700 sm:inline">
                  {user.fullName}
                </span>
                <button
                  type="button"
                  onClick={() => void logout()}
                  className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                >
                  Sign out
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-2">
                <Link
                  href="/login"
                  className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                >
                  Sign in
                </Link>
                <Link
                  href="/register"
                  className="rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800"
                >
                  Register
                </Link>
              </div>
            )}
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 p-6">{children}</main>
      </div>
    </div>
  );
}
