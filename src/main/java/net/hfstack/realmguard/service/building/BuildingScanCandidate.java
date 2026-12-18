package net.hfstack.realmguard.service.building;

import net.hfstack.realmguard.domain.building.BuildingBounds;
import net.hfstack.realmguard.domain.building.BuildingScanMode;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.Objects;
import java.util.UUID;

public record BuildingScanCandidate(
        UUID settlementId,
        Identifier type,
        BuildingBounds bounds,
        BlockPos anchor,
        BuildingScanMode mode,
        int interiorCells,
        int inspectedBlocks,
        long expiresAtGameTime
) {
    public BuildingScanCandidate {
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(bounds, "bounds");
        anchor = Objects.requireNonNull(anchor, "anchor").toImmutable();
        Objects.requireNonNull(mode, "mode");
        if (interiorCells < 0 || inspectedBlocks < 0 || expiresAtGameTime < 0) {
            throw new IllegalArgumentException("Building scan counters and expiry cannot be negative");
        }
    }
}
