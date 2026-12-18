package net.hfstack.realmguard.domain.government;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.domain.settlement.SettlementTitle;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GovernmentDomainTest {
    private static final UUID SETTLEMENT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID RULER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID RESIDENT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    void councilLoyaltyAndDecreeSurviveWorldCodec() {
        RealmWorldData data = RealmWorldData.empty().add(settlement());
        data = data.appoint(
                new CouncilSeatRecord(SETTLEMENT_ID, CouncilRole.ARMAMENTS, RESIDENT_ID, RULER_ID, 10),
                new ResidentLoyaltyRecord(SETTLEMENT_ID, RESIDENT_ID, 60)
        );
        data = data.adjustSettlementLoyalty(SETTLEMENT_ID, -5).issueDecree(
                new ActiveDecreeRecord(SETTLEMENT_ID, DecreeType.MILITARY_SERVICE, RULER_ID, 20, 100)
        );

        JsonElement encoded = RealmWorldData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        RealmWorldData decoded = RealmWorldData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

        assertEquals(55, decoded.residentLoyalties().getFirst().value());
        assertEquals(CouncilRole.ARMAMENTS, decoded.councilSeats().getFirst().role());
        assertTrue(decoded.activeDecree(SETTLEMENT_ID, 99).isPresent());
        assertTrue(decoded.activeDecree(SETTLEMENT_ID, 100).isEmpty());
    }

    @Test
    void rejectsCouncilSeatsForNonResidentsAndDuplicateDecrees() {
        RealmWorldData data = RealmWorldData.empty().add(settlement());
        assertThrows(IllegalArgumentException.class, () -> data.appoint(
                new CouncilSeatRecord(SETTLEMENT_ID, CouncilRole.RECORDS, UUID.randomUUID(), RULER_ID, 10),
                new ResidentLoyaltyRecord(SETTLEMENT_ID, UUID.randomUUID(), 60)
        ));
        ActiveDecreeRecord first = new ActiveDecreeRecord(
                SETTLEMENT_ID, DecreeType.FESTIVAL, RULER_ID, 1, 10
        );
        RealmWorldData issued = data.issueDecree(first);
        assertEquals(1, issued.decrees().size());
        assertEquals(DecreeType.MILITARY_SERVICE, issued.issueDecree(new ActiveDecreeRecord(
                SETTLEMENT_ID, DecreeType.MILITARY_SERVICE, RULER_ID, 2, 20
        )).decrees().getFirst().type());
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
                25,
                List.of(),
                List.of(RESIDENT_ID),
                List.of()
        );
    }
}
