package net.hfstack.realmguard.domain.government;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Uuids;

import java.util.Objects;
import java.util.UUID;

public record ResidentLoyaltyRecord(UUID settlementId, UUID residentId, int value) {
    public static final Codec<ResidentLoyaltyRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.CODEC.fieldOf("settlement_id").forGetter(ResidentLoyaltyRecord::settlementId),
            Uuids.CODEC.fieldOf("resident_id").forGetter(ResidentLoyaltyRecord::residentId),
            Codec.intRange(0, 100).fieldOf("value").forGetter(ResidentLoyaltyRecord::value)
    ).apply(instance, ResidentLoyaltyRecord::new));

    public ResidentLoyaltyRecord {
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(residentId, "residentId");
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException("Loyalty must be between 0 and 100");
        }
    }

    public ResidentLoyaltyRecord adjust(int delta) {
        return new ResidentLoyaltyRecord(settlementId, residentId, (int) Math.clamp((long) value + delta, 0, 100));
    }
}
