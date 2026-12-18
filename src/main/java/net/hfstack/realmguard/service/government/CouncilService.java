package net.hfstack.realmguard.service.government;

import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.government.CouncilRole;
import net.hfstack.realmguard.domain.government.CouncilSeatRecord;
import net.hfstack.realmguard.domain.government.ResidentLoyaltyRecord;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CouncilService {
    public static final Identifier COUNCIL_HALL_TYPE = Identifier.of("realmguard", "council_hall");
    public static final int MINIMUM_COUNCIL_LOYALTY = 50;

    private final SettlementService settlements = new SettlementService();

    public GovernmentResult appoint(ServerPlayerEntity player, CouncilRole role, UUID residentId) {
        Optional<SettlementRecord> owned = settlements.nearestOwned(player);
        if (owned.isEmpty()) {
            return failure("message.realmguard.government.no_settlement");
        }
        var world = player.getEntityWorld();
        var data = settlements.data(world);
        if (data.buildingsFor(owned.get().id()).stream().noneMatch(building ->
                building.status() == BuildingStatus.ACTIVE && building.type().equals(COUNCIL_HALL_TYPE))) {
            return failure("message.realmguard.council.hall_required");
        }
        if (!owned.get().residentIds().contains(residentId)) {
            return failure("message.realmguard.council.not_resident");
        }
        Entity entity = world.getEntity(residentId);
        if (!(entity instanceof VillagerEntity villager) || !villager.isAlive()) {
            return failure("message.realmguard.council.resident_unloaded");
        }
        Identifier professionId = Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().profession().value());
        if (!role.accepts(professionId)) {
            return GovernmentResult.failure(Text.translatable(
                    "message.realmguard.council.wrong_profession", professionId, role.asString()
            ));
        }
        if (data.councilFor(owned.get().id()).stream()
                .anyMatch(seat -> seat.residentId().equals(residentId) && seat.role() != role)) {
            return failure("message.realmguard.council.already_seated");
        }
        int loyalty = data.residentLoyalties().stream()
                .filter(record -> record.residentId().equals(residentId))
                .mapToInt(ResidentLoyaltyRecord::value)
                .findFirst()
                .orElse((int) Math.clamp(50L + villager.getReputation(player), 0, 100));
        if (loyalty < MINIMUM_COUNCIL_LOYALTY) {
            return GovernmentResult.failure(Text.translatable(
                    "message.realmguard.council.loyalty_required", loyalty, MINIMUM_COUNCIL_LOYALTY
            ));
        }
        CouncilSeatRecord seat = new CouncilSeatRecord(
                owned.get().id(), role, residentId, player.getUuid(), world.getTime()
        );
        world.setAttached(ModAttachments.REALM_WORLD_DATA, data.appoint(
                seat, new ResidentLoyaltyRecord(owned.get().id(), residentId, loyalty)
        ));
        return GovernmentResult.success(Text.translatable(
                "message.realmguard.council.appointed", villager.getName(), role.asString(), loyalty
        ));
    }

    public List<CouncilSeatRecord> council(ServerPlayerEntity player) {
        return settlements.nearestOwned(player)
                .map(settlement -> settlements.data(player.getEntityWorld()).councilFor(settlement.id()))
                .orElse(List.of());
    }

    public GovernmentResult opinion(ServerPlayerEntity player, UUID residentId) {
        Optional<SettlementRecord> owned = settlements.nearestOwned(player);
        if (owned.isEmpty()) {
            return failure("message.realmguard.government.no_settlement");
        }
        if (!owned.get().residentIds().contains(residentId)) {
            return failure("message.realmguard.council.not_resident");
        }
        Entity entity = player.getEntityWorld().getEntity(residentId);
        if (!(entity instanceof VillagerEntity villager) || !villager.isAlive()) {
            return failure("message.realmguard.council.resident_unloaded");
        }
        var data = settlements.data(player.getEntityWorld());
        int vanillaReputation = villager.getReputation(player);
        int loyalty = data.residentLoyalties().stream()
                .filter(record -> record.residentId().equals(residentId))
                .mapToInt(ResidentLoyaltyRecord::value)
                .findFirst()
                .orElse((int) Math.clamp(50L + vanillaReputation, 0, 100));
        Identifier professionId = Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().profession().value());
        String need = java.util.Arrays.stream(CouncilRole.values())
                .filter(role -> role.accepts(professionId))
                .findFirst()
                .map(CouncilRole::asString)
                .orElse("general");
        return GovernmentResult.success(Text.translatable(
                "message.realmguard.resident.opinion", villager.getName(), loyalty, vanillaReputation, professionId, need
        ));
    }

    private GovernmentResult failure(String key) {
        return GovernmentResult.failure(Text.translatable(key));
    }
}
