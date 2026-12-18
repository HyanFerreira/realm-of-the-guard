package net.hfstack.realmguard.network.payload;

import net.hfstack.realmguard.RealmOfTheGuard;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/**
 * Server-authorized request to open the settlement naming screen.
 */
public record OpenSettlementNamingS2CPayload(BlockPos anchor, String suggestedName) implements CustomPayload {
    public static final Id<OpenSettlementNamingS2CPayload> ID =
            new Id<>(Identifier.of(RealmOfTheGuard.MOD_ID, "open_settlement_naming"));

    public static final PacketCodec<RegistryByteBuf, OpenSettlementNamingS2CPayload> CODEC =
            new PacketCodec<>() {
                @Override
                public void encode(RegistryByteBuf buf, OpenSettlementNamingS2CPayload value) {
                    buf.writeBlockPos(value.anchor());
                    buf.writeString(value.suggestedName(), SettlementService.MAXIMUM_NAME_LENGTH);
                }

                @Override
                public OpenSettlementNamingS2CPayload decode(RegistryByteBuf buf) {
                    return new OpenSettlementNamingS2CPayload(
                            buf.readBlockPos(),
                            buf.readString(SettlementService.MAXIMUM_NAME_LENGTH)
                    );
                }
            };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
