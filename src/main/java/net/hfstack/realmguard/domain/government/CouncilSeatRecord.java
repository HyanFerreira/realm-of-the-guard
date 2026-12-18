package net.hfstack.realmguard.domain.government;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Uuids;

import java.util.Objects;
import java.util.UUID;

public record CouncilSeatRecord(
        UUID settlementId,
        CouncilRole role,
        UUID residentId,
        UUID appointedBy,
        long appointedAt
) {
    public static final Codec<CouncilSeatRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.CODEC.fieldOf("settlement_id").forGetter(CouncilSeatRecord::settlementId),
            CouncilRole.CODEC.fieldOf("role").forGetter(CouncilSeatRecord::role),
            Uuids.CODEC.fieldOf("resident_id").forGetter(CouncilSeatRecord::residentId),
            Uuids.CODEC.fieldOf("appointed_by").forGetter(CouncilSeatRecord::appointedBy),
            Codec.LONG.fieldOf("appointed_at").forGetter(CouncilSeatRecord::appointedAt)
    ).apply(instance, CouncilSeatRecord::new));

    public CouncilSeatRecord {
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(residentId, "residentId");
        Objects.requireNonNull(appointedBy, "appointedBy");
        if (appointedAt < 0) {
            throw new IllegalArgumentException("Invalid appointment time");
        }
    }
}
