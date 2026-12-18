package net.hfstack.realmguard.gametest;

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.domain.building.BuildingBounds;
import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.project.ProjectStatus;
import net.hfstack.realmguard.service.RegistrationEligibility;
import net.hfstack.realmguard.service.SettlementResult;
import net.hfstack.realmguard.service.SettlementEligibilityService;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.SettlementMembershipService;
import net.hfstack.realmguard.service.building.BuildingScanOutcome;
import net.hfstack.realmguard.service.building.BuildingScanResult;
import net.hfstack.realmguard.service.building.BuildingService;
import net.hfstack.realmguard.service.treasury.WarehouseTreasuryService;
import net.hfstack.realmguard.service.project.SettlementProjectService;
import net.hfstack.realmguard.service.military.MilitaryUpkeepService;
import net.hfstack.realmguard.service.government.CouncilService;
import net.hfstack.realmguard.service.government.DecreeService;
import net.hfstack.realmguard.domain.government.CouncilRole;
import net.hfstack.realmguard.domain.government.DecreeType;
import net.hfstack.rallyguard.api.RallyGuardApi;
import net.hfstack.rallyguard.api.recruitment.RecruitmentResult;
import net.hfstack.rallyguard.api.presentation.GuardPresentationContext;
import net.hfstack.rallyguard.api.presentation.GuardPresentationRegistry;
import net.hfstack.realmguard.domain.military.MilitaryRank;
import dev.sterner.guardvillagers.GuardVillagers;
import dev.sterner.guardvillagers.common.entity.GuardEntity;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityInteraction;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;

import java.lang.reflect.Method;

public final class SettlementGameTests implements CustomTestMethodInvoker {
    private static final SettlementService SETTLEMENTS = new SettlementService();
    private static final SettlementEligibilityService ELIGIBILITY = new SettlementEligibilityService();
    private static final SettlementMembershipService MEMBERSHIP = new SettlementMembershipService();
    private static final BuildingService BUILDINGS = new BuildingService();
    private static final WarehouseTreasuryService TREASURY = new WarehouseTreasuryService();
    private static final SettlementProjectService PROJECTS = new SettlementProjectService();
    private static final MilitaryUpkeepService UPKEEP = new MilitaryUpkeepService();
    private static final CouncilService COUNCIL = new CouncilService();
    private static final DecreeService DECREES = new DecreeService();

    @SuppressWarnings("removal")
    @GameTest(maxTicks = 40)
    public void registrationAuthorizationAndAnchorRecovery(TestContext context) {
        BlockPos relativeBell = new BlockPos(1, 1, 1);
        BlockPos bell = context.getAbsolutePos(relativeBell);
        context.setBlockState(relativeBell, Blocks.BELL);

        ServerPlayerEntity ruler = context.createMockCreativeServerPlayerInWorld();
        moveTo(ruler, bell);
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 1));

        RegistrationEligibility initial = ELIGIBILITY.evaluate(ruler, bell);
        context.assertFalse(initial.hasPositiveStanding(), "A new outsider must not start with positive standing");
        context.assertFalse(initial.hasProtectionAchievement(), "A new outsider must not start protected");
        context.assertTrue(
                SETTLEMENTS.registrationIssue(ruler, bell, "Oakwatch").isPresent(),
                "Registration must be rejected before progression gates are met"
        );

        villager.onInteractionWith(EntityInteraction.TRADE, ruler);
        RegistrationEligibility afterTrade = ELIGIBILITY.evaluate(ruler, bell);
        context.assertTrue(afterTrade.hasPositiveStanding(), "Trading must establish positive local standing");
        context.assertFalse(afterTrade.hasProtectionAchievement(), "Standing alone must not satisfy protection");

        ruler.incrementStat(Stats.RAID_WIN);
        RegistrationEligibility eligible = ELIGIBILITY.evaluate(ruler, bell);
        context.assertTrue(eligible.eligible(), "Positive standing and a raid victory must unlock registration");
        context.assertTrue(
                SETTLEMENTS.registrationIssue(ruler, bell, "Oakwatch").isEmpty(),
                "Eligible players must pass registration progression checks"
        );

        SettlementResult registration = SETTLEMENTS.register(ruler, bell, "Oakwatch");

        context.assertTrue(registration.succeeded(), registration.feedback());
        SettlementRecord stored = SETTLEMENTS.data(context.getWorld()).atCenter(bell).orElseThrow();
        context.assertEquals("Oakwatch", stored.name(), "Registered name must persist in world data");
        context.assertEquals(ruler.getUuid(), stored.ruler(), "Registering player must own the settlement");
        context.assertTrue(stored.residentIds().contains(villager.getUuid()), "Nearby villagers must become persistent residents");

        VillagerEntity newResident = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 1, 1));
        MEMBERSHIP.synchronizeLoadedMembers(context.getWorld());
        SettlementRecord afterMembershipSync = SETTLEMENTS.data(context.getWorld()).atCenter(bell).orElseThrow();
        context.assertTrue(
                afterMembershipSync.residentIds().contains(newResident.getUuid()),
                "New loaded villagers must be assigned to their nearest settlement"
        );

        villager.setCustomer(ruler);
        TradeOffer completedTrade = new TradeOffer(
                new TradedItem(Items.WHEAT),
                new ItemStack(Items.EMERALD),
                12,
                1,
                0.05F
        );
        villager.trade(completedTrade);
        villager.trade(completedTrade);
        SettlementRecord afterCompletedTrades = SETTLEMENTS.data(context.getWorld()).atCenter(bell).orElseThrow();
        context.assertEquals(26, afterCompletedTrades.legitimacy(), "A completed resident trade must grant legitimacy");
        context.assertEquals(
                1,
                afterCompletedTrades.legitimacyHistory().size(),
                "The trade cooldown must suppress immediate repeated rewards"
        );

        ServerPlayerEntity intruder = context.createMockCreativeServerPlayerInWorld();
        moveTo(intruder, bell);
        SettlementResult unauthorizedRename = SETTLEMENTS.rename(intruder, "Stolen Name");
        context.assertEquals(
                SettlementResult.Outcome.NOT_RULER,
                unauthorizedRename.outcome(),
                "Another player must not rename the settlement"
        );

        context.setBlockState(relativeBell, Blocks.AIR);
        context.assertFalse(
                SETTLEMENTS.inspect(context.getWorld(), bell).anchorPresent(),
                "Removing the bell must mark the anchor missing"
        );
        context.assertTrue(
                SETTLEMENTS.data(context.getWorld()).atCenter(bell).isPresent(),
                "Removing the bell must not delete settlement data"
        );

        context.setBlockState(relativeBell, Blocks.BELL);
        context.assertTrue(
                SETTLEMENTS.inspect(context.getWorld(), bell).anchorPresent(),
                "Replacing the bell must reactivate the anchor"
        );

        context.setBlockState(relativeBell, Blocks.AIR);
        BlockPos relativeReplacementBell = new BlockPos(4, 1, 1);
        BlockPos replacementBell = context.getAbsolutePos(relativeReplacementBell);
        context.setBlockState(relativeReplacementBell, Blocks.BELL);
        SettlementResult reanchored = SETTLEMENTS.reanchorNearestMissing(ruler);
        context.assertTrue(reanchored.succeeded(), reanchored.feedback());
        context.assertTrue(
                SETTLEMENTS.data(context.getWorld()).atCenter(bell).isEmpty(),
                "Recovery must retire the missing anchor coordinate"
        );
        context.assertEquals(
                reanchored.record().orElseThrow().id(),
                SETTLEMENTS.data(context.getWorld()).atCenter(replacementBell).orElseThrow().id(),
                "Recovery must preserve settlement identity at the replacement bell"
        );
        verifyBuildingScan(context, ruler, villager);
        context.complete();
    }

    private static void verifyBuildingScan(TestContext context, ServerPlayerEntity ruler, VillagerEntity councilor) {
        for (int x = 6; x <= 10; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 5; z++) {
                    boolean boundary = x == 6 || x == 10 || y == 1 || y == 4 || z == 1 || z == 5;
                    context.setBlockState(new BlockPos(x, y, z), boundary ? Blocks.STONE : Blocks.AIR);
                }
            }
        }
        context.setBlockState(new BlockPos(7, 2, 2), Blocks.CHEST);
        context.setBlockState(new BlockPos(7, 2, 3), Blocks.CHEST);
        context.setBlockState(new BlockPos(7, 2, 4), Blocks.CHEST);
        context.setBlockState(new BlockPos(8, 2, 2), Blocks.CHEST);
        context.setBlockState(new BlockPos(9, 2, 2), Blocks.LECTERN);

        BlockPos interior = context.getAbsolutePos(new BlockPos(8, 2, 3));
        moveTo(ruler, interior);
        Identifier warehouse = Identifier.of("realmguard", "warehouse");
        BuildingScanResult preview = BUILDINGS.scanAutomatic(ruler, warehouse);
        context.assertTrue(preview.succeeded(), preview.feedback());
        context.assertEquals(
                BuildingBounds.between(
                        context.getAbsolutePos(new BlockPos(6, 1, 1)),
                        context.getAbsolutePos(new BlockPos(10, 4, 5))
                ),
                preview.candidateOptional().orElseThrow().bounds(),
                "Automatic scan must include the enclosed room boundary"
        );
        context.assertTrue(BUILDINGS.confirm(ruler).succeeded(), "Valid preview must persist a building");
        SettlementRecord governed = SETTLEMENTS.nearestOwned(ruler).orElseThrow();
        context.assertEquals(
                1,
                SETTLEMENTS.data(context.getWorld()).buildingsFor(governed.id()).size(),
                "Building must persist under its settlement"
        );
        var registeredBuilding = SETTLEMENTS.data(context.getWorld()).buildingsFor(governed.id()).getFirst();
        context.setBlockState(new BlockPos(7, 2, 2), Blocks.AIR);
        var broken = BUILDINGS.revalidate(context.getWorld(), registeredBuilding.id()).orElseThrow();
        context.assertEquals(BuildingStatus.INOPERABLE, broken.status(), "Missing requirements must suspend the building");
        context.setBlockState(new BlockPos(7, 2, 2), Blocks.CHEST);
        var repaired = BUILDINGS.revalidate(context.getWorld(), registeredBuilding.id()).orElseThrow();
        context.assertEquals(BuildingStatus.ACTIVE, repaired.status(), "Repairing requirements must reactivate the building");

        Inventory treasuryChest = (Inventory) context.getWorld().getBlockEntity(
                context.getAbsolutePos(new BlockPos(7, 2, 2))
        );
        treasuryChest.setStack(0, new ItemStack(Items.EMERALD, 10));
        var reversiblePayment = TREASURY.recruitmentPayment(
                context.getWorld(), governed.id(), ruler.getUuid(), Items.EMERALD, 3, "test_reservation"
        );
        context.assertTrue(reversiblePayment.reserve().isEmpty(), "Treasury must reserve available recruitment funds");
        context.assertEquals(7, TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD), "Reservation must remove funds atomically");
        reversiblePayment.rollback();
        context.assertEquals(10, TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD), "Rollback must restore exact treasury slots");

        var committedPayment = TREASURY.recruitmentPayment(
                context.getWorld(), governed.id(), ruler.getUuid(), Items.EMERALD, 3, "test_commit"
        );
        context.assertTrue(committedPayment.reserve().isEmpty(), "Second treasury reservation must succeed");
        committedPayment.commit();
        context.assertEquals(7, TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD), "Committed funds must remain consumed");
        context.assertEquals(
                1,
                SETTLEMENTS.data(context.getWorld()).byId(governed.id()).orElseThrow().treasuryHistory().size(),
                "Committed payments must append a treasury audit record"
        );

        var projectCreated = PROJECTS.create(ruler, "west_wall", Identifier.of("minecraft", "emerald"), 5);
        context.assertTrue(projectCreated.succeeded(), projectCreated.feedback());
        var projectFunded = PROJECTS.fund(ruler, "west_wall", 5);
        context.assertTrue(projectFunded.succeeded(), projectFunded.feedback());
        context.assertEquals(ProjectStatus.FUNDED, projectFunded.record().orElseThrow().status(), "Full funding must advance project state");
        context.assertEquals(2, TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD), "Project funding must reserve real treasury items");
        var projectCancelled = PROJECTS.cancel(ruler, "west_wall");
        context.assertTrue(projectCancelled.succeeded(), projectCancelled.feedback());
        context.assertEquals(ProjectStatus.CANCELLED, projectCancelled.record().orElseThrow().status(), "Cancellation must be persistent");
        context.assertEquals(7, TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD), "Cancellation must refund all reserved items");

        var completedCreated = PROJECTS.create(ruler, "east_wall", Identifier.of("minecraft", "emerald"), 4);
        context.assertTrue(completedCreated.succeeded(), completedCreated.feedback());
        context.assertTrue(PROJECTS.fund(ruler, "east_wall", 4).succeeded(), "A second project must accept funding");
        var completed = PROJECTS.complete(ruler, "east_wall");
        context.assertTrue(completed.succeeded(), completed.feedback());
        context.assertEquals(ProjectStatus.COMPLETED, completed.record().orElseThrow().status(), "Funded projects must complete");
        context.assertEquals(3, TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD), "Completed projects must consume reserved items");

        context.setBlockState(new BlockPos(12, 1, 1), Blocks.RED_BED);
        context.setBlockState(new BlockPos(13, 1, 1), Blocks.RED_BED);
        context.setBlockState(new BlockPos(14, 1, 1), Blocks.RED_BED);
        context.setBlockState(new BlockPos(15, 1, 1), Blocks.RED_BED);
        context.setBlockState(new BlockPos(16, 1, 1), Blocks.CHEST);
        context.setBlockState(new BlockPos(17, 1, 1), Blocks.GRINDSTONE);
        BuildingScanResult barracksPreview = BUILDINGS.scanManual(
                ruler,
                Identifier.of("realmguard", "barracks"),
                context.getAbsolutePos(new BlockPos(12, 1, 1)),
                context.getAbsolutePos(new BlockPos(18, 4, 7))
        );
        context.assertTrue(barracksPreview.succeeded(), barracksPreview.feedback());
        context.assertTrue(BUILDINGS.confirm(ruler).succeeded(), "Valid barracks must register");

        context.setBlockState(new BlockPos(20, 1, 1), Blocks.CHEST);
        context.setBlockState(new BlockPos(21, 1, 1), Blocks.CHEST);
        context.setBlockState(new BlockPos(22, 1, 1), Blocks.SMITHING_TABLE);
        context.setBlockState(new BlockPos(23, 1, 1), Blocks.GRINDSTONE);
        BuildingScanResult armoryPreview = BUILDINGS.scanManual(
                ruler,
                Identifier.of("realmguard", "armory"),
                context.getAbsolutePos(new BlockPos(20, 1, 1)),
                context.getAbsolutePos(new BlockPos(25, 4, 5))
        );
        context.assertTrue(armoryPreview.succeeded(), armoryPreview.feedback());
        context.assertTrue(BUILDINGS.confirm(ruler).succeeded(), "Valid armory must register");
        Inventory armoryChest = (Inventory) context.getWorld().getBlockEntity(
                context.getAbsolutePos(new BlockPos(20, 1, 1))
        );
        armoryChest.setStack(0, new ItemStack(Items.STONE_SWORD));
        armoryChest.setStack(1, new ItemStack(Items.LEATHER_HELMET));
        armoryChest.setStack(2, new ItemStack(Items.LEATHER_CHESTPLATE));
        armoryChest.setStack(3, new ItemStack(Items.LEATHER_LEGGINGS));
        armoryChest.setStack(4, new ItemStack(Items.LEATHER_BOOTS));

        treasuryChest.setStack(0, new ItemStack(Items.EMERALD, 64));
        treasuryChest.setStack(1, new ItemStack(Items.BREAD, 8));
        int treasuryBeforeRecruitment = TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD);
        BlockPos guardPosition = context.getAbsolutePos(new BlockPos(14, 2, 4));
        GuardEntity guard = GuardVillagers.GUARD_VILLAGER.spawn(
                context.getWorld(),
                guardPosition,
                SpawnReason.COMMAND
        );
        context.assertTrue(guard != null, "Guard Villagers must spawn a recruitable guard");
        moveTo(ruler, guardPosition);
        RecruitmentResult recruitment = RallyGuardApi.guardRecruitment().recruit(ruler, guard);
        context.assertTrue(recruitment.succeeded(), recruitment.feedback());
        SettlementRecord afterRecruitment = SETTLEMENTS.nearestOwned(ruler).orElseThrow();
        context.assertTrue(afterRecruitment.guardIds().contains(guard.getUuid()), "Recruited guard must join settlement membership");
        context.assertEquals(
                MilitaryRank.RECRUIT,
                SETTLEMENTS.data(context.getWorld()).militaryRecord(guard.getUuid()).orElseThrow().rank(),
                "Institutional recruits must receive a persistent starting rank"
        );
        var presentation = GuardPresentationRegistry.resolve(new GuardPresentationContext(ruler, guard, context.getWorld()));
        context.assertTrue(presentation.rank().isPresent(), "Rally presentation must expose the Realm rank");
        context.assertEquals(governed.name(), presentation.settlement().orElseThrow().getString(), "Rally presentation must expose settlement name");
        context.assertTrue(guard.getEquippedStack(EquipmentSlot.MAINHAND).isOf(Items.STONE_SWORD), "Recruitment must equip the best complete armory kit");
        context.assertEquals(7, TREASURY.count(context.getWorld(), governed.id(), Items.BREAD), "Recruitment must consume provisions");
        context.assertTrue(
                TREASURY.count(context.getWorld(), governed.id(), Items.EMERALD) < treasuryBeforeRecruitment,
                "Institutional recruitment must consume warehouse funds instead of personal inventory"
        );
        context.assertTrue(UPKEEP.collect(context.getWorld(), afterRecruitment), "Daily upkeep must consume food when available");
        context.assertEquals(6, TREASURY.count(context.getWorld(), governed.id(), Items.BREAD), "One guard must consume one daily bread");
        context.assertTrue(
                SETTLEMENTS.data(context.getWorld()).upkeep(governed.id()).orElseThrow().paid(),
                "Upkeep cadence must persist independently from the bounded treasury audit"
        );

        context.setBlockState(new BlockPos(27, 1, 1), Blocks.LECTERN);
        context.setBlockState(new BlockPos(28, 1, 1), Blocks.LECTERN);
        context.setBlockState(new BlockPos(29, 1, 1), Blocks.WHITE_BANNER);
        context.setBlockState(new BlockPos(27, 1, 2), Blocks.BOOKSHELF);
        context.setBlockState(new BlockPos(28, 1, 2), Blocks.BOOKSHELF);
        context.setBlockState(new BlockPos(29, 1, 2), Blocks.BOOKSHELF);
        context.setBlockState(new BlockPos(30, 1, 2), Blocks.BOOKSHELF);
        BuildingScanResult councilPreview = BUILDINGS.scanManual(
                ruler,
                Identifier.of("realmguard", "council_hall"),
                context.getAbsolutePos(new BlockPos(27, 1, 1)),
                context.getAbsolutePos(new BlockPos(32, 4, 5))
        );
        context.assertTrue(councilPreview.succeeded(), councilPreview.feedback());
        context.assertTrue(BUILDINGS.confirm(ruler).succeeded(), "Valid council hall must register");
        councilor.setVillagerData(councilor.getVillagerData().withProfession(
                context.getWorld().getRegistryManager(), VillagerProfession.ARMORER
        ));
        var appointment = COUNCIL.appoint(ruler, CouncilRole.ARMAMENTS, councilor.getUuid());
        context.assertTrue(appointment.succeeded(), appointment.feedback());
        var decree = DECREES.issue(ruler, DecreeType.MILITARY_SERVICE);
        context.assertTrue(decree.succeeded(), decree.feedback());
        context.assertEquals(
                DecreeType.MILITARY_SERVICE,
                SETTLEMENTS.data(context.getWorld()).activeDecree(governed.id(), context.getWorld().getTime())
                        .orElseThrow().type(),
                "Council-backed decree must persist"
        );

        BuildingScanResult overlap = BUILDINGS.scanManual(
                ruler,
                Identifier.of("realmguard", "barracks"),
                context.getAbsolutePos(new BlockPos(9, 2, 4)),
                context.getAbsolutePos(new BlockPos(12, 4, 7))
        );
        context.assertEquals(BuildingScanOutcome.OVERLAP, overlap.outcome(), "Overlapping bounds must be rejected");
    }

    private static void moveTo(ServerPlayerEntity player, BlockPos position) {
        player.refreshPositionAndAngles(
                position.getX() + 0.5,
                position.getY(),
                position.getZ() + 0.5,
                0.0F,
                0.0F
        );
    }

    @Override
    public void invokeTestMethod(TestContext context, Method method) throws ReflectiveOperationException {
        method.invoke(this, context);
    }
}
