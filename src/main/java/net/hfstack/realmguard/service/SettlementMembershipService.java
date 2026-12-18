package net.hfstack.realmguard.service;

import dev.sterner.guardvillagers.common.entity.GuardEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class SettlementMembershipService {
    public static final long SYNCHRONIZATION_INTERVAL_TICKS = 200L;

    public static void registerSynchronization() {
        SettlementMembershipService service = new SettlementMembershipService();
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % SYNCHRONIZATION_INTERVAL_TICKS == 0) {
                service.synchronizeLoadedMembers(world);
            }
        });
    }

    public SettlementMembership capture(ServerWorld world, BlockPos center) {
        Box area = new Box(center).expand(SettlementService.PREVIEW_RADIUS);
        List<UUID> residents = world.getEntitiesByClass(VillagerEntity.class, area, VillagerEntity::isAlive)
                .stream().map(VillagerEntity::getUuid).sorted().toList();
        List<UUID> guards = world.getEntitiesByClass(GuardEntity.class, area, GuardEntity::isAlive)
                .stream().map(GuardEntity::getUuid).sorted().toList();
        return new SettlementMembership(residents, guards);
    }

    public void synchronizeLoadedMembers(ServerWorld world) {
        RealmWorldData current = world.getAttachedOrCreate(ModAttachments.REALM_WORLD_DATA);
        if (current.settlements().isEmpty()) {
            return;
        }

        Map<UUID, UUID> residentOwners = owners(current, true);
        Map<UUID, UUID> guardOwners = owners(current, false);
        RealmWorldData updatedData = current;
        boolean changed = false;

        for (SettlementRecord original : current.settlements()) {
            Set<UUID> residents = new LinkedHashSet<>(original.residentIds());
            Set<UUID> guards = new LinkedHashSet<>(original.guardIds());
            Box area = new Box(original.center()).expand(SettlementService.PREVIEW_RADIUS);

            world.getEntitiesByClass(VillagerEntity.class, area, VillagerEntity::isAlive).stream()
                    .filter(entity -> belongsNearest(current, original, entity.getBlockPos()))
                    .map(VillagerEntity::getUuid)
                    .filter(id -> !residentOwners.containsKey(id))
                    .limit(Math.max(0, SettlementRecord.MAXIMUM_MEMBERS_PER_TYPE - residents.size()))
                    .forEach(id -> {
                        residents.add(id);
                        residentOwners.put(id, original.id());
                    });

            world.getEntitiesByClass(GuardEntity.class, area, GuardEntity::isAlive).stream()
                    .filter(entity -> belongsNearest(current, original, entity.getBlockPos()))
                    .map(GuardEntity::getUuid)
                    .filter(id -> !guardOwners.containsKey(id))
                    .limit(Math.max(0, SettlementRecord.MAXIMUM_MEMBERS_PER_TYPE - guards.size()))
                    .forEach(id -> {
                        guards.add(id);
                        guardOwners.put(id, original.id());
                    });

            if (residents.size() != original.residentIds().size() || guards.size() != original.guardIds().size()) {
                SettlementRecord updated = original.withMembership(sorted(residents), sorted(guards));
                updatedData = updatedData.replace(updated);
                changed = true;
            }
        }

        if (changed) {
            world.setAttached(ModAttachments.REALM_WORLD_DATA, updatedData);
        }
    }

    public Optional<SettlementRecord> assignGuardAt(ServerWorld world, UUID guardId, UUID rulerId, BlockPos position) {
        RealmWorldData current = world.getAttachedOrCreate(ModAttachments.REALM_WORLD_DATA);
        Optional<SettlementRecord> existing = current.settlements().stream()
                .filter(settlement -> settlement.guardIds().contains(guardId))
                .findFirst();
        if (existing.isPresent()) {
            return existing;
        }
        Optional<SettlementRecord> nearest = current.nearest(position, SettlementService.PREVIEW_RADIUS)
                .filter(settlement -> settlement.ruler().equals(rulerId));
        if (nearest.isEmpty() || nearest.get().guardIds().size() >= SettlementRecord.MAXIMUM_MEMBERS_PER_TYPE) {
            return Optional.empty();
        }
        SettlementRecord settlement = nearest.get();
        List<UUID> guards = new ArrayList<>(settlement.guardIds());
        guards.add(guardId);
        SettlementRecord updated = settlement.withMembership(settlement.residentIds(), sorted(guards));
        world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replace(updated));
        return Optional.of(updated);
    }

    private static boolean belongsNearest(RealmWorldData data, SettlementRecord settlement, BlockPos position) {
        return data.nearest(position, SettlementService.PREVIEW_RADIUS)
                .map(nearest -> nearest.id().equals(settlement.id()))
                .orElse(false);
    }

    private static Map<UUID, UUID> owners(RealmWorldData data, boolean residents) {
        Map<UUID, UUID> owners = new HashMap<>();
        for (SettlementRecord settlement : data.settlements()) {
            List<UUID> ids = residents ? settlement.residentIds() : settlement.guardIds();
            ids.forEach(id -> owners.put(id, settlement.id()));
        }
        return owners;
    }

    private static List<UUID> sorted(java.util.Collection<UUID> ids) {
        return ids.stream().sorted(Comparator.naturalOrder()).toList();
    }
}
