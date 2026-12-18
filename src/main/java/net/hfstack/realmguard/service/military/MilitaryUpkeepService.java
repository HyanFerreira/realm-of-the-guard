package net.hfstack.realmguard.service.military;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.hfstack.realmguard.RealmOfTheGuard;
import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.settlement.LegitimacyEventRecord;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.domain.military.SettlementUpkeepRecord;
import net.hfstack.realmguard.service.LegitimacyService;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.treasury.WarehouseTreasuryService;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import java.util.Optional;

public final class MilitaryUpkeepService {
    public static final long UPKEEP_INTERVAL_TICKS = 24_000;
    public static final int AUDIT_INTERVAL_TICKS = 1_200;
    public static final int BREAD_PER_GUARD = 1;
    public static final int FAILED_UPKEEP_LEGITIMACY = -2;
    public static final String PAYMENT_REASON = "military_upkeep";
    public static final String FAILURE_REASON = "military_upkeep_failed";

    private final SettlementService settlements = new SettlementService();
    private final WarehouseTreasuryService treasury = new WarehouseTreasuryService();

    public static void register() {
        MilitaryUpkeepService service = new MilitaryUpkeepService();
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % AUDIT_INTERVAL_TICKS == 0) {
                service.tick(world);
            }
        });
    }

    public void tick(ServerWorld world) {
        long now = world.getTime();
        for (SettlementRecord settlement : settlements.data(world).settlements()) {
            if (!settlement.guardIds().isEmpty()
                    && world.isChunkLoaded(settlement.center())
                    && isDue(settlement, settlements.data(world).upkeep(settlement.id()), now)) {
                collect(world, settlement);
            }
        }
    }

    public boolean collect(ServerWorld world, SettlementRecord settlement) {
        int cost = Math.multiplyExact(settlement.guardIds().size(), BREAD_PER_GUARD);
        if (cost == 0) {
            return true;
        }
        var payment = treasury.recruitmentPayment(
                world, settlement.id(), settlement.ruler(), Items.BREAD, cost, PAYMENT_REASON
        );
        var issue = payment.reserve();
        if (issue.isEmpty()) {
            try {
                payment.commit();
                var current = settlements.data(world);
                world.setAttached(
                        ModAttachments.REALM_WORLD_DATA,
                        current.recordUpkeep(new SettlementUpkeepRecord(settlement.id(), world.getTime(), true))
                );
                return true;
            } catch (RuntimeException exception) {
                payment.rollback();
                RealmOfTheGuard.LOGGER.error("Failed to commit military upkeep for {}", settlement.id(), exception);
                return false;
            }
        }

        var current = settlements.data(world);
        current.byId(settlement.id()).ifPresent(latest -> {
            int resulting = (int) Math.clamp(
                    (long) latest.legitimacy() + FAILED_UPKEEP_LEGITIMACY,
                    LegitimacyService.MINIMUM,
                    LegitimacyService.MAXIMUM
            );
            var penalized = latest.withLegitimacyEvent(new LegitimacyEventRecord(
                    FAILURE_REASON,
                    resulting - latest.legitimacy(),
                    resulting,
                    world.getTime()
            ));
            world.setAttached(
                    ModAttachments.REALM_WORLD_DATA,
                    current.replace(penalized).recordUpkeep(
                            new SettlementUpkeepRecord(settlement.id(), world.getTime(), false)
                    )
            );
        });
        return false;
    }

    static boolean isDue(SettlementRecord settlement, Optional<SettlementUpkeepRecord> upkeep, long now) {
        long latest = upkeep.map(SettlementUpkeepRecord::processedAt).orElse(settlement.createdAt());
        return now - latest >= UPKEEP_INTERVAL_TICKS;
    }
}
