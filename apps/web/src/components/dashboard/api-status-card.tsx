// Client card polling /api/v1/health via the typed OpenAPI client to show backend readiness.
"use client";

import { useCallback, useEffect, useState } from "react";
import { apiClient } from "@/lib/api/client";
import type { components } from "@/lib/api/schema";
import { env } from "@/lib/config/env";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";

type HealthResponse = components["schemas"]["HealthResponse"];

type ConnectionState =
  | { kind: "loading" }
  | { kind: "connected"; data: HealthResponse }
  | { kind: "error"; message: string };

export function ApiStatusCard() {
  const [state, setState] = useState<ConnectionState>({ kind: "loading" });

  const checkHealth = useCallback(async () => {
    setState({ kind: "loading" });
    try {
      const { data, response } = await apiClient.GET("/api/v1/health");
      const httpStatus = response.status;
      if (!data) {
        setState({
          kind: "error",
          message: `API responded with HTTP ${httpStatus}`,
        });
        return;
      }
      setState({ kind: "connected", data });
    } catch (err) {
      setState({
        kind: "error",
        message:
          err instanceof Error
            ? err.message
            : "Unable to reach backend API.",
      });
    }
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      void checkHealth();
    }, 0);
    return () => clearTimeout(timer);
  }, [checkHealth]);

  return (
    <Card>
      <CardHeader className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <CardTitle>Backend &amp; Database Connectivity</CardTitle>
          <CardDescription>
            Live typed contract check against{" "}
            <span className="font-mono">{env.apiBaseUrl}/api/v1/health</span>
          </CardDescription>
        </div>
        <div className="flex items-center gap-2">
          {state.kind === "loading" && (
            <StatusBadge label="Checking…" variant="warning" />
          )}
          {state.kind === "connected" && (
            <StatusBadge
              label={`API ${state.data.status}`}
              variant={state.data.status === "UP" ? "success" : "danger"}
            />
          )}
          {state.kind === "error" && (
            <StatusBadge label="Unreachable" variant="danger" />
          )}
          <button
            type="button"
            onClick={() => void checkHealth()}
            className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition-colors hover:bg-slate-50"
          >
            Refresh
          </button>
        </div>
      </CardHeader>

      <CardContent>
        {state.kind === "loading" && (
          <p className="text-sm text-slate-500">
            Contacting Spring Boot API…
          </p>
        )}

        {state.kind === "connected" && (
          <dl className="grid gap-4 sm:grid-cols-3">
            <div className="rounded-lg bg-slate-50 p-3">
              <dt className="text-xs font-medium text-slate-500">API Status</dt>
              <dd className="mt-1 font-mono text-sm font-semibold text-slate-900">
                {state.data.status}
              </dd>
            </div>
            <div className="rounded-lg bg-slate-50 p-3">
              <dt className="text-xs font-medium text-slate-500">PostgreSQL</dt>
              <dd className="mt-1 font-mono text-sm font-semibold text-slate-900">
                {state.data.database}
              </dd>
            </div>
            <div className="rounded-lg bg-slate-50 p-3">
              <dt className="text-xs font-medium text-slate-500">
                Server Timestamp (UTC)
              </dt>
              <dd className="mt-1 truncate font-mono text-xs text-slate-700">
                {state.data.timestamp}
              </dd>
            </div>
          </dl>
        )}

        {state.kind === "error" && (
          <div className="rounded-lg border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">
            <p className="font-medium">Could not connect to AwaMoney API</p>
            <p className="mt-1 text-xs text-rose-700">{state.message}</p>
            <p className="mt-2 text-xs text-rose-700">
              Start PostgreSQL (<code className="font-mono">docker compose up -d</code>) and the backend API (<code className="font-mono">cd apps/api &amp;&amp; ./mvnw spring-boot:run -Dspring-boot.run.profiles=local</code>), then click Refresh.
            </p>
          </div>
        )}
      </CardContent>
    </Card>
  );
}
