package net.hfstack.realmguard.integration.rallyguard;

import dev.sterner.guardvillagers.common.entity.GuardEntity;
import net.hfstack.rallyguard.api.RallyGuardApi;
import net.hfstack.rallyguard.api.command.GuardCommandResult;
import net.hfstack.rallyguard.api.command.GuardCommandService;
import net.hfstack.rallyguard.api.recruitment.GuardRecruitmentEvents;
import net.hfstack.rallyguard.api.recruitment.RecruitmentDecision;
import net.hfstack.rallyguard.api.recruitment.RecruitmentContext;
import net.hfstack.rallyguard.api.recruitment.RecruitmentOffer;
import net.hfstack.rallyguard.api.presentation.GuardPresentation;
import net.hfstack.rallyguard.api.presentation.GuardPresentationRegistry;
import net.hfstack.realmguard.RealmOfTheGuard;
import net.hfstack.realmguard.service.LegitimacyService;
import net.hfstack.realmguard.service.LegitimacyReason;
import net.hfstack.realmguard.service.SettlementMembershipService;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.military.MilitaryCapacityService;
import net.hfstack.realmguard.service.military.ArmoryService;
import net.hfstack.realmguard.service.military.MilitaryRecordService;
import net.hfstack.realmguard.service.treasury.WarehouseTreasuryService;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;

public final class RallyGuardIntegration {
    public static final int REQUIRED_API_VERSION = 2;

    private static final GuardCommandService GUARD_COMMANDS = RallyGuardApi.guardCommands();
    private static final LegitimacyService LEGITIMACY = new LegitimacyService();
    private static final SettlementMembershipService MEMBERSHIP = new SettlementMembershipService();
    private static final SettlementService SETTLEMENTS = new SettlementService();
    private static final WarehouseTreasuryService TREASURY = new WarehouseTreasuryService();
    private static final MilitaryCapacityService MILITARY_CAPACITY = new MilitaryCapacityService();
    private static final ArmoryService ARMORY = new ArmoryService();
    private static final MilitaryRecordService MILITARY_RECORDS = new MilitaryRecordService();
    public static final int RECRUITMENT_FOOD_COST = 1;
    private static boolean initialized;

    private RallyGuardIntegration() {
    }

    public static synchronized void initialize() {
        if (initialized) {
            return;
        }

        int apiVersion = RallyGuardApi.apiVersion();
        if (apiVersion < REQUIRED_API_VERSION) {
            throw new IllegalStateException(
                    "Realm of the Guard requires Rally API " + REQUIRED_API_VERSION
                            + " or newer, but found " + apiVersion
            );
        }

        GuardRecruitmentEvents.BEFORE.register(RallyGuardIntegration::evaluateInstitutionalRecruitment);
        GuardPresentationRegistry.register(context -> {
            var data = SETTLEMENTS.data(context.world());
            var record = data.militaryRecord(context.guard().getUuid());
            if (record.isEmpty()) {
                return GuardPresentation.empty();
            }
            var settlement = data.byId(record.get().settlementId());
            if (settlement.isEmpty()) {
                return GuardPresentation.empty();
            }
            return GuardPresentation.of(
                    Text.translatable("rank.realmguard." + record.get().rank().asString()),
                    Text.literal(settlement.get().name())
            );
        });
        GuardRecruitmentEvents.AFTER.register((context, appliedOffer) -> {
                ARMORY.equipCommittedKit(context.guard());
                MEMBERSHIP.assignGuardAt(
                        context.player().getEntityWorld(),
                        context.guard().getUuid(),
                        context.player().getUuid(),
                        context.position()
                );
                MILITARY_RECORDS.enlistAt(
                        context.player().getEntityWorld(),
                        context.guard().getUuid(),
                        context.player().getUuid(),
                        context.position()
                );
                LEGITIMACY.adjustOwnedSettlementAt(
                        context.player(),
                        context.position(),
                        LegitimacyReason.GUARD_RECRUITED
                );
                RealmOfTheGuard.LOGGER.debug(
                        "Observed Rally recruitment: guard={}, player={}, payment={}x{}",
                        context.guard().getUuid(),
                        context.player().getUuid(),
                        appliedOffer.cost(),
                        appliedOffer.paymentItemId()
                );
        });

        initialized = true;
        RealmOfTheGuard.LOGGER.info("Rally of the Guard integration initialized with API {}.", apiVersion);
    }

    public static GuardCommandService guardCommands() {
        return GUARD_COMMANDS;
    }

    public static GuardCommandResult followGuard(ServerPlayerEntity commander, GuardEntity guard) {
        return GUARD_COMMANDS.follow(commander, guard);
    }

    private static RecruitmentDecision evaluateInstitutionalRecruitment(
            RecruitmentContext context,
            RecruitmentOffer personalOffer
    ) {
        var nearby = SETTLEMENTS.nearest(
                context.world(),
                context.position(),
                SettlementService.PREVIEW_RADIUS
        );
        if (nearby.isEmpty() || !nearby.get().ruler().equals(context.player().getUuid())) {
            return RecruitmentDecision.allow(personalOffer);
        }
        var settlement = nearby.get();
        if (!TREASURY.hasActiveWarehouse(context.world(), settlement.id())) {
            return RecruitmentDecision.deny(Text.translatable("message.realmguard.recruitment.warehouse_required"));
        }
        if (!MILITARY_CAPACITY.hasAvailableSlot(context.world(), settlement)) {
            return RecruitmentDecision.deny(Text.translatable(
                    "message.realmguard.recruitment.capacity_full",
                    settlement.guardIds().size(),
                    MILITARY_CAPACITY.capacity(context.world(), settlement)
            ));
        }
        if (!Registries.ITEM.containsId(personalOffer.paymentItemId())) {
            return RecruitmentDecision.deny(Text.translatable("message.realmguard.recruitment.invalid_payment"));
        }
        Item paymentItem = Registries.ITEM.get(personalOffer.paymentItemId());
        if (paymentItem == Items.AIR) {
            return RecruitmentDecision.deny(Text.translatable("message.realmguard.recruitment.invalid_payment"));
        }
        if (!ARMORY.hasActiveArmory(context.world(), settlement.id())) {
            return RecruitmentDecision.deny(Text.translatable("message.realmguard.recruitment.armory_required"));
        }
        var equipmentTier = ARMORY.bestAvailableTier(context.world(), settlement.id());
        if (equipmentTier.isEmpty()) {
            return RecruitmentDecision.deny(Text.translatable("message.realmguard.recruitment.equipment_missing"));
        }
        return new RecruitmentDecision.Allow(
                new RecruitmentOffer(personalOffer.paymentItemId(), 0),
                List.of(
                        TREASURY.recruitmentPayment(
                                context.world(), settlement.id(), context.player().getUuid(), paymentItem,
                                personalOffer.cost(), "guard_recruitment"
                        ),
                        TREASURY.recruitmentPayment(
                                context.world(), settlement.id(), context.player().getUuid(), Items.BREAD,
                                RECRUITMENT_FOOD_COST, "guard_recruitment_food"
                        ),
                        ARMORY.equipmentReservation(
                                context.world(), settlement.id(), context.player().getUuid(),
                                context.guard().getUuid(), equipmentTier.get()
                        )
                )
        );
    }
}
