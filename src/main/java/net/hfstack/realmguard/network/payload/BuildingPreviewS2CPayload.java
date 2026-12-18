package net.hfstack.realmguard.network.payload;

import net.hfstack.realmguard.RealmOfTheGuard;
import net.hfstack.realmguard.service.building.BuildingPreviewService;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

public record BuildingPreviewS2CPayload(BlockPos min, BlockPos max, int durationTicks) implements CustomPayload {
    public static final Id<BuildingPreviewS2CPayload> ID = new Id<>(RealmOfTheGuard.id("building_preview"));
    public static final PacketCodec<RegistryByteBuf, BuildingPreviewS2CPayload> CODEC = new PacketCodec<>() {
        @Override
        public void encode(RegistryByteBuf buffer, BuildingPreviewS2CPayload value) {
            buffer.writeBlockPos(value.min());
            buffer.writeBlockPos(value.max());
            buffer.writeVarInt(value.durationTicks());
        }

        @Override
        public BuildingPreviewS2CPayload decode(RegistryByteBuf buffer) {
            BlockPos min = buffer.readBlockPos();
            BlockPos max = buffer.readBlockPos();
            int durationTicks = buffer.readVarInt();
            if (durationTicks < 1 || durationTicks > BuildingPreviewService.CONFIRMATION_WINDOW_TICKS) {
                throw new IllegalArgumentException("Invalid building preview duration: " + durationTicks);
            }
            return new BuildingPreviewS2CPayload(min, max, durationTicks);
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
