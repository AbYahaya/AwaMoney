// Planned Phase 8 route shell for Audit Trail and Financial Reports.
import { PlannedModuleView } from "@/components/dashboard/planned-module-view";

export default function AuditPage() {
  return (
    <PlannedModuleView
      title="Audit Trail & Reports"
      phase="Phase 8"
      summary="Append-only audit records and organization/fund financial summaries."
      capabilities={[
        "Append-only audit trail for role changes, approvals, payouts, and payment events",
        "Organization and fund balance reports derived from ledger entries",
        "Filterable, paginated transaction and audit history with basic exports",
      ]}
    />
  );
}
