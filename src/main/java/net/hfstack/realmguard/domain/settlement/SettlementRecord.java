package net.hfstack.realmguard.domain.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;

import java.util.Objects;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record SettlementRecord(
        int schemaVersion,
        UUID id,
        String name,
        BlockPos center,
        UUID ruler,
        long createdAt,
        int registrationVillagers,
        int registrationBeds,
        int registrationWorkstations,
        int registrationGuards,
        SettlementTitle rulerTitle,
        int legitimacy,
        List<LegitimacyEventRecord> legitimacyHistory,
        List<UUID> residentIds,
        List<UUID> guardIds,
        List<TreasuryTransactionRecord> treasuryHistory
) {
    public static final int CURRENT_SCHEMA_VERSION = 5;
    public static final int MAXIMUM_LEGITIMACY_HISTORY = 32;
    public static final int MAXIMUM_MEMBERS_PER_TYPE = 512;
    public static final int MAXIMUM_TREASURY_HISTORY = 32;

    public static final Codec<SettlementRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", CURRENT_SCHEMA_VERSION).forGetter(SettlementRecord::schemaVersion),
            Uuids.CODEC.fieldOf("id").forGetter(SettlementRecord::id),
            Codec.STRING.fieldOf("name").forGetter(SettlementRecord::name),
            BlockPos.CODEC.fieldOf("center").forGetter(SettlementRecord::center),
            Uuids.CODEC.fieldOf("ruler").forGetter(SettlementRecord::ruler),
            Codec.LONG.optionalFieldOf("created_at", 0L).forGetter(SettlementRecord::createdAt),
            Codec.INT.optionalFieldOf("registration_villagers", 0).forGetter(SettlementRecord::registrationVillagers),
            Codec.INT.optionalFieldOf("registration_beds", 0).forGetter(SettlementRecord::registrationBeds),
            Codec.INT.optionalFieldOf("registration_workstations", 0).forGetter(SettlementRecord::registrationWorkstations),
            Codec.INT.optionalFieldOf("registration_guards", 0).forGetter(SettlementRecord::registrationGuards),
            SettlementTitle.CODEC.optionalFieldOf("ruler_title", SettlementTitle.PROTECTOR).forGetter(SettlementRecord::rulerTitle),
            Codec.intRange(0, 100).optionalFieldOf("legitimacy", 25).forGetter(SettlementRecord::legitimacy),
            LegitimacyEventRecord.CODEC.listOf().optionalFieldOf("legitimacy_history", List.of()).forGetter(SettlementRecord::legitimacyHistory),
            Uuids.CODEC.listOf().optionalFieldOf("resident_ids", List.of()).forGetter(SettlementRecord::residentIds),
            Uuids.CODEC.listOf().optionalFieldOf("guard_ids", List.of()).forGetter(SettlementRecord::guardIds),
            TreasuryTransactionRecord.CODEC.listOf().optionalFieldOf("treasury_history", List.of()).forGetter(SettlementRecord::treasuryHistory)
    ).apply(instance, SettlementRecord::new));

    public SettlementRecord(
            int schemaVersion,
            UUID id,
            String name,
            BlockPos center,
            UUID ruler,
            long createdAt,
            int registrationVillagers,
            int registrationBeds,
            int registrationWorkstations,
            int registrationGuards,
            SettlementTitle rulerTitle,
            int legitimacy
    ) {
        this(schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, List.of(), List.of(), List.of(), List.of());
    }

    public SettlementRecord(
            int schemaVersion, UUID id, String name, BlockPos center, UUID ruler, long createdAt,
            int registrationVillagers, int registrationBeds, int registrationWorkstations, int registrationGuards,
            SettlementTitle rulerTitle, int legitimacy, List<LegitimacyEventRecord> legitimacyHistory
    ) {
        this(schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, legitimacyHistory,
                List.of(), List.of(), List.of());
    }

    public SettlementRecord(
            int schemaVersion, UUID id, String name, BlockPos center, UUID ruler, long createdAt,
            int registrationVillagers, int registrationBeds, int registrationWorkstations, int registrationGuards,
            SettlementTitle rulerTitle, int legitimacy, List<LegitimacyEventRecord> legitimacyHistory,
            List<UUID> residentIds, List<UUID> guardIds
    ) {
        this(schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, legitimacyHistory,
                residentIds, guardIds, List.of());
    }

    public SettlementRecord {
        if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported settlement schema version: " + schemaVersion);
        }
        Objects.requireNonNull(id, "id");
        name = Objects.requireNonNull(name, "name");
        center = Objects.requireNonNull(center, "center").toImmutable();
        Objects.requireNonNull(ruler, "ruler");
        Objects.requireNonNull(rulerTitle, "rulerTitle");
        legitimacyHistory = List.copyOf(Objects.requireNonNull(legitimacyHistory, "legitimacyHistory"));
        residentIds = List.copyOf(Objects.requireNonNull(residentIds, "residentIds"));
        guardIds = List.copyOf(Objects.requireNonNull(guardIds, "guardIds"));
        treasuryHistory = List.copyOf(Objects.requireNonNull(treasuryHistory, "treasuryHistory"));
        if (name.isBlank()) {
            throw new IllegalArgumentException("Settlement name cannot be blank");
        }
        if (registrationVillagers < 0 || registrationBeds < 0 || registrationWorkstations < 0 || registrationGuards < 0) {
            throw new IllegalArgumentException("Registration counts cannot be negative");
        }
        if (legitimacy < 0 || legitimacy > 100) {
            throw new IllegalArgumentException("Legitimacy must be between 0 and 100");
        }
        if (legitimacyHistory.size() > MAXIMUM_LEGITIMACY_HISTORY) {
            throw new IllegalArgumentException("Legitimacy history cannot exceed " + MAXIMUM_LEGITIMACY_HISTORY + " events");
        }
        if (residentIds.size() > MAXIMUM_MEMBERS_PER_TYPE || guardIds.size() > MAXIMUM_MEMBERS_PER_TYPE) {
            throw new IllegalArgumentException("Settlement membership exceeds the supported limit");
        }
        if (residentIds.stream().distinct().count() != residentIds.size()
                || guardIds.stream().distinct().count() != guardIds.size()) {
            throw new IllegalArgumentException("Settlement membership IDs must be unique per type");
        }
        if (treasuryHistory.size() > MAXIMUM_TREASURY_HISTORY
                || treasuryHistory.stream().map(TreasuryTransactionRecord::id).distinct().count() != treasuryHistory.size()) {
            throw new IllegalArgumentException("Treasury history is oversized or contains duplicate IDs");
        }
        schemaVersion = CURRENT_SCHEMA_VERSION;
    }

    public SettlementRecord withName(String newName) {
        return new SettlementRecord(
                schemaVersion,
                id,
                newName,
                center,
                ruler,
                createdAt,
                registrationVillagers,
                registrationBeds,
                registrationWorkstations,
                registrationGuards,
                rulerTitle,
                legitimacy,
                legitimacyHistory,
                residentIds,
                guardIds,
                treasuryHistory
        );
    }

    public SettlementRecord withLegitimacy(int newLegitimacy) {
        return new SettlementRecord(
                schemaVersion,
                id,
                name,
                center,
                ruler,
                createdAt,
                registrationVillagers,
                registrationBeds,
                registrationWorkstations,
                registrationGuards,
                rulerTitle,
                newLegitimacy,
                legitimacyHistory,
                residentIds,
                guardIds,
                treasuryHistory
        );
    }

    public SettlementRecord withLegitimacyEvent(LegitimacyEventRecord event) {
        Objects.requireNonNull(event, "event");
        List<LegitimacyEventRecord> updatedHistory = new java.util.ArrayList<>(legitimacyHistory);
        updatedHistory.add(event);
        if (updatedHistory.size() > MAXIMUM_LEGITIMACY_HISTORY) {
            updatedHistory = new java.util.ArrayList<>(updatedHistory.subList(
                    updatedHistory.size() - MAXIMUM_LEGITIMACY_HISTORY,
                    updatedHistory.size()
            ));
        }
        return new SettlementRecord(
                schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, event.resultingValue(), updatedHistory,
                residentIds, guardIds, treasuryHistory
        );
    }

    public Optional<LegitimacyEventRecord> lastLegitimacyEvent(String source) {
        for (int index = legitimacyHistory.size() - 1; index >= 0; index--) {
            LegitimacyEventRecord event = legitimacyHistory.get(index);
            if (event.source().equals(source)) {
                return Optional.of(event);
            }
        }
        return Optional.empty();
    }

    public SettlementRecord withRuler(UUID newRuler) {
        return new SettlementRecord(
                schemaVersion,
                id,
                name,
                center,
                newRuler,
                createdAt,
                registrationVillagers,
                registrationBeds,
                registrationWorkstations,
                registrationGuards,
                rulerTitle,
                legitimacy,
                legitimacyHistory,
                residentIds,
                guardIds,
                treasuryHistory
        );
    }

    public SettlementRecord withCenter(BlockPos newCenter) {
        return new SettlementRecord(
                schemaVersion, id, name, newCenter, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, legitimacyHistory,
                residentIds, guardIds, treasuryHistory
        );
    }

    public SettlementRecord withMembership(List<UUID> newResidentIds, List<UUID> newGuardIds) {
        return new SettlementRecord(
                schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, legitimacyHistory,
                newResidentIds, newGuardIds, treasuryHistory
        );
    }

    public SettlementRecord withTreasuryTransaction(TreasuryTransactionRecord transaction) {
        List<TreasuryTransactionRecord> updated = new java.util.ArrayList<>(treasuryHistory);
        updated.add(Objects.requireNonNull(transaction, "transaction"));
        if (updated.size() > MAXIMUM_TREASURY_HISTORY) {
            updated = new java.util.ArrayList<>(updated.subList(updated.size() - MAXIMUM_TREASURY_HISTORY, updated.size()));
        }
        return new SettlementRecord(
                schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, legitimacyHistory,
                residentIds, guardIds, updated
        );
    }

    public SettlementRecord withoutTreasuryTransaction(UUID transactionId) {
        List<TreasuryTransactionRecord> updated = treasuryHistory.stream()
                .filter(transaction -> !transaction.id().equals(transactionId))
                .toList();
        return new SettlementRecord(
                schemaVersion, id, name, center, ruler, createdAt, registrationVillagers, registrationBeds,
                registrationWorkstations, registrationGuards, rulerTitle, legitimacy, legitimacyHistory,
                residentIds, guardIds, updated
        );
    }
}
