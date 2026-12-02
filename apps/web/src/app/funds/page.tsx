// Planned Phase 4 route shell for Temporary Funds management.
import { PlannedModuleView } from "@/components/dashboard/planned-module-view";

export default function FundsPage() {
  return (
    <PlannedModuleView
      title="Temporary Funds"
      phase="Phase 4"
      summary="Collect dues and purpose-built group funds with transparent targets and visibility."
      capabilities={[
        "Create funds with purpose, optional target (minor units), dates, and visibility",
        "Single-currency enforcement per fund",
        "Contributor payment reference and post-activity mutability locks",
      ]}
    />
  );
}
