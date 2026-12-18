package net.hfstack.realmguard.domain.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;

import java.util.Objects;
import java.util.UUID;
import java.util.List;

public record BuildingRecord(
        int schemaVersion,
        UUID id,
        UUID settlementId,
        Identifier type,
        BuildingBounds bounds,
        BlockPos anchor,
        BuildingScanMode scanMode,
        BuildingStatus status,
        long registeredAt,
        List<RequirementCount> requirements
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public static final Codec<BuildingRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", CURRENT_SCHEMA_VERSION).forGetter(BuildingRecord::schemaVersion),
            Uuids.CODEC.fieldOf("id").forGetter(BuildingRecord::id),
            Uuids.CODEC.fieldOf("settlement_id").forGetter(BuildingRecord::settlementId),
            Identifier.CODEC.fieldOf("type").forGetter(BuildingRecord::type),
            BuildingBounds.CODEC.fieldOf("bounds").forGetter(BuildingRecord::bounds),
            BlockPos.CODEC.fieldOf("anchor").forGetter(BuildingRecord::anchor),
            BuildingScanMode.CODEC.fieldOf("scan_mode").forGetter(BuildingRecord::scanMode),
            BuildingStatus.CODEC.optionalFieldOf("status", BuildingStatus.ACTIVE).forGetter(BuildingRecord::status),
            Codec.LONG.optionalFieldOf("registered_at", 0L).forGetter(BuildingRecord::registeredAt),
            RequirementCount.CODEC.listOf().optionalFieldOf("requirements", List.of()).forGetter(BuildingRecord::requirements)
    ).apply(instance, BuildingRecord::new));

    public BuildingRecord(
            int schemaVersion, UUID id, UUID settlementId, Identifier type, BuildingBounds bounds,
            BlockPos anchor, BuildingScanMode scanMode, BuildingStatus status, long registeredAt
    ) {
        this(schemaVersion, id, settlementId, type, bounds, anchor, scanMode, status, registeredAt, List.of());
    }

    public BuildingRecord {
        if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported building schema version: " + schemaVersion);
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(bounds, "bounds");
        anchor = Objects.requireNonNull(anchor, "anchor").toImmutable();
        Objects.requireNonNull(scanMode, "scanMode");
        Objects.requireNonNull(status, "status");
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        if (!bounds.contains(anchor)) {
            throw new IllegalArgumentException("Building anchor must be inside its bounds");
        }
        if (registeredAt < 0) {
            throw new IllegalArgumentException("Building registration time cannot be negative");
        }
        schemaVersion = CURRENT_SCHEMA_VERSION;
    }

    public BuildingRecord withStatus(BuildingStatus newStatus) {
        return new BuildingRecord(
                schemaVersion, id, settlementId, type, bounds, anchor, scanMode, newStatus, registeredAt, requirements
        );
    }

    public BuildingRecord withValidation(BuildingStatus newStatus, List<RequirementCount> newRequirements) {
        return new BuildingRecord(
                schemaVersion, id, settlementId, type, bounds, anchor, scanMode, newStatus, registeredAt,
                newRequirements
        );
    }
}
