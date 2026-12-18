package net.hfstack.realmguard.domain.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.hfstack.realmguard.domain.project.SettlementProjectRecord;
import net.hfstack.realmguard.domain.government.ActiveDecreeRecord;
import net.hfstack.realmguard.domain.government.CouncilRole;
import net.hfstack.realmguard.domain.government.CouncilSeatRecord;
import net.hfstack.realmguard.domain.government.ResidentLoyaltyRecord;
import net.hfstack.realmguard.domain.military.GuardMilitaryRecord;
import net.hfstack.realmguard.domain.military.SettlementUpkeepRecord;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.HashSet;
import java.util.Set;

public record RealmWorldData(
        int schemaVersion,
        List<SettlementRecord> settlements,
        List<BuildingRecord> buildings,
        List<SettlementProjectRecord> projects,
        List<CouncilSeatRecord> councilSeats,
        List<ResidentLoyaltyRecord> residentLoyalties,
        List<ActiveDecreeRecord> decrees,
        List<GuardMilitaryRecord> militaryRecords,
        List<SettlementUpkeepRecord> upkeepRecords
) {
    public static final int CURRENT_SCHEMA_VERSION = 6;

    public static final Codec<RealmWorldData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema_version", CURRENT_SCHEMA_VERSION).forGetter(RealmWorldData::schemaVersion),
            SettlementRecord.CODEC.listOf().optionalFieldOf("settlements", List.of()).forGetter(RealmWorldData::settlements),
            BuildingRecord.CODEC.listOf().optionalFieldOf("buildings", List.of()).forGetter(RealmWorldData::buildings),
            SettlementProjectRecord.CODEC.listOf().optionalFieldOf("projects", List.of()).forGetter(RealmWorldData::projects),
            CouncilSeatRecord.CODEC.listOf().optionalFieldOf("council_seats", List.of()).forGetter(RealmWorldData::councilSeats),
            ResidentLoyaltyRecord.CODEC.listOf().optionalFieldOf("resident_loyalties", List.of()).forGetter(RealmWorldData::residentLoyalties),
            ActiveDecreeRecord.CODEC.listOf().optionalFieldOf("decrees", List.of()).forGetter(RealmWorldData::decrees),
            GuardMilitaryRecord.CODEC.listOf().optionalFieldOf("military_records", List.of()).forGetter(RealmWorldData::militaryRecords),
            SettlementUpkeepRecord.CODEC.listOf().optionalFieldOf("upkeep_records", List.of()).forGetter(RealmWorldData::upkeepRecords)
    ).apply(instance, RealmWorldData::new));

    public RealmWorldData(int schemaVersion, List<SettlementRecord> settlements) {
        this(schemaVersion, settlements, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public RealmWorldData(int schemaVersion, List<SettlementRecord> settlements, List<BuildingRecord> buildings) {
        this(schemaVersion, settlements, buildings, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public RealmWorldData(
            int schemaVersion,
            List<SettlementRecord> settlements,
            List<BuildingRecord> buildings,
            List<SettlementProjectRecord> projects
    ) {
        this(schemaVersion, settlements, buildings, projects, List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public RealmWorldData(
            int schemaVersion,
            List<SettlementRecord> settlements,
            List<BuildingRecord> buildings,
            List<SettlementProjectRecord> projects,
            List<CouncilSeatRecord> councilSeats,
            List<ResidentLoyaltyRecord> residentLoyalties,
            List<ActiveDecreeRecord> decrees
    ) {
        this(schemaVersion, settlements, buildings, projects, councilSeats, residentLoyalties, decrees, List.of(), List.of());
    }

    public RealmWorldData(
            int schemaVersion, List<SettlementRecord> settlements, List<BuildingRecord> buildings,
            List<SettlementProjectRecord> projects, List<CouncilSeatRecord> councilSeats,
            List<ResidentLoyaltyRecord> residentLoyalties, List<ActiveDecreeRecord> decrees,
            List<GuardMilitaryRecord> militaryRecords
    ) {
        this(schemaVersion, settlements, buildings, projects, councilSeats, residentLoyalties, decrees,
                militaryRecords, List.of());
    }

    public RealmWorldData {
        if (schemaVersion < 1 || schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported realm data schema version: " + schemaVersion);
        }
        settlements = List.copyOf(Objects.requireNonNull(settlements, "settlements"));
        buildings = List.copyOf(Objects.requireNonNull(buildings, "buildings"));
        projects = List.copyOf(Objects.requireNonNull(projects, "projects"));
        councilSeats = List.copyOf(Objects.requireNonNull(councilSeats, "councilSeats"));
        residentLoyalties = List.copyOf(Objects.requireNonNull(residentLoyalties, "residentLoyalties"));
        decrees = List.copyOf(Objects.requireNonNull(decrees, "decrees"));
        militaryRecords = List.copyOf(Objects.requireNonNull(militaryRecords, "militaryRecords"));
        upkeepRecords = List.copyOf(Objects.requireNonNull(upkeepRecords, "upkeepRecords"));
        long uniqueIds = settlements.stream().map(SettlementRecord::id).distinct().count();
        long uniqueCenters = settlements.stream().map(SettlementRecord::center).distinct().count();
        if (uniqueIds != settlements.size() || uniqueCenters != settlements.size()) {
            throw new IllegalArgumentException("Settlement IDs and centers must be unique");
        }
        Set<UUID> assignedResidents = new HashSet<>();
        Set<UUID> assignedGuards = new HashSet<>();
        for (SettlementRecord settlement : settlements) {
            for (UUID residentId : settlement.residentIds()) {
                if (!assignedResidents.add(residentId)) {
                    throw new IllegalArgumentException("A resident cannot belong to multiple settlements");
                }
            }
            for (UUID guardId : settlement.guardIds()) {
                if (!assignedGuards.add(guardId)) {
                    throw new IllegalArgumentException("A guard cannot belong to multiple settlements");
                }
            }
        }
        Set<UUID> buildingIds = new HashSet<>();
        for (BuildingRecord building : buildings) {
            if (!buildingIds.add(building.id())) {
                throw new IllegalArgumentException("Building IDs must be unique");
            }
            if (settlements.stream().noneMatch(settlement -> settlement.id().equals(building.settlementId()))) {
                throw new IllegalArgumentException("Building references an unknown settlement");
            }
        }
        for (int left = 0; left < buildings.size(); left++) {
            for (int right = left + 1; right < buildings.size(); right++) {
                if (buildings.get(left).bounds().intersects(buildings.get(right).bounds())) {
                    throw new IllegalArgumentException("Registered building bounds cannot overlap");
                }
            }
        }
        Set<UUID> projectIds = new HashSet<>();
        Set<String> projectKeys = new HashSet<>();
        for (SettlementProjectRecord project : projects) {
            if (!projectIds.add(project.id())) {
                throw new IllegalArgumentException("Project IDs must be unique");
            }
            if (settlements.stream().noneMatch(settlement -> settlement.id().equals(project.settlementId()))) {
                throw new IllegalArgumentException("Project references an unknown settlement");
            }
            if (!projectKeys.add(project.settlementId() + ":" + project.key())) {
                throw new IllegalArgumentException("Project keys must be unique within a settlement");
            }
        }
        Set<String> councilRoles = new HashSet<>();
        Set<UUID> councilResidents = new HashSet<>();
        for (CouncilSeatRecord seat : councilSeats) {
            SettlementRecord settlement = settlements.stream()
                    .filter(candidate -> candidate.id().equals(seat.settlementId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Council seat references an unknown settlement"));
            if (!settlement.residentIds().contains(seat.residentId())) {
                throw new IllegalArgumentException("Council seat references a non-resident");
            }
            if (!councilRoles.add(seat.settlementId() + ":" + seat.role().asString())) {
                throw new IllegalArgumentException("Council roles must be unique within a settlement");
            }
            if (!councilResidents.add(seat.residentId())) {
                throw new IllegalArgumentException("A resident cannot occupy multiple council seats");
            }
        }
        Set<UUID> loyaltyResidents = new HashSet<>();
        for (ResidentLoyaltyRecord loyalty : residentLoyalties) {
            SettlementRecord settlement = settlements.stream()
                    .filter(candidate -> candidate.id().equals(loyalty.settlementId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Loyalty references an unknown settlement"));
            if (!settlement.residentIds().contains(loyalty.residentId()) || !loyaltyResidents.add(loyalty.residentId())) {
                throw new IllegalArgumentException("Loyalty must reference one unique resident membership");
            }
        }
        Set<UUID> decreeSettlements = new HashSet<>();
        for (ActiveDecreeRecord decree : decrees) {
            if (settlements.stream().noneMatch(settlement -> settlement.id().equals(decree.settlementId()))) {
                throw new IllegalArgumentException("Decree references an unknown settlement");
            }
            if (!decreeSettlements.add(decree.settlementId())) {
                throw new IllegalArgumentException("Only one decree may be active per settlement");
            }
        }
        Set<UUID> rankedGuards = new HashSet<>();
        for (GuardMilitaryRecord military : militaryRecords) {
            SettlementRecord settlement = settlements.stream()
                    .filter(candidate -> candidate.id().equals(military.settlementId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Military record references an unknown settlement"));
            if (!settlement.guardIds().contains(military.guardId()) || !rankedGuards.add(military.guardId())) {
                throw new IllegalArgumentException("Military record must reference one unique settlement guard");
            }
        }
        Set<UUID> upkeepSettlements = new HashSet<>();
        for (SettlementUpkeepRecord upkeep : upkeepRecords) {
            if (settlements.stream().noneMatch(settlement -> settlement.id().equals(upkeep.settlementId()))
                    || !upkeepSettlements.add(upkeep.settlementId())) {
                throw new IllegalArgumentException("Upkeep must reference one unique settlement");
            }
        }
        schemaVersion = CURRENT_SCHEMA_VERSION;
    }

    public static RealmWorldData empty() {
        return new RealmWorldData(CURRENT_SCHEMA_VERSION, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public Optional<SettlementRecord> byId(UUID id) {
        return settlements.stream().filter(settlement -> settlement.id().equals(id)).findFirst();
    }

    public Optional<SettlementRecord> atCenter(BlockPos center) {
        return settlements.stream().filter(settlement -> settlement.center().equals(center)).findFirst();
    }

    public Optional<SettlementRecord> nearest(BlockPos position, double maximumDistance) {
        double maximumSquared = maximumDistance * maximumDistance;
        return settlements.stream()
                .filter(settlement -> settlement.center().getSquaredDistance(position) <= maximumSquared)
                .min((left, right) -> Double.compare(
                        left.center().getSquaredDistance(position),
                        right.center().getSquaredDistance(position)
                ));
    }

    public RealmWorldData add(SettlementRecord settlement) {
        Objects.requireNonNull(settlement, "settlement");
        if (byId(settlement.id()).isPresent() || atCenter(settlement.center()).isPresent()) {
            throw new IllegalArgumentException("Settlement already exists");
        }
        List<SettlementRecord> updated = new ArrayList<>(settlements);
        updated.add(settlement);
        return new RealmWorldData(schemaVersion, updated, buildings, projects, councilSeats, residentLoyalties, decrees, militaryRecords, upkeepRecords);
    }

    public RealmWorldData replace(SettlementRecord settlement) {
        Objects.requireNonNull(settlement, "settlement");
        List<SettlementRecord> updated = new ArrayList<>(settlements.size());
        boolean replaced = false;
        for (SettlementRecord current : settlements) {
            if (current.id().equals(settlement.id())) {
                updated.add(settlement);
                replaced = true;
            } else {
                updated.add(current);
            }
        }
        if (!replaced) {
            throw new IllegalArgumentException("Unknown settlement: " + settlement.id());
        }
        return new RealmWorldData(schemaVersion, updated, buildings, projects, councilSeats, residentLoyalties, decrees, militaryRecords, upkeepRecords);
    }

    public List<BuildingRecord> buildingsFor(UUID settlementId) {
        return buildings.stream().filter(building -> building.settlementId().equals(settlementId)).toList();
    }

    public RealmWorldData addBuilding(BuildingRecord building) {
        Objects.requireNonNull(building, "building");
        List<BuildingRecord> updated = new ArrayList<>(buildings);
        updated.add(building);
        return new RealmWorldData(schemaVersion, settlements, updated, projects, councilSeats, residentLoyalties, decrees, militaryRecords, upkeepRecords);
    }

    public RealmWorldData replaceBuilding(BuildingRecord building) {
        Objects.requireNonNull(building, "building");
        List<BuildingRecord> updated = new ArrayList<>(buildings.size());
        boolean replaced = false;
        for (BuildingRecord current : buildings) {
            if (current.id().equals(building.id())) {
                updated.add(building);
                replaced = true;
            } else {
                updated.add(current);
            }
        }
        if (!replaced) {
            throw new IllegalArgumentException("Unknown building: " + building.id());
        }
        return new RealmWorldData(schemaVersion, settlements, updated, projects, councilSeats, residentLoyalties, decrees, militaryRecords, upkeepRecords);
    }

    public List<SettlementProjectRecord> projectsFor(UUID settlementId) {
        return projects.stream().filter(project -> project.settlementId().equals(settlementId)).toList();
    }

    public Optional<SettlementProjectRecord> project(UUID settlementId, String key) {
        String normalized = SettlementProjectRecord.normalizeKey(key);
        return projects.stream()
                .filter(project -> project.settlementId().equals(settlementId) && project.key().equals(normalized))
                .findFirst();
    }

    public RealmWorldData addProject(SettlementProjectRecord project) {
        Objects.requireNonNull(project, "project");
        List<SettlementProjectRecord> updated = new ArrayList<>(projects);
        updated.add(project);
        return new RealmWorldData(schemaVersion, settlements, buildings, updated, councilSeats, residentLoyalties, decrees, militaryRecords, upkeepRecords);
    }

    public RealmWorldData replaceProject(SettlementProjectRecord project) {
        Objects.requireNonNull(project, "project");
        List<SettlementProjectRecord> updated = new ArrayList<>(projects.size());
        boolean replaced = false;
        for (SettlementProjectRecord current : projects) {
            if (current.id().equals(project.id())) {
                updated.add(project);
                replaced = true;
            } else {
                updated.add(current);
            }
        }
        if (!replaced) {
            throw new IllegalArgumentException("Unknown project: " + project.id());
        }
        return new RealmWorldData(schemaVersion, settlements, buildings, updated, councilSeats, residentLoyalties, decrees, militaryRecords, upkeepRecords);
    }

    public List<CouncilSeatRecord> councilFor(UUID settlementId) {
        return councilSeats.stream().filter(seat -> seat.settlementId().equals(settlementId)).toList();
    }

    public Optional<CouncilSeatRecord> councilSeat(UUID settlementId, CouncilRole role) {
        return councilSeats.stream()
                .filter(seat -> seat.settlementId().equals(settlementId) && seat.role() == role)
                .findFirst();
    }

    public RealmWorldData appoint(CouncilSeatRecord seat, ResidentLoyaltyRecord loyalty) {
        Objects.requireNonNull(seat, "seat");
        Objects.requireNonNull(loyalty, "loyalty");
        List<CouncilSeatRecord> updatedSeats = new ArrayList<>(councilSeats);
        updatedSeats.removeIf(current -> current.settlementId().equals(seat.settlementId()) && current.role() == seat.role());
        updatedSeats.add(seat);
        List<ResidentLoyaltyRecord> updatedLoyalties = new ArrayList<>(residentLoyalties);
        updatedLoyalties.removeIf(current -> current.residentId().equals(loyalty.residentId()));
        updatedLoyalties.add(loyalty);
        return new RealmWorldData(
                schemaVersion, settlements, buildings, projects, updatedSeats, updatedLoyalties, decrees, militaryRecords, upkeepRecords
        );
    }

    public RealmWorldData adjustSettlementLoyalty(UUID settlementId, int delta) {
        List<ResidentLoyaltyRecord> updated = residentLoyalties.stream()
                .map(loyalty -> loyalty.settlementId().equals(settlementId) ? loyalty.adjust(delta) : loyalty)
                .toList();
        return new RealmWorldData(schemaVersion, settlements, buildings, projects, councilSeats, updated, decrees, militaryRecords, upkeepRecords);
    }

    public Optional<ActiveDecreeRecord> activeDecree(UUID settlementId, long gameTime) {
        return decrees.stream()
                .filter(decree -> decree.settlementId().equals(settlementId) && decree.activeAt(gameTime))
                .findFirst();
    }

    public RealmWorldData issueDecree(ActiveDecreeRecord decree) {
        List<ActiveDecreeRecord> updated = new ArrayList<>(decrees);
        updated.removeIf(current -> current.settlementId().equals(decree.settlementId()));
        updated.add(decree);
        return new RealmWorldData(
                schemaVersion, settlements, buildings, projects, councilSeats, residentLoyalties, updated, militaryRecords, upkeepRecords
        );
    }

    public Optional<GuardMilitaryRecord> militaryRecord(UUID guardId) {
        return militaryRecords.stream().filter(record -> record.guardId().equals(guardId)).findFirst();
    }

    public RealmWorldData enlist(GuardMilitaryRecord record) {
        Objects.requireNonNull(record, "record");
        List<GuardMilitaryRecord> updated = new ArrayList<>(militaryRecords);
        updated.removeIf(current -> current.guardId().equals(record.guardId()));
        updated.add(record);
        return new RealmWorldData(
                schemaVersion, settlements, buildings, projects, councilSeats, residentLoyalties, decrees, updated, upkeepRecords
        );
    }

    public Optional<SettlementUpkeepRecord> upkeep(UUID settlementId) {
        return upkeepRecords.stream().filter(record -> record.settlementId().equals(settlementId)).findFirst();
    }

    public RealmWorldData recordUpkeep(SettlementUpkeepRecord record) {
        List<SettlementUpkeepRecord> updated = new ArrayList<>(upkeepRecords);
        updated.removeIf(current -> current.settlementId().equals(record.settlementId()));
        updated.add(record);
        return new RealmWorldData(
                schemaVersion, settlements, buildings, projects, councilSeats, residentLoyalties, decrees,
                militaryRecords, updated
        );
    }
}
