package net.hfstack.realmguard.domain.government;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Uuids;

import java.util.Objects;
import java.util.UUID;

public record ActiveDecreeRecord(UUID settlementId, DecreeType type, UUID issuedBy, long issuedAt, long expiresAt) {
    public static final Codec<ActiveDecreeRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.CODEC.fieldOf("settlement_id").forGetter(ActiveDecreeRecord::settlementId),
            DecreeType.CODEC.fieldOf("type").forGetter(ActiveDecreeRecord::type),
            Uuids.CODEC.fieldOf("issued_by").forGetter(ActiveDecreeRecord::issuedBy),
            Codec.LONG.fieldOf("issued_at").forGetter(ActiveDecreeRecord::issuedAt),
            Codec.LONG.fieldOf("expires_at").forGetter(ActiveDecreeRecord::expiresAt)
    ).apply(instance, ActiveDecreeRecord::new));

    public ActiveDecreeRecord {
        Objects.requireNonNull(settlementId, "settlementId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(issuedBy, "issuedBy");
        if (issuedAt < 0 || expiresAt <= issuedAt) {
            throw new IllegalArgumentException("Invalid decree duration");
        }
    }

    public boolean activeAt(long gameTime) {
        return gameTime < expiresAt;
    }
}
