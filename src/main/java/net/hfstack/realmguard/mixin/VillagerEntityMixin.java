package net.hfstack.realmguard.mixin;

import net.hfstack.realmguard.service.LegitimacyReason;
import net.hfstack.realmguard.service.LegitimacyService;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.village.TradeOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerEntity.class)
abstract class VillagerEntityMixin {
    private static final LegitimacyService REALMGUARD_LEGITIMACY = new LegitimacyService();

    @Inject(method = "afterUsing", at = @At("TAIL"))
    private void realmguard$afterTrade(TradeOffer offer, CallbackInfo callbackInfo) {
        VillagerEntity villager = (VillagerEntity) (Object) this;
        if (villager.getCustomer() instanceof ServerPlayerEntity player) {
            REALMGUARD_LEGITIMACY.adjustOwnedSettlementForResident(
                    player,
                    villager,
                    LegitimacyReason.RESIDENT_TRADE
            );
        }
    }
}
