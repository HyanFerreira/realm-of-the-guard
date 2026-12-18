package net.hfstack.realmguard.network.payload;

import net.hfstack.realmguard.RealmOfTheGuard;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ClearBuildingPreviewS2CPayload() implements CustomPayload {
    public static final ClearBuildingPreviewS2CPayload INSTANCE = new ClearBuildingPreviewS2CPayload();
    public static final Id<ClearBuildingPreviewS2CPayload> ID = new Id<>(RealmOfTheGuard.id("clear_building_preview"));
    public static final PacketCodec<RegistryByteBuf, ClearBuildingPreviewS2CPayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
