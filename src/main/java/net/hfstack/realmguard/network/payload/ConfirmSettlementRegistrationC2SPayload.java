package net.hfstack.realmguard.network.payload;

import net.hfstack.realmguard.RealmOfTheGuard;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/**
 * Client intent to confirm a previewed bell and choose its settlement name.
 */
public record ConfirmSettlementRegistrationC2SPayload(BlockPos anchor, String name) implements CustomPayload {
    public static final Id<ConfirmSettlementRegistrationC2SPayload> ID =
            new Id<>(Identifier.of(RealmOfTheGuard.MOD_ID, "confirm_settlement_registration"));

    public static final PacketCodec<RegistryByteBuf, ConfirmSettlementRegistrationC2SPayload> CODEC =
            new PacketCodec<>() {
                @Override
                public void encode(RegistryByteBuf buf, ConfirmSettlementRegistrationC2SPayload value) {
                    buf.writeBlockPos(value.anchor());
                    buf.writeString(value.name(), SettlementService.MAXIMUM_NAME_LENGTH);
                }

                @Override
                public ConfirmSettlementRegistrationC2SPayload decode(RegistryByteBuf buf) {
                    return new ConfirmSettlementRegistrationC2SPayload(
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
