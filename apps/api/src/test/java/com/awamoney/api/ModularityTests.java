// Spring Modulith architecture test verifying acyclic module boundaries across all 12 packages.
package com.awamoney.api;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Enforces strict Spring Modulith package boundaries across all AwaMoney modules.
 */
class ModularityTests {

    private static final Set<String> EXPECTED_MODULES = Set.of(
        "shared",
        "identity",
        "organizations",
        "memberships",
        "funds",
        "ledger",
        "payments",
        "withdrawals",
        "approvals",
        "audit",
        "notifications",
        "reporting"
    );

    @Test
    void verifiesModuleBoundariesAndDiscoversAllModules() {
        ApplicationModules modules = ApplicationModules.of(AwaMoneyApiApplication.class);
        modules.verify();

        Set<String> discovered = modules.stream()
            .map(module -> module.getIdentifier().toString())
            .collect(java.util.stream.Collectors.toSet());

        assertThat(discovered).containsExactlyInAnyOrderElementsOf(EXPECTED_MODULES);
    }
}
