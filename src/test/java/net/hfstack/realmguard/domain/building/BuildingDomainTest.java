package net.hfstack.realmguard.domain.building;

import com.mojang.serialization.JsonOps;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.domain.settlement.SettlementTitle;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingDomainTest {
    private static final UUID SETTLEMENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Test
    void boundsNormalizeMeasureAndDetectOverlap() {
        BuildingBounds bounds = BuildingBounds.between(new BlockPos(4, 5, 6), new BlockPos(1, 2, 3));

        assertEquals(new BlockPos(1, 2, 3), bounds.min());
        assertEquals(new BlockPos(4, 5, 6), bounds.max());
        assertEquals(64L, bounds.volume());
        assertTrue(bounds.contains(new BlockPos(2, 3, 4)));
        assertTrue(bounds.intersects(BuildingBounds.between(new BlockPos(4, 5, 6), new BlockPos(7, 8, 9))));
        assertFalse(bounds.intersects(BuildingBounds.between(new BlockPos(5, 6, 7), new BlockPos(7, 8, 9))));
    }

    @Test
    void worldCodecPersistsBuildingsAndRejectsOverlap() {
        SettlementRecord settlement = settlement();
        BuildingRecord warehouse = building(
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                new BlockPos(2, 64, 2),
                new BlockPos(6, 68, 6)
        );
        RealmWorldData data = RealmWorldData.empty().add(settlement).addBuilding(warehouse);

        RealmWorldData decoded = RealmWorldData.CODEC.parse(
                JsonOps.INSTANCE,
                RealmWorldData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow()
        ).getOrThrow();

        assertEquals(data, decoded);
        assertEquals(List.of(warehouse), decoded.buildingsFor(SETTLEMENT_ID));

        BuildingRecord overlap = building(
                UUID.fromString("44444444-4444-4444-4444-444444444444"),
                new BlockPos(6, 68, 6),
                new BlockPos(8, 70, 8)
        );
        assertThrows(IllegalArgumentException.class, () -> data.addBuilding(overlap));
    }

    private static SettlementRecord settlement() {
        return new SettlementRecord(
                4,
                SETTLEMENT_ID,
                "Oakwatch",
                new BlockPos(0, 64, 0),
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                1200L,
                5, 7, 3, 2,
                SettlementTitle.PROTECTOR,
                25
        );
    }

    private static BuildingRecord building(UUID id, BlockPos min, BlockPos max) {
        BuildingBounds bounds = BuildingBounds.between(min, max);
        return new BuildingRecord(
                1, id, SETTLEMENT_ID, Identifier.of("realmguard", "warehouse"), bounds, min,
                BuildingScanMode.MANUAL, BuildingStatus.ACTIVE, 1200L
        );
    }
}
