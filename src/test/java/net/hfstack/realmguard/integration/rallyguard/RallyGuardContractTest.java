package net.hfstack.realmguard.integration.rallyguard;

import net.hfstack.rallyguard.api.RallyGuardApi;
import net.hfstack.rallyguard.api.eligibility.GuardEligibilityDecision;
import net.hfstack.rallyguard.api.eligibility.GuardEligibilityOperation;
import net.hfstack.rallyguard.api.presentation.GuardPresentation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RallyGuardContractTest {
    @Test
    void loadsRequiredRallyApiServices() {
        assertTrue(RallyGuardApi.apiVersion() >= RallyGuardIntegration.REQUIRED_API_VERSION);
        assertNotNull(RallyGuardApi.guardRecruitment());
        assertSame(RallyGuardApi.guardCommands(), RallyGuardIntegration.guardCommands());
        assertEquals(GuardEligibilityOperation.ISSUE_COMMAND, GuardEligibilityOperation.valueOf("ISSUE_COMMAND"));
        assertTrue(GuardEligibilityDecision.allow() instanceof GuardEligibilityDecision.Allow);
        assertTrue(GuardPresentation.empty().rank().isEmpty());
        assertTrue(GuardPresentation.empty().settlement().isEmpty());
        assertDoesNotThrow(RallyGuardIntegration::initialize);
        assertDoesNotThrow(RallyGuardIntegration::initialize);
    }
}
