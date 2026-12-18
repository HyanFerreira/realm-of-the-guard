package net.hfstack.realmguard.domain.project;

import com.google.gson.JsonElement;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettlementProjectRecordTest {
    private static final UUID SETTLEMENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID RULER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void projectProgressAndWorldCodecRoundTrip() {
        SettlementProjectRecord open = project("West_Wall", 8, 3, ProjectStatus.OPEN);
        SettlementProjectRecord funded = open.withReserved(8);
        SettlementProjectRecord completed = funded.completed();
        RealmWorldData data = RealmWorldData.empty().add(settlement()).addProject(completed);

        JsonElement encoded = RealmWorldData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        RealmWorldData decoded = RealmWorldData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

        assertEquals("west_wall", open.key());
        assertEquals(ProjectStatus.FUNDED, funded.status());
        assertEquals(ProjectStatus.COMPLETED, decoded.projects().getFirst().status());
        assertEquals(RealmWorldData.CURRENT_SCHEMA_VERSION, decoded.schemaVersion());
    }

    @Test
    void rejectsInvalidStatesAndDuplicateSettlementKeys() {
        assertThrows(IllegalArgumentException.class, () -> project("bad key", 8, 0, ProjectStatus.OPEN));
        assertThrows(IllegalArgumentException.class, () -> project("wall", 8, 8, ProjectStatus.OPEN));
        assertThrows(IllegalArgumentException.class, () -> project("wall", 8, 3, ProjectStatus.FUNDED));

        RealmWorldData data = RealmWorldData.empty().add(settlement()).addProject(project("wall", 8, 0, ProjectStatus.OPEN));
        assertThrows(IllegalArgumentException.class, () -> data.addProject(project("WALL", 4, 0, ProjectStatus.OPEN)));
    }

    private SettlementProjectRecord project(String key, int required, int reserved, ProjectStatus status) {
        return new SettlementProjectRecord(
                SettlementProjectRecord.CURRENT_SCHEMA_VERSION,
                UUID.randomUUID(),
                SETTLEMENT_ID,
                key,
                Identifier.of("minecraft", "emerald"),
                required,
                reserved,
                status,
                RULER_ID,
                100
        );
    }

    private SettlementRecord settlement() {
        return new SettlementRecord(
                SettlementRecord.CURRENT_SCHEMA_VERSION,
                SETTLEMENT_ID,
                "Oakwatch",
                new BlockPos(0, 64, 0),
                RULER_ID,
                1,
                1,
                1,
                1,
                0,
                SettlementTitle.PROTECTOR,
                25
        );
    }
}
