package net.hfstack.realmguard.service.building;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BuildingValidationService {
    public static final long AUDIT_INTERVAL_TICKS = 200L;
    public static final int MAXIMUM_BUILDINGS_PER_AUDIT = 4;
    private static final Map<RegistryKey<World>, Integer> CURSORS = new ConcurrentHashMap<>();

    private BuildingValidationService() {
    }

    public static void register() {
        BuildingService buildings = new BuildingService();
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % AUDIT_INTERVAL_TICKS != 0) {
                return;
            }
            List<BuildingRecord> records = new net.hfstack.realmguard.service.SettlementService()
                    .data(world).buildings();
            if (records.isEmpty()) {
                CURSORS.remove(world.getRegistryKey());
                return;
            }
            int cursor = Math.floorMod(CURSORS.getOrDefault(world.getRegistryKey(), 0), records.size());
            int auditCount = Math.min(MAXIMUM_BUILDINGS_PER_AUDIT, records.size());
            for (int offset = 0; offset < auditCount; offset++) {
                buildings.revalidate(world, records.get((cursor + offset) % records.size()).id());
            }
            CURSORS.put(world.getRegistryKey(), (cursor + auditCount) % records.size());
        });
    }
}
