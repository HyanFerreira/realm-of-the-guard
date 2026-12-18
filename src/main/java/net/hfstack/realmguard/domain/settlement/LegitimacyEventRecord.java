package net.hfstack.realmguard.domain.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Objects;

public record LegitimacyEventRecord(
        String source,
        int appliedDelta,
        int resultingValue,
        long gameTime
) {
    public static final Codec<LegitimacyEventRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("source").forGetter(LegitimacyEventRecord::source),
            Codec.intRange(-100, 100).fieldOf("applied_delta").forGetter(LegitimacyEventRecord::appliedDelta),
            Codec.intRange(0, 100).fieldOf("resulting_value").forGetter(LegitimacyEventRecord::resultingValue),
            Codec.LONG.fieldOf("game_time").forGetter(LegitimacyEventRecord::gameTime)
    ).apply(instance, LegitimacyEventRecord::new));

    public LegitimacyEventRecord {
        source = Objects.requireNonNull(source, "source");
        if (source.isBlank()) {
            throw new IllegalArgumentException("Legitimacy event source cannot be blank");
        }
        if (appliedDelta < -100 || appliedDelta > 100) {
            throw new IllegalArgumentException("Applied legitimacy delta must be between -100 and 100");
        }
        if (resultingValue < 0 || resultingValue > 100) {
            throw new IllegalArgumentException("Resulting legitimacy must be between 0 and 100");
        }
        if (gameTime < 0) {
            throw new IllegalArgumentException("Legitimacy event game time cannot be negative");
        }
    }
}
