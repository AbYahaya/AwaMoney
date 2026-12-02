// Overview dashboard page displaying live API health, KPI placeholders, and phase status.
import { ApiStatusCard } from "@/components/dashboard/api-status-card";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";

const SUMMARY_METRICS = [
  {
    label: "Organizations",
    value: "—",
    hint: "Enabled in Phase 3 (Identity & Orgs)",
  },
  {
    label: "Active Funds",
    value: "—",
    hint: "Enabled in Phase 4 (Temporary Funds)",
  },
  {
    label: "Available Ledger Balance",
    value: "₦0.00",
    hint: "Minor units (kobo) in Phase 5",
  },
  {
    label: "Pending Withdrawals",
    value: "—",
    hint: "Signatory approvals in Phase 7",
  },
] as const;

const PHASE_CHECKLIST: ReadonlyArray<{
  phase: string;
  name: string;
  status: "Done" | "Active" | "Next" | "Planned";
}> = [
  { phase: "Phase 0", name: "Repo, PostgreSQL & CI", status: "Done" },
  { phase: "Phase 1", name: "Spring Boot Modular Monolith", status: "Done" },
  { phase: "Phase 2", name: "Next.js Shell & OpenAPI Types", status: "Done" },
  { phase: "Phase 3", name: "Identity & Organizations", status: "Done" },
  { phase: "Phase 4–8", name: "Funds, Ledger, Payments, Withdrawals & Audit", status: "Next" },
];

const STATUS_VARIANT = {
  Done: "success",
  Active: "warning",
  Next: "warning",
  Planned: "neutral",
} as const;

export default function HomePage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">
          Platform Overview
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Dashboard connected to the Spring Boot modular monolith with OpenAPI-generated TypeScript contracts.
        </p>
      </div>

      <ApiStatusCard />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {SUMMARY_METRICS.map((metric) => (
          <Card key={metric.label}>
            <CardContent>
              <div className="text-xs font-medium text-slate-500">
                {metric.label}
              </div>
              <div className="mt-2 font-mono text-2xl font-semibold text-slate-900">
                {metric.value}
              </div>
              <div className="mt-1 text-xs text-slate-500">{metric.hint}</div>
            </CardContent>
          </Card>
        ))}
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Execution Roadmap Status</CardTitle>
          <CardDescription>
            Local-first incremental delivery sequence
          </CardDescription>
        </CardHeader>
        <CardContent>
          <ul className="divide-y divide-slate-100">
            {PHASE_CHECKLIST.map((item) => (
              <li
                key={item.phase}
                className="flex items-center justify-between gap-4 py-2.5 text-sm"
              >
                <div>
                  <span className="font-mono text-xs font-semibold text-slate-500">
                    {item.phase}
                  </span>
                  <span className="ml-3 font-medium text-slate-800">
                    {item.name}
                  </span>
                </div>
                <StatusBadge
                  label={item.status}
                  variant={STATUS_VARIANT[item.status]}
                />
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  );
}
