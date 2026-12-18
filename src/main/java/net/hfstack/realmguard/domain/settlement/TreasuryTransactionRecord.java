package net.hfstack.realmguard.domain.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.Objects;
import java.util.UUID;

public record TreasuryTransactionRecord(
        UUID id,
        UUID actorId,
        Identifier itemId,
        int amount,
        String reason,
        long gameTime
) {
    public static final Codec<TreasuryTransactionRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.CODEC.fieldOf("id").forGetter(TreasuryTransactionRecord::id),
            Uuids.CODEC.fieldOf("actor_id").forGetter(TreasuryTransactionRecord::actorId),
            Identifier.CODEC.fieldOf("item_id").forGetter(TreasuryTransactionRecord::itemId),
            Codec.INT.fieldOf("amount").forGetter(TreasuryTransactionRecord::amount),
            Codec.STRING.fieldOf("reason").forGetter(TreasuryTransactionRecord::reason),
            Codec.LONG.fieldOf("game_time").forGetter(TreasuryTransactionRecord::gameTime)
    ).apply(instance, TreasuryTransactionRecord::new));

    public TreasuryTransactionRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(itemId, "itemId");
        reason = Objects.requireNonNull(reason, "reason");
        if (amount == 0 || reason.isBlank() || gameTime < 0) {
            throw new IllegalArgumentException("Invalid treasury transaction");
        }
    }
}
