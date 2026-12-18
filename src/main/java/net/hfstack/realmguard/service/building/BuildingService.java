package net.hfstack.realmguard.service.building;

import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.building.BuildingBounds;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.hfstack.realmguard.domain.building.BuildingScanMode;
import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.building.RequirementCount;
import net.hfstack.realmguard.catalog.BlockRequirement;
import net.hfstack.realmguard.catalog.BuildingCatalog;
import net.hfstack.realmguard.catalog.BuildingDefinition;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.hfstack.realmguard.network.RealmNetworking;
import net.hfstack.realmguard.network.payload.BuildingPreviewS2CPayload;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class BuildingService {
    private final SettlementService settlements = new SettlementService();
    private final EnclosedSpaceScanner scanner = new EnclosedSpaceScanner();
    private final BuildingPreviewService previews = new BuildingPreviewService();

    public BuildingScanResult scanAutomatic(ServerPlayerEntity player, Identifier type) {
        BlockPos seed = player.getBlockPos();
        Optional<SettlementRecord> settlement = settlements.nearestOwned(player);
        if (settlement.isEmpty()) {
            return failure(BuildingScanOutcome.NO_SETTLEMENT);
        }
        EnclosedSpaceScanner.Scan scan = scanner.scan(player.getEntityWorld(), seed);
        if (!scan.succeeded()) {
            return failure(scan.outcome());
        }
        return preview(player, settlement.get(), type, scan.bounds(), seed, BuildingScanMode.AUTOMATIC,
                scan.interiorCells(), scan.inspectedBlocks());
    }

    public BuildingScanResult scanManual(
            ServerPlayerEntity player,
            Identifier type,
            BlockPos first,
            BlockPos second
    ) {
        Optional<SettlementRecord> settlement = settlements.nearestOwned(player);
        if (settlement.isEmpty()) {
            return failure(BuildingScanOutcome.NO_SETTLEMENT);
        }
        BuildingBounds bounds = BuildingBounds.between(first, second);
        if (bounds.height() > EnclosedSpaceScanner.MAXIMUM_HEIGHT
                || bounds.volume() > EnclosedSpaceScanner.MAXIMUM_VOLUME) {
            return failure(BuildingScanOutcome.LIMIT_EXCEEDED);
        }
        return preview(player, settlement.get(), type, bounds, first, BuildingScanMode.MANUAL, 0, 0);
    }

    public BuildingScanResult confirm(ServerPlayerEntity player) {
        ServerWorld world = player.getEntityWorld();
        Optional<BuildingScanCandidate> remembered = previews.consume(player.getUuid(), world.getTime());
        if (remembered.isEmpty()) {
            return failure(BuildingScanOutcome.PREVIEW_MISSING);
        }
        BuildingScanCandidate candidate = remembered.get();
        RealmNetworking.clearBuildingPreview(player);
        RealmWorldData current = settlements.data(world);
        Optional<SettlementRecord> settlement = current.byId(candidate.settlementId())
                .filter(record -> record.ruler().equals(player.getUuid()));
        if (settlement.isEmpty()) {
            return failure(BuildingScanOutcome.NOT_RULER);
        }
        BuildingScanOutcome validation = validateBounds(current, settlement.get(), candidate.bounds());
        if (validation != BuildingScanOutcome.SUCCESS) {
            return failure(validation);
        }
        DefinitionValidation definitionValidation = validateDefinition(
                world, candidate.type(), candidate.mode(), candidate.bounds()
        );
        if (definitionValidation.outcome() != BuildingScanOutcome.SUCCESS) {
            return failure(definitionValidation.outcome());
        }

        BuildingRecord building = new BuildingRecord(
                BuildingRecord.CURRENT_SCHEMA_VERSION,
                UUID.randomUUID(),
                candidate.settlementId(),
                candidate.type(),
                candidate.bounds(),
                candidate.anchor(),
                candidate.mode(),
                BuildingStatus.ACTIVE,
                world.getTime(),
                definitionValidation.counts()
        );
        world.setAttached(ModAttachments.REALM_WORLD_DATA, current.addBuilding(building));
        return BuildingScanResult.success(candidate, Text.translatable(
                "message.realmguard.building.registered",
                candidate.type().toString()
        ));
    }

    public boolean cancel(ServerPlayerEntity player) {
        boolean cancelled = previews.cancel(player.getUuid());
        if (cancelled) {
            RealmNetworking.clearBuildingPreview(player);
        }
        return cancelled;
    }

    public List<BuildingRecord> buildings(ServerWorld world, UUID settlementId) {
        return settlements.data(world).buildingsFor(settlementId);
    }

    public Optional<BuildingRecord> revalidate(ServerWorld world, UUID buildingId) {
        RealmWorldData current = settlements.data(world);
        Optional<BuildingRecord> existing = current.buildings().stream()
                .filter(building -> building.id().equals(buildingId))
                .findFirst();
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        BuildingRecord building = existing.get();
        DefinitionValidation validation = validateDefinition(
                world, building.type(), building.scanMode(), building.bounds()
        );
        BuildingStatus status = validation.outcome() == BuildingScanOutcome.SUCCESS
                ? BuildingStatus.ACTIVE
                : BuildingStatus.INOPERABLE;
        BuildingRecord updated = building.withValidation(status, validation.counts());
        if (!updated.equals(building)) {
            world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replaceBuilding(updated));
        }
        return Optional.of(updated);
    }

    private BuildingScanResult preview(
            ServerPlayerEntity player,
            SettlementRecord settlement,
            Identifier type,
            BuildingBounds bounds,
            BlockPos anchor,
            BuildingScanMode mode,
            int interiorCells,
            int inspectedBlocks
    ) {
        RealmWorldData data = settlements.data(player.getEntityWorld());
        BuildingScanOutcome validation = validateBounds(data, settlement, bounds);
        if (validation != BuildingScanOutcome.SUCCESS) {
            return failure(validation);
        }
        DefinitionValidation definitionValidation = validateDefinition(
                player.getEntityWorld(), type, mode, bounds
        );
        if (definitionValidation.outcome() != BuildingScanOutcome.SUCCESS) {
            return failure(definitionValidation.outcome());
        }
        BuildingScanCandidate candidate = new BuildingScanCandidate(
                settlement.id(), type, bounds, anchor, mode, interiorCells, inspectedBlocks,
                player.getEntityWorld().getTime() + BuildingPreviewService.CONFIRMATION_WINDOW_TICKS
        );
        previews.remember(player.getUuid(), candidate);
        RealmNetworking.showBuildingPreview(player, new BuildingPreviewS2CPayload(
                bounds.min(),
                bounds.max(),
                Math.toIntExact(BuildingPreviewService.CONFIRMATION_WINDOW_TICKS)
        ));
        return BuildingScanResult.success(candidate, Text.translatable(
                "message.realmguard.building.preview",
                type.toString(),
                bounds.min().getX(), bounds.min().getY(), bounds.min().getZ(),
                bounds.max().getX(), bounds.max().getY(), bounds.max().getZ(),
                bounds.volume()
        ));
    }

    private static BuildingScanOutcome validateBounds(
            RealmWorldData data,
            SettlementRecord settlement,
            BuildingBounds bounds
    ) {
        if (!withinTerritory(settlement.center(), bounds)) {
            return BuildingScanOutcome.OUTSIDE_TERRITORY;
        }
        if (data.buildings().stream().anyMatch(building -> building.bounds().intersects(bounds))) {
            return BuildingScanOutcome.OVERLAP;
        }
        return BuildingScanOutcome.SUCCESS;
    }

    private static boolean withinTerritory(BlockPos center, BuildingBounds bounds) {
        int radiusSquared = SettlementService.PREVIEW_RADIUS * SettlementService.PREVIEW_RADIUS;
        for (int x : new int[]{bounds.min().getX(), bounds.max().getX()}) {
            for (int y : new int[]{bounds.min().getY(), bounds.max().getY()}) {
                for (int z : new int[]{bounds.min().getZ(), bounds.max().getZ()}) {
                    if (center.getSquaredDistance(new BlockPos(x, y, z)) > radiusSquared) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static DefinitionValidation validateDefinition(
            ServerWorld world,
            Identifier type,
            BuildingScanMode scanMode,
            BuildingBounds bounds
    ) {
        Optional<BuildingDefinition> definitionOptional = BuildingCatalog.INSTANCE.get(type);
        if (definitionOptional.isEmpty()) {
            return DefinitionValidation.failure(BuildingScanOutcome.UNKNOWN_TYPE);
        }
        BuildingDefinition definition = definitionOptional.get();
        if (!definition.scanMode().permits(scanMode)) {
            return DefinitionValidation.failure(BuildingScanOutcome.SCAN_MODE_NOT_ALLOWED);
        }
        if (bounds.volume() < definition.minimumVolume() || bounds.volume() > definition.maximumVolume()) {
            return DefinitionValidation.failure(BuildingScanOutcome.VOLUME_OUT_OF_RANGE);
        }

        List<RequirementCount> counts = new java.util.ArrayList<>();
        boolean fulfilled = true;
        for (BlockRequirement requirement : definition.requirements()) {
            int observed = 0;
            for (BlockPos position : BlockPos.iterate(bounds.min(), bounds.max())) {
                if (requirement.matches(world.getBlockState(position))) {
                    observed++;
                }
            }
            RequirementCount count = new RequirementCount(requirement.key(), requirement.minimum(), observed);
            counts.add(count);
            fulfilled &= count.fulfilled();
        }
        return fulfilled
                ? new DefinitionValidation(BuildingScanOutcome.SUCCESS, List.copyOf(counts))
                : new DefinitionValidation(BuildingScanOutcome.REQUIREMENTS_MISSING, List.copyOf(counts));
    }

    private record DefinitionValidation(BuildingScanOutcome outcome, List<RequirementCount> counts) {
        private static DefinitionValidation failure(BuildingScanOutcome outcome) {
            return new DefinitionValidation(outcome, List.of());
        }
    }

    private static BuildingScanResult failure(BuildingScanOutcome outcome) {
        return BuildingScanResult.failure(outcome, Text.translatable(
                "message.realmguard.building.scan." + outcome.name().toLowerCase(java.util.Locale.ROOT)
        ));
    }
}
