package net.hfstack.realmguard.domain.military;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Uuids;

import java.util.Objects;
import java.util.UUID;

public record SettlementUpkeepRecord(UUID settlementId, long processedAt, boolean paid) {
    public static final Codec<SettlementUpkeepRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.CODEC.fieldOf("settlement_id").forGetter(SettlementUpkeepRecord::settlementId),
            Codec.LONG.fieldOf("processed_at").forGetter(SettlementUpkeepRecord::processedAt),
            Codec.BOOL.fieldOf("paid").forGetter(SettlementUpkeepRecord::paid)
    ).apply(instance, SettlementUpkeepRecord::new));

    public SettlementUpkeepRecord {
        Objects.requireNonNull(settlementId, "settlementId");
        if (processedAt < 0) {
            throw new IllegalArgumentException("Invalid upkeep time");
        }
    }
}
