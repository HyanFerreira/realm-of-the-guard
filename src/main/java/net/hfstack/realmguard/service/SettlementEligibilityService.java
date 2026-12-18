package net.hfstack.realmguard.service;

import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * Derives settlement-registration eligibility from persistent vanilla reputation and raid statistics.
 */
public final class SettlementEligibilityService {
    public static final int MINIMUM_STANDING = 1;
    public static final int MINIMUM_RAID_VICTORIES = 1;

    public RegistrationEligibility evaluate(ServerPlayerEntity player, BlockPos anchor) {
        Box area = new Box(anchor).expand(SettlementService.PREVIEW_RADIUS);
        int standing = player.getEntityWorld()
                .getEntitiesByClass(VillagerEntity.class, area, VillagerEntity::isAlive)
                .stream()
                .mapToInt(villager -> villager.getReputation(player))
                .sum();
        int raidVictories = player.getStatHandler().getStat(Stats.CUSTOM, Stats.RAID_WIN);
        return new RegistrationEligibility(standing, raidVictories);
    }
}
