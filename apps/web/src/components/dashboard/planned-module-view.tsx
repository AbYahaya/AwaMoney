// Reusable placeholder view describing upcoming capabilities for planned feature routes.
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";

interface PlannedModuleViewProps {
  title: string;
  phase: string;
  summary: string;
  capabilities: string[];
}

export function PlannedModuleView({
  title,
  phase,
  summary,
  capabilities,
}: PlannedModuleViewProps) {
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
          <p className="mt-1 text-sm text-slate-600">{summary}</p>
        </div>
        <StatusBadge label={phase} variant="neutral" />
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Planned Capabilities</CardTitle>
          <CardDescription>
            Shell route ready for backend integration once this phase is implemented.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <ul className="list-disc space-y-2 pl-5 text-sm text-slate-700">
            {capabilities.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  );
}
