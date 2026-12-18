package net.hfstack.realmguard.service;

import java.util.List;
import java.util.UUID;

public record SettlementMembership(List<UUID> residentIds, List<UUID> guardIds) {
    public SettlementMembership {
        residentIds = List.copyOf(residentIds);
        guardIds = List.copyOf(guardIds);
    }
}
