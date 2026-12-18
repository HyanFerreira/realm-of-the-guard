package net.hfstack.realmguard.domain.settlement;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LegitimacyHistoryTest {
    @Test
    void appendingEventsUpdatesValueAndKeepsOnlyTheNewestEntries() {
        SettlementRecord settlement = settlement();

        for (int index = 0; index < SettlementRecord.MAXIMUM_LEGITIMACY_HISTORY + 5; index++) {
            settlement = settlement.withLegitimacyEvent(new LegitimacyEventRecord(
                    "trade",
                    1,
                    Math.min(100, 25 + index + 1),
                    index
            ));
        }

        assertEquals(SettlementRecord.MAXIMUM_LEGITIMACY_HISTORY, settlement.legitimacyHistory().size());
        assertEquals(5L, settlement.legitimacyHistory().getFirst().gameTime());
        assertEquals(36L, settlement.legitimacyHistory().getLast().gameTime());
        assertEquals(62, settlement.legitimacy());
        assertEquals(36L, settlement.lastLegitimacyEvent("trade").orElseThrow().gameTime());
    }

    @Test
    void rejectsInvalidEventsAndOversizedDecodedHistory() {
        assertThrows(IllegalArgumentException.class, () -> new LegitimacyEventRecord("", 1, 26, 1));
        assertThrows(IllegalArgumentException.class, () -> new LegitimacyEventRecord("trade", 101, 100, 1));
        assertThrows(IllegalArgumentException.class, () -> new LegitimacyEventRecord("trade", 1, 26, -1));

        List<LegitimacyEventRecord> tooLarge = java.util.stream.LongStream
                .rangeClosed(0, SettlementRecord.MAXIMUM_LEGITIMACY_HISTORY)
                .mapToObj(time -> new LegitimacyEventRecord("trade", 1, 26, time))
                .toList();
        SettlementRecord base = settlement();
        assertThrows(IllegalArgumentException.class, () -> new SettlementRecord(
                base.schemaVersion(), base.id(), base.name(), base.center(), base.ruler(), base.createdAt(),
                base.registrationVillagers(), base.registrationBeds(), base.registrationWorkstations(),
                base.registrationGuards(), base.rulerTitle(), base.legitimacy(), tooLarge
        ));
    }

    private static SettlementRecord settlement() {
        return new SettlementRecord(
                2,
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Oakwatch",
                new BlockPos(0, 64, 0),
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                1200L,
                5,
                7,
                3,
                2,
                SettlementTitle.PROTECTOR,
                25
        );
    }
}
