package net.hfstack.realmguard.service;

/**
 * Server-derived progression gates for settlement registration.
 */
public record RegistrationEligibility(int standing, int raidVictories) {
    public RegistrationEligibility {
        if (raidVictories < 0) {
            throw new IllegalArgumentException("Raid victories cannot be negative");
        }
    }

    public boolean hasPositiveStanding() {
        return standing >= SettlementEligibilityService.MINIMUM_STANDING;
    }

    public boolean hasProtectionAchievement() {
        return raidVictories >= SettlementEligibilityService.MINIMUM_RAID_VICTORIES;
    }

    public boolean eligible() {
        return hasPositiveStanding() && hasProtectionAchievement();
    }
}
