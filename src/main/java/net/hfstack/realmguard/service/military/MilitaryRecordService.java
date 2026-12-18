package net.hfstack.realmguard.service.military;

import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.military.GuardMilitaryRecord;
import net.hfstack.realmguard.domain.military.MilitaryRank;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

public final class MilitaryRecordService {
    public static final int INITIAL_LOYALTY = 50;

    private final SettlementService settlements = new SettlementService();

    public Optional<GuardMilitaryRecord> enlistAt(
            ServerWorld world,
            UUID guardId,
            UUID rulerId,
            BlockPos position
    ) {
        var data = settlements.data(world);
        var settlement = data.nearest(position, SettlementService.PREVIEW_RADIUS)
                .filter(candidate -> candidate.ruler().equals(rulerId))
                .filter(candidate -> candidate.guardIds().contains(guardId));
        if (settlement.isEmpty()) {
            return Optional.empty();
        }
        GuardMilitaryRecord record = data.militaryRecord(guardId).orElseGet(() -> new GuardMilitaryRecord(
                settlement.get().id(), guardId, MilitaryRank.RECRUIT, world.getTime(), 0, INITIAL_LOYALTY
        ));
        world.setAttached(ModAttachments.REALM_WORLD_DATA, data.enlist(record));
        return Optional.of(record);
    }
}
