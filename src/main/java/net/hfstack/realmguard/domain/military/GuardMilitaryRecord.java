package net.hfstack.realmguard.domain.military;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Uuids;

import java.util.Objects;
import java.util.UUID;

public record GuardMilitaryRecord(
        UUID settlementId,
        UUID guardId,
        MilitaryRank rank,
        long enlistedAt,
        int servicePoints,
        int loyalty
) {
    public static final Codec<GuardMilitaryRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.CODEC.fieldOf("settlement_id").forGetter(GuardMilitaryRecord::settlementId),
            Uuids.CODEC.fieldOf("guard_id").forGetter(GuardMilitaryRecord::guardId),
            MilitaryRank.CODEC.fieldOf("rank").forGetter(GuardMilitaryRecord::rank),
            Codec.LONG.fieldOf("enlisted_at").forGetter(GuardMilitaryRecord::enlistedAt),
            Codec.INT.optionalFieldOf("service_points", 0).forGetter(GuardMilitaryRecord::servicePoints),
            Codec.intRange(0, 100).optionalFieldOf("loyalty", 50).forGetter(GuardMilitaryRecord::loyalty)
    ).apply(instance, GuardMilitaryRecord::new));

    public GuardMilitaryRecord {
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(guardId, "guardId");
        Objects.requireNonNull(rank, "rank");
        if (enlistedAt < 0 || servicePoints < 0 || loyalty < 0 || loyalty > 100) {
            throw new IllegalArgumentException("Invalid military record");
        }
    }
}
