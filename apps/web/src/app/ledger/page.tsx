// Planned Phase 5 route shell for Double-Entry Ledger and Balances.
import { PlannedModuleView } from "@/components/dashboard/planned-module-view";

export default function LedgerPage() {
  return (
    <PlannedModuleView
      title="Ledger & Balances"
      phase="Phase 5"
      summary="Immutable double-entry journal tracking settled, reserved, and available funds."
      capabilities={[
        "Immutable double-entry journal transactions and entries",
        "Integer minor units (kobo) with zero floating-point math",
        "Derived balances separating settled, reserved, and available funds",
      ]}
    />
  );
}
