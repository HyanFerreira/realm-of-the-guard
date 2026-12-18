package net.hfstack.realmguard.domain.settlement;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettlementMembershipTest {
    private static final UUID RULER = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID RESIDENT = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Test
    void membershipAndReanchoringPreserveSettlementProgress() {
        SettlementRecord settlement = settlement(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                new BlockPos(0, 64, 0),
                List.of(RESIDENT)
        );

        SettlementRecord moved = settlement.withCenter(new BlockPos(4, 64, 0));

        assertEquals(settlement.id(), moved.id());
        assertEquals(settlement.legitimacy(), moved.legitimacy());
        assertEquals(List.of(RESIDENT), moved.residentIds());
        assertEquals(new BlockPos(4, 64, 0), moved.center());
    }

    @Test
    void rejectsDuplicateMembersWithinOrAcrossSettlements() {
        assertThrows(IllegalArgumentException.class, () -> settlement(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                new BlockPos(0, 64, 0),
                List.of(RESIDENT, RESIDENT)
        ));

        SettlementRecord first = settlement(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                new BlockPos(0, 64, 0),
                List.of(RESIDENT)
        );
        SettlementRecord second = settlement(
                UUID.fromString("44444444-4444-4444-4444-444444444444"),
                new BlockPos(100, 64, 0),
                List.of(RESIDENT)
        );
        assertThrows(IllegalArgumentException.class, () -> new RealmWorldData(1, List.of(first, second)));
    }

    private static SettlementRecord settlement(UUID id, BlockPos center, List<UUID> residents) {
        return new SettlementRecord(
                3, id, "Oakwatch", center, RULER, 1200L, 5, 7, 3, 2,
                SettlementTitle.PROTECTOR, 25, List.of(), residents, List.of()
        );
    }
}
