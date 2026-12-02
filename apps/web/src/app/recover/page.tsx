// Account recovery page for requesting and confirming single-use password reset tokens.
"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { apiClient } from "@/lib/api/client";
import { extractApiErrorMessage } from "@/lib/api/error";

export default function RecoverPage() {
  const [email, setEmail] = useState("");
  const [token, setToken] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [notice, setNotice] = useState<string | null>(null);
  const [localToken, setLocalToken] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function handleRequest(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setNotice(null);
    setLocalToken(null);

    const { data, error: apiError, response } = await apiClient.POST(
      "/api/v1/auth/password-reset/request",
      { body: { email } }
    );
    if (!response.ok || !data) {
      setError(extractApiErrorMessage(apiError, "Recovery request failed."));
      return;
    }
    setNotice(data.message);
    if (data.localRecoveryToken) {
      setLocalToken(data.localRecoveryToken);
      setToken(data.localRecoveryToken);
    }
  }

  async function handleConfirm(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setNotice(null);

    const { data, error: apiError, response } = await apiClient.POST(
      "/api/v1/auth/password-reset/confirm",
      { body: { token, newPassword } }
    );
    if (!response.ok || !data) {
      setError(extractApiErrorMessage(apiError, "Password reset failed."));
      return;
    }
    setNotice(data.message);
    setLocalToken(null);
  }

  return (
    <div className="mx-auto max-w-lg space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>Account Recovery</CardTitle>
          <CardDescription>
            Request a single-use password reset token and confirm a new password.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-6">
          <form onSubmit={(e) => void handleRequest(e)} className="space-y-3">
            <label
              htmlFor="recover-email"
              className="block text-xs font-medium text-slate-700"
            >
              1. Account Email
            </label>
            <div className="flex gap-2">
              <input
                id="recover-email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-slate-900 focus:outline-none"
                placeholder="alice@example.com"
              />
              <button
                type="submit"
                className="rounded-lg bg-slate-900 px-4 py-2 text-xs font-medium text-white hover:bg-slate-800"
              >
                Request Reset
              </button>
            </div>
          </form>

          {localToken && (
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
              <p className="font-semibold">Local Dev Recovery Token:</p>
              <p className="mt-1 break-all font-mono">{localToken}</p>
            </div>
          )}

          <form onSubmit={(e) => void handleConfirm(e)} className="space-y-3 border-t border-slate-100 pt-4">
            <div className="text-xs font-medium text-slate-700">
              2. Confirm New Password
            </div>
            <input
              type="text"
              required
              value={token}
              onChange={(e) => setToken(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-xs focus:border-slate-900 focus:outline-none"
              placeholder="Paste recovery token"
            />
            <input
              type="password"
              required
              minLength={8}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-slate-900 focus:outline-none"
              placeholder="New password (min 8 chars)"
            />
            <button
              type="submit"
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50"
            >
              Update Password
            </button>
          </form>

          {notice && (
            <p className="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
              {notice}
            </p>
          )}
          {error && (
            <p className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {error}
            </p>
          )}

          <p className="text-xs text-slate-600">
            <Link href="/login" className="font-medium text-slate-900 hover:underline">
              Back to sign in
            </Link>
          </p>
        </CardContent>
      </Card>
    </div>
  );
}
