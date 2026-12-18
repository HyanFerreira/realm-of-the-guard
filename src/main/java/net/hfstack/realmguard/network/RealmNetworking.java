package net.hfstack.realmguard.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.hfstack.realmguard.item.DomainLedgerItem;
import net.hfstack.realmguard.network.payload.ConfirmSettlementRegistrationC2SPayload;
import net.hfstack.realmguard.network.payload.OpenSettlementNamingS2CPayload;
import net.hfstack.realmguard.network.payload.BuildingPreviewS2CPayload;
import net.hfstack.realmguard.network.payload.ClearBuildingPreviewS2CPayload;
import net.minecraft.server.network.ServerPlayerEntity;

public final class RealmNetworking {
    private static boolean initialized;

    private RealmNetworking() {
    }

    public static synchronized void initialize() {
        if (initialized) {
            return;
        }

        PayloadTypeRegistry.playC2S().register(
                ConfirmSettlementRegistrationC2SPayload.ID,
                ConfirmSettlementRegistrationC2SPayload.CODEC
        );
        PayloadTypeRegistry.playS2C().register(
                OpenSettlementNamingS2CPayload.ID,
                OpenSettlementNamingS2CPayload.CODEC
        );
        PayloadTypeRegistry.playS2C().register(BuildingPreviewS2CPayload.ID, BuildingPreviewS2CPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ClearBuildingPreviewS2CPayload.ID, ClearBuildingPreviewS2CPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
                ConfirmSettlementRegistrationC2SPayload.ID,
                (payload, context) -> context.server().execute(() -> DomainLedgerItem.confirmRegistration(
                        context.player(),
                        payload.anchor(),
                        payload.name()
                ))
        );

        initialized = true;
    }

    public static void openSettlementNaming(ServerPlayerEntity player, OpenSettlementNamingS2CPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    public static void showBuildingPreview(ServerPlayerEntity player, BuildingPreviewS2CPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    public static void clearBuildingPreview(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, ClearBuildingPreviewS2CPayload.INSTANCE);
    }
}
