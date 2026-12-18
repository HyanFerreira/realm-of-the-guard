package net.hfstack.realmguard.domain.project;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record SettlementProjectRecord(
        int schemaVersion,
        UUID id,
        UUID settlementId,
        String key,
        Identifier itemId,
        int required,
        int reserved,
        ProjectStatus status,
        UUID createdBy,
        long createdAt
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAXIMUM_KEY_LENGTH = 32;

    public static final Codec<SettlementProjectRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", CURRENT_SCHEMA_VERSION).forGetter(SettlementProjectRecord::schemaVersion),
            Uuids.CODEC.fieldOf("id").forGetter(SettlementProjectRecord::id),
            Uuids.CODEC.fieldOf("settlement_id").forGetter(SettlementProjectRecord::settlementId),
            Codec.STRING.fieldOf("key").forGetter(SettlementProjectRecord::key),
            Identifier.CODEC.fieldOf("item_id").forGetter(SettlementProjectRecord::itemId),
            Codec.INT.fieldOf("required").forGetter(SettlementProjectRecord::required),
            Codec.INT.fieldOf("reserved").forGetter(SettlementProjectRecord::reserved),
            ProjectStatus.CODEC.fieldOf("status").forGetter(SettlementProjectRecord::status),
            Uuids.CODEC.fieldOf("created_by").forGetter(SettlementProjectRecord::createdBy),
            Codec.LONG.fieldOf("created_at").forGetter(SettlementProjectRecord::createdAt)
    ).apply(instance, SettlementProjectRecord::new));

    public SettlementProjectRecord {
        if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported project schema version: " + schemaVersion);
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(settlementId, "settlementId");
        key = normalizeKey(key);
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdBy, "createdBy");
        if (required <= 0 || reserved < 0 || reserved > required || createdAt < 0) {
            throw new IllegalArgumentException("Invalid project progress");
        }
        if (status == ProjectStatus.OPEN && reserved == required) {
            throw new IllegalArgumentException("Fully funded projects cannot remain open");
        }
        if ((status == ProjectStatus.FUNDED || status == ProjectStatus.COMPLETED) && reserved != required) {
            throw new IllegalArgumentException("Funded or completed projects must retain their full reservation");
        }
        if (status == ProjectStatus.CANCELLED && reserved != 0) {
            throw new IllegalArgumentException("Cancelled projects cannot retain funds");
        }
        schemaVersion = CURRENT_SCHEMA_VERSION;
    }

    public static String normalizeKey(String key) {
        String normalized = Objects.requireNonNull(key, "key").strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.length() > MAXIMUM_KEY_LENGTH || !normalized.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid project key");
        }
        return normalized;
    }

    public SettlementProjectRecord withReserved(int newReserved) {
        ProjectStatus newStatus = newReserved == required ? ProjectStatus.FUNDED : ProjectStatus.OPEN;
        return new SettlementProjectRecord(
                schemaVersion, id, settlementId, key, itemId, required, newReserved, newStatus, createdBy, createdAt
        );
    }

    public SettlementProjectRecord completed() {
        return new SettlementProjectRecord(
                schemaVersion, id, settlementId, key, itemId, required, reserved,
                ProjectStatus.COMPLETED, createdBy, createdAt
        );
    }

    public SettlementProjectRecord cancelled() {
        return new SettlementProjectRecord(
                schemaVersion, id, settlementId, key, itemId, required, 0,
                ProjectStatus.CANCELLED, createdBy, createdAt
        );
    }
}
