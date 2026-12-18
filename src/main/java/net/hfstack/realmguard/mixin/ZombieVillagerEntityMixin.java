package net.hfstack.realmguard.mixin;

import net.hfstack.realmguard.service.LegitimacyReason;
import net.hfstack.realmguard.service.LegitimacyService;
import net.minecraft.entity.mob.ZombieVillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ZombieVillagerEntity.class)
abstract class ZombieVillagerEntityMixin {
    private static final LegitimacyService REALMGUARD_LEGITIMACY = new LegitimacyService();

    @Shadow
    private UUID converter;

    @Inject(method = "finishConversion", at = @At("TAIL"))
    private void realmguard$afterConversion(ServerWorld world, CallbackInfo callbackInfo) {
        if (converter == null) {
            return;
        }
        ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(converter);
        if (player != null && player.getEntityWorld() == world) {
            ZombieVillagerEntity zombieVillager = (ZombieVillagerEntity) (Object) this;
            REALMGUARD_LEGITIMACY.adjustOwnedSettlementAt(
                    player,
                    zombieVillager.getBlockPos(),
                    LegitimacyReason.RESIDENT_CURED
            );
        }
    }
}
