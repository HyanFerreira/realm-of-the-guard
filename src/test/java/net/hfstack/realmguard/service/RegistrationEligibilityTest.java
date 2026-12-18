package net.hfstack.realmguard.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationEligibilityTest {
    @Test
    void requiresPositiveStandingAndRaidVictory() {
        assertFalse(new RegistrationEligibility(0, 0).eligible());
        assertFalse(new RegistrationEligibility(1, 0).eligible());
        assertFalse(new RegistrationEligibility(0, 1).eligible());
        assertTrue(new RegistrationEligibility(1, 1).eligible());
    }

    @Test
    void acceptsHigherProgressAndRejectsNegativeRaidCounts() {
        assertTrue(new RegistrationEligibility(25, 3).eligible());
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> new RegistrationEligibility(1, -1)
        );
    }
}
