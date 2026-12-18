package net.hfstack.realmguard.service.military;

import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.domain.government.DecreeType;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

public final class MilitaryCapacityService {
    public static final Identifier BARRACKS_TYPE = Identifier.of("realmguard", "barracks");
    public static final int SLOTS_PER_BARRACKS = 4;
    public static final int RESIDENTS_PER_GUARD = 2;
    public static final int MILITARY_SERVICE_BONUS = 2;

    private final SettlementService settlements = new SettlementService();

    public int capacity(ServerWorld world, SettlementRecord settlement) {
        long activeBarracks = settlements.data(world).buildingsFor(settlement.id()).stream()
                .filter(building -> building.status() == BuildingStatus.ACTIVE)
                .filter(building -> building.type().equals(BARRACKS_TYPE))
                .count();
        int infrastructureCapacity = Math.toIntExact(Math.min(
                Integer.MAX_VALUE / SLOTS_PER_BARRACKS,
                activeBarracks
        )) * SLOTS_PER_BARRACKS;
        if (settlements.data(world).activeDecree(settlement.id(), world.getTime())
                .filter(decree -> decree.type() == DecreeType.MILITARY_SERVICE)
                .isPresent()) {
            infrastructureCapacity = Math.addExact(infrastructureCapacity, MILITARY_SERVICE_BONUS);
        }
        int populationCapacity = settlement.residentIds().size() / RESIDENTS_PER_GUARD;
        return Math.min(infrastructureCapacity, populationCapacity);
    }

    public boolean hasAvailableSlot(ServerWorld world, SettlementRecord settlement) {
        return settlement.guardIds().size() < capacity(world, settlement);
    }
}
