package net.hfstack.realmguard.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.hfstack.realmguard.service.LegitimacyService;
import net.hfstack.realmguard.service.LegitimacyReason;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class LegitimacyEvents {
    private static final LegitimacyService LEGITIMACY = new LegitimacyService();

    private LegitimacyEvents() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
            if (!(entity instanceof VillagerEntity villager) || blocked || damage <= 0) {
                return;
            }
            ServerPlayerEntity attacker = serverPlayer(source.getAttacker());
            if (attacker != null) {
                LEGITIMACY.adjustOwnedSettlementForResident(
                        attacker,
                        villager,
                        LegitimacyReason.RESIDENT_DAMAGED
                );
            }
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed, source) -> {
            ServerPlayerEntity player = serverPlayer(killer);
            if (player == null) {
                return;
            }
            if (killed instanceof VillagerEntity) {
                LEGITIMACY.adjustOwnedSettlementForResident(
                        player,
                        (VillagerEntity) killed,
                        LegitimacyReason.RESIDENT_KILLED
                );
            } else if (killed instanceof RaiderEntity) {
                LEGITIMACY.adjustOwnedSettlementAt(
                        player,
                        killed.getBlockPos(),
                        LegitimacyReason.RAIDER_KILLED
                );
            }
        });
    }

    private static ServerPlayerEntity serverPlayer(Entity entity) {
        return entity instanceof ServerPlayerEntity player ? player : null;
    }
}
