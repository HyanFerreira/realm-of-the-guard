package net.hfstack.realmguard.service.government;

import net.hfstack.rallyguard.api.recruitment.RecruitmentTransaction;
import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.government.ActiveDecreeRecord;
import net.hfstack.realmguard.domain.government.DecreeType;
import net.hfstack.realmguard.domain.settlement.LegitimacyEventRecord;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.treasury.WarehouseTreasuryService;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class DecreeService {
    public static final long DECREE_DURATION_TICKS = 72_000;
    public static final int FESTIVAL_EMERALDS = 8;
    public static final int FESTIVAL_BREAD = 32;
    public static final int FESTIVAL_LEGITIMACY = 5;

    private final SettlementService settlements = new SettlementService();
    private final WarehouseTreasuryService treasury = new WarehouseTreasuryService();

    public GovernmentResult issue(ServerPlayerEntity player, DecreeType type) {
        var owned = settlements.nearestOwned(player);
        if (owned.isEmpty()) {
            return GovernmentResult.failure(Text.translatable("message.realmguard.government.no_settlement"));
        }
        var world = player.getEntityWorld();
        RealmWorldData before = settlements.data(world);
        if (before.activeDecree(owned.get().id(), world.getTime()).isPresent()) {
            return GovernmentResult.failure(Text.translatable("message.realmguard.decree.already_active"));
        }
        if (before.councilSeat(owned.get().id(), type.requiredRole()).isEmpty()) {
            return GovernmentResult.failure(Text.translatable(
                    "message.realmguard.decree.council_required", type.requiredRole().asString()
            ));
        }

        List<RecruitmentTransaction> costs = costs(player, owned.get().id(), type);
        List<RecruitmentTransaction> reserved = new ArrayList<>();
        for (RecruitmentTransaction cost : costs) {
            var issue = cost.reserve();
            if (issue.isPresent()) {
                rollback(reserved);
                return GovernmentResult.failure(issue.get());
            }
            reserved.add(cost);
        }

        ActiveDecreeRecord decree = new ActiveDecreeRecord(
                owned.get().id(), type, player.getUuid(), world.getTime(), world.getTime() + DECREE_DURATION_TICKS
        );
        RealmWorldData updated = before.adjustSettlementLoyalty(owned.get().id(), type.loyaltyDelta()).issueDecree(decree);
        if (type == DecreeType.FESTIVAL) {
            var latest = updated.byId(owned.get().id()).orElseThrow();
            int resulting = (int) Math.clamp((long) latest.legitimacy() + FESTIVAL_LEGITIMACY, 0, 100);
            updated = updated.replace(latest.withLegitimacyEvent(new LegitimacyEventRecord(
                    "decree_festival", resulting - latest.legitimacy(), resulting, world.getTime()
            )));
        }
        try {
            world.setAttached(ModAttachments.REALM_WORLD_DATA, updated);
            for (RecruitmentTransaction cost : reserved) {
                cost.commit();
            }
            return GovernmentResult.success(Text.translatable(
                    "message.realmguard.decree.issued", type.asString(), DECREE_DURATION_TICKS / 24_000
            ));
        } catch (RuntimeException exception) {
            rollback(reserved);
            world.setAttached(ModAttachments.REALM_WORLD_DATA, before);
            return GovernmentResult.failure(Text.translatable("message.realmguard.project.transaction_failed"));
        }
    }

    private List<RecruitmentTransaction> costs(ServerPlayerEntity player, java.util.UUID settlementId, DecreeType type) {
        if (type != DecreeType.FESTIVAL) {
            return List.of();
        }
        return List.of(
                treasury.recruitmentPayment(
                        player.getEntityWorld(), settlementId, player.getUuid(), Items.EMERALD,
                        FESTIVAL_EMERALDS, "decree_festival"
                ),
                treasury.recruitmentPayment(
                        player.getEntityWorld(), settlementId, player.getUuid(), Items.BREAD,
                        FESTIVAL_BREAD, "decree_festival"
                )
        );
    }

    private void rollback(List<RecruitmentTransaction> transactions) {
        for (int index = transactions.size() - 1; index >= 0; index--) {
            transactions.get(index).rollback();
        }
    }
}
