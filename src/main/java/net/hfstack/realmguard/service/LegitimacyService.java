package net.hfstack.realmguard.service;

import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.domain.settlement.LegitimacyEventRecord;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.passive.VillagerEntity;

import java.util.Optional;

public final class LegitimacyService {
    public static final int MINIMUM = 0;
    public static final int MAXIMUM = 100;

    private final SettlementService settlements = new SettlementService();

    public Optional<SettlementRecord> ownedSettlementAt(ServerPlayerEntity ruler, BlockPos position) {
        return settlements.nearest(ruler.getEntityWorld(), position, SettlementService.PREVIEW_RADIUS)
                .filter(settlement -> settlement.ruler().equals(ruler.getUuid()));
    }

    public Optional<LegitimacyChange> adjustOwnedSettlementAt(
            ServerPlayerEntity ruler,
            BlockPos position,
            LegitimacyReason reason
    ) {
        return adjust(ruler, ownedSettlementAt(ruler, position), reason);
    }

    public Optional<LegitimacyChange> adjustOwnedSettlementForResident(
            ServerPlayerEntity ruler,
            VillagerEntity resident,
            LegitimacyReason reason
    ) {
        Optional<SettlementRecord> owned = ownedSettlementAt(ruler, resident.getBlockPos())
                .filter(settlement -> settlement.residentIds().contains(resident.getUuid()));
        return adjust(ruler, owned, reason);
    }

    private Optional<LegitimacyChange> adjust(
            ServerPlayerEntity ruler,
            Optional<SettlementRecord> owned,
            LegitimacyReason reason
    ) {
        if (owned.isEmpty()) {
            return Optional.empty();
        }

        ServerWorld world = ruler.getEntityWorld();
        RealmWorldData currentData = settlements.data(world);
        SettlementRecord current = owned.get();
        long gameTime = world.getTime();
        if (reason.cooldownTicks() > 0 && current.lastLegitimacyEvent(reason.id())
                .filter(event -> gameTime - event.gameTime() < reason.cooldownTicks())
                .isPresent()) {
            return Optional.empty();
        }

        int updatedValue = calculateUpdatedValue(current.legitimacy(), reason.delta());
        int appliedDelta = updatedValue - current.legitimacy();
        SettlementRecord updated = current;
        if (appliedDelta != 0) {
            updated = current.withLegitimacyEvent(new LegitimacyEventRecord(
                    reason.id(),
                    appliedDelta,
                    updatedValue,
                    gameTime
            ));
            world.setAttached(ModAttachments.REALM_WORLD_DATA, currentData.replace(updated));
            ruler.sendMessage(Text.translatable(
                    "message.realmguard.legitimacy.changed",
                    appliedDelta > 0 ? "+" + appliedDelta : Integer.toString(appliedDelta),
                    Text.translatable(reason.translationKey()),
                    updatedValue
            ), false);
        }

        return Optional.of(new LegitimacyChange(
                updated,
                reason.delta(),
                appliedDelta,
                current.legitimacy(),
                updatedValue
        ));
    }

    static int calculateUpdatedValue(int current, int delta) {
        return (int) Math.clamp((long) current + delta, MINIMUM, MAXIMUM);
    }
}
