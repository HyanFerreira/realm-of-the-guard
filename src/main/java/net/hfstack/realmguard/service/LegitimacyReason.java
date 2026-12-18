package net.hfstack.realmguard.service;

public enum LegitimacyReason {
    RESIDENT_TRADE("resident_trade", "reason.realmguard.legitimacy.resident_trade", 1, 600),
    RAID_VICTORY("raid_victory", "reason.realmguard.legitimacy.raid_victory", 10, 12_000),
    RESIDENT_CURED("resident_cured", "reason.realmguard.legitimacy.resident_cured", 5, 0),
    RAIDER_KILLED("raider_killed", "reason.realmguard.legitimacy.raider_killed", 1, 0),
    GUARD_RECRUITED("guard_recruited", "reason.realmguard.legitimacy.guard_recruited", 2, 0),
    RESIDENT_DAMAGED("resident_damaged", "reason.realmguard.legitimacy.resident_damaged", -2, 0),
    RESIDENT_KILLED("resident_killed", "reason.realmguard.legitimacy.resident_killed", -15, 0);

    private final String id;
    private final String translationKey;
    private final int delta;
    private final long cooldownTicks;

    LegitimacyReason(String id, String translationKey, int delta, long cooldownTicks) {
        this.id = id;
        this.translationKey = translationKey;
        this.delta = delta;
        this.cooldownTicks = cooldownTicks;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return translationKey;
    }

    public int delta() {
        return delta;
    }

    public long cooldownTicks() {
        return cooldownTicks;
    }
}
