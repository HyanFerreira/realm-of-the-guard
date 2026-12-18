package net.hfstack.realmguard.mixin;

import net.hfstack.realmguard.service.LegitimacyReason;
import net.hfstack.realmguard.service.LegitimacyService;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.UUID;

@Mixin(Raid.class)
abstract class RaidMixin {
    private static final LegitimacyService REALMGUARD_LEGITIMACY = new LegitimacyService();

    @Shadow
    private Set<UUID> heroesOfTheVillage;

    @Shadow
    private BlockPos center;

    @Unique
    private boolean realmguard$victoryProcessed;

    @Inject(method = "tick", at = @At("TAIL"))
    private void realmguard$afterTick(ServerWorld world, CallbackInfo callbackInfo) {
        Raid raid = (Raid) (Object) this;
        if (realmguard$victoryProcessed || !raid.hasWon()) {
            return;
        }
        realmguard$victoryProcessed = true;
        for (UUID heroId : heroesOfTheVillage) {
            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(heroId);
            if (player != null && player.getEntityWorld() == world) {
                REALMGUARD_LEGITIMACY.adjustOwnedSettlementAt(
                        player,
                        center,
                        LegitimacyReason.RAID_VICTORY
                );
            }
        }
    }
}
