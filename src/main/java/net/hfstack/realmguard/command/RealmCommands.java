package net.hfstack.realmguard.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.item.DomainLedgerItem;
import net.hfstack.realmguard.service.SettlementResult;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.building.BuildingScanResult;
import net.hfstack.realmguard.service.building.BuildingService;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.hfstack.realmguard.domain.project.SettlementProjectRecord;
import net.hfstack.realmguard.service.project.ProjectResult;
import net.hfstack.realmguard.service.project.SettlementProjectService;
import net.hfstack.realmguard.domain.government.CouncilRole;
import net.hfstack.realmguard.domain.government.DecreeType;
import net.hfstack.realmguard.service.government.CouncilService;
import net.hfstack.realmguard.service.government.DecreeService;
import net.hfstack.realmguard.service.government.GovernmentResult;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.command.permission.Permission;
import net.minecraft.command.permission.PermissionLevel;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Arrays;
import java.util.UUID;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class RealmCommands {
    private static final SettlementService SETTLEMENTS = new SettlementService();
    private static final BuildingService BUILDINGS = new BuildingService();
    private static final SettlementProjectService PROJECTS = new SettlementProjectService();
    private static final CouncilService COUNCIL = new CouncilService();
    private static final DecreeService DECREES = new DecreeService();

    private RealmCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                literal("realm")
                        .then(literal("settlement")
                                .then(literal("register")
                                        .then(argument("name", StringArgumentType.greedyString())
                                                .executes(RealmCommands::registerSettlement)))
                                .then(literal("rename")
                                        .then(argument("name", StringArgumentType.greedyString())
                                                .executes(RealmCommands::renameSettlement)))
                                .then(literal("claim")
                                        .requires(source -> source.getPermissions().hasPermission(
                                                new Permission.Level(PermissionLevel.GAMEMASTERS)
                                        ))
                                        .executes(RealmCommands::claimSettlement))
                                .then(literal("reanchor").executes(RealmCommands::reanchorSettlement))
                                .then(literal("info").executes(RealmCommands::showInfo))
                                .then(literal("list").executes(RealmCommands::listSettlements)))
                        .then(literal("building")
                                .then(literal("scan")
                                        .then(argument("type", StringArgumentType.word())
                                                .executes(RealmCommands::scanBuilding)))
                                .then(literal("manual")
                                        .then(argument("type", StringArgumentType.word())
                                                .then(argument("from", BlockPosArgumentType.blockPos())
                                                        .then(argument("to", BlockPosArgumentType.blockPos())
                                                                .executes(RealmCommands::scanManualBuilding)))))
                                .then(literal("confirm").executes(RealmCommands::confirmBuilding))
                                .then(literal("cancel").executes(RealmCommands::cancelBuilding))
                                .then(literal("list").executes(RealmCommands::listBuildings)))
                        .then(literal("treasury")
                                .then(literal("history").executes(RealmCommands::treasuryHistory)))
                        .then(literal("project")
                                .then(literal("create")
                                        .then(argument("key", StringArgumentType.word())
                                                .then(argument("item", StringArgumentType.word())
                                                        .then(argument("amount", IntegerArgumentType.integer(
                                                                        1, SettlementProjectService.MAXIMUM_REQUIREMENT
                                                                ))
                                                                .executes(RealmCommands::createProject)))))
                                .then(literal("fund")
                                        .then(argument("key", StringArgumentType.word())
                                                .then(argument("amount", IntegerArgumentType.integer(1))
                                                        .executes(RealmCommands::fundProject))))
                                .then(literal("complete")
                                        .then(argument("key", StringArgumentType.word())
                                                .executes(RealmCommands::completeProject)))
                                .then(literal("cancel")
                                        .then(argument("key", StringArgumentType.word())
                                                .executes(RealmCommands::cancelProject)))
                                .then(literal("list").executes(RealmCommands::listProjects)))
                        .then(literal("council")
                                .then(literal("appoint")
                                        .then(argument("role", StringArgumentType.word())
                                                .then(argument("resident", StringArgumentType.word())
                                                        .executes(RealmCommands::appointCouncilor))))
                                .then(literal("list").executes(RealmCommands::listCouncil)))
                        .then(literal("decree")
                                .then(literal("issue")
                                        .then(argument("type", StringArgumentType.word())
                                                .executes(RealmCommands::issueDecree)))
                                .then(literal("status").executes(RealmCommands::decreeStatus)))
                        .then(literal("resident")
                                .then(literal("opinion")
                                        .then(argument("resident", StringArgumentType.word())
                                                .executes(RealmCommands::residentOpinion))))
        ));
    }

    private static int registerSettlement(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<BlockPos> bell = SETTLEMENTS.findNearestBell(player.getEntityWorld(), player.getBlockPos());
        if (bell.isEmpty()) {
            source.sendError(Text.translatable("message.realmguard.settlement.no_bell"));
            return 0;
        }

        SettlementResult result = SETTLEMENTS.register(player, bell.get(), StringArgumentType.getString(context, "name"));
        if (!result.succeeded()) {
            source.sendError(result.feedback());
            return 0;
        }
        source.sendFeedback(() -> result.feedback(), false);
        DomainLedgerItem.showSummary(player, result.record().orElseThrow(), SETTLEMENTS.inspect(player.getEntityWorld(), bell.get()));
        return 1;
    }

    private static int renameSettlement(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        SettlementResult result = SETTLEMENTS.rename(player, StringArgumentType.getString(context, "name"));
        if (!result.succeeded()) {
            source.sendError(result.feedback());
            return 0;
        }
        source.sendFeedback(() -> result.feedback(), false);
        return 1;
    }

    private static int showInfo(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<SettlementRecord> settlement = SETTLEMENTS.nearest(
                player.getEntityWorld(),
                player.getBlockPos(),
                SettlementService.PREVIEW_RADIUS
        );
        if (settlement.isEmpty()) {
            source.sendError(Text.translatable("message.realmguard.settlement.none_nearby"));
            return 0;
        }
        SettlementRecord record = settlement.get();
        DomainLedgerItem.showSummary(player, record, SETTLEMENTS.inspect(player.getEntityWorld(), record.center()));
        return 1;
    }

    private static int claimSettlement(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<SettlementRecord> transferred = SETTLEMENTS.transferNearestTo(player);
        if (transferred.isEmpty()) {
            source.sendError(Text.translatable("message.realmguard.settlement.none_nearby"));
            return 0;
        }
        SettlementRecord settlement = transferred.get();
        source.sendFeedback(() -> Text.translatable(
                "message.realmguard.settlement.claimed",
                settlement.name(),
                player.getName()
        ), true);
        DomainLedgerItem.showSummary(player, settlement, SETTLEMENTS.inspect(player.getEntityWorld(), settlement.center()));
        return 1;
    }

    private static int reanchorSettlement(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayerOrThrow();
        SettlementResult result = SETTLEMENTS.reanchorNearestMissing(player);
        if (!result.succeeded()) {
            source.sendError(result.feedback());
            return 0;
        }
        source.sendFeedback(result::feedback, false);
        return 1;
    }

    private static int listSettlements(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        List<SettlementRecord> settlements = SETTLEMENTS.settlements(world);
        if (settlements.isEmpty()) {
            source.sendFeedback(() -> Text.translatable("message.realmguard.settlement.list_empty"), false);
            return 1;
        }

        source.sendFeedback(() -> Text.translatable("message.realmguard.settlement.list_header", settlements.size()), false);
        for (SettlementRecord settlement : settlements) {
            source.sendFeedback(() -> Text.translatable(
                    "message.realmguard.settlement.list_entry",
                    settlement.name(),
                    settlement.center().getX(),
                    settlement.center().getY(),
                    settlement.center().getZ()
            ), false);
        }
        return settlements.size();
    }

    private static int scanBuilding(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Identifier type = buildingType(context);
        if (type == null) {
            context.getSource().sendError(Text.translatable("message.realmguard.building.invalid_type"));
            return 0;
        }
        return sendBuildingResult(context.getSource(), BUILDINGS.scanAutomatic(player, type));
    }

    private static int scanManualBuilding(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Identifier type = buildingType(context);
        if (type == null) {
            context.getSource().sendError(Text.translatable("message.realmguard.building.invalid_type"));
            return 0;
        }
        BlockPos from = BlockPosArgumentType.getLoadedBlockPos(context, "from");
        BlockPos to = BlockPosArgumentType.getLoadedBlockPos(context, "to");
        return sendBuildingResult(context.getSource(), BUILDINGS.scanManual(player, type, from, to));
    }

    private static int confirmBuilding(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return sendBuildingResult(context.getSource(), BUILDINGS.confirm(context.getSource().getPlayerOrThrow()));
    }

    private static int cancelBuilding(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        boolean cancelled = BUILDINGS.cancel(context.getSource().getPlayerOrThrow());
        context.getSource().sendFeedback(
                () -> Text.translatable(cancelled
                        ? "message.realmguard.building.cancelled"
                        : "message.realmguard.building.scan.preview_missing"),
                false
        );
        return cancelled ? 1 : 0;
    }

    private static int listBuildings(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Optional<SettlementRecord> settlement = SETTLEMENTS.nearestOwned(player);
        if (settlement.isEmpty()) {
            context.getSource().sendError(Text.translatable("message.realmguard.building.scan.no_settlement"));
            return 0;
        }
        List<BuildingRecord> buildings = BUILDINGS.buildings(player.getEntityWorld(), settlement.get().id());
        context.getSource().sendFeedback(
                () -> Text.translatable("message.realmguard.building.list_header", settlement.get().name(), buildings.size()),
                false
        );
        for (BuildingRecord building : buildings) {
            context.getSource().sendFeedback(() -> Text.translatable(
                    "message.realmguard.building.list_entry",
                    building.type().toString(),
                    building.bounds().min().toShortString(),
                    building.bounds().max().toShortString(),
                    building.status().name().toLowerCase(java.util.Locale.ROOT)
            ), false);
        }
        return Math.max(1, buildings.size());
    }

    private static Identifier buildingType(CommandContext<ServerCommandSource> context) {
        return Identifier.tryParse(StringArgumentType.getString(context, "type"), "realmguard");
    }

    private static int sendBuildingResult(ServerCommandSource source, BuildingScanResult result) {
        if (!result.succeeded()) {
            source.sendError(result.feedback());
            return 0;
        }
        source.sendFeedback(result::feedback, false);
        return 1;
    }

    private static int treasuryHistory(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Optional<SettlementRecord> settlement = SETTLEMENTS.nearestOwned(player);
        if (settlement.isEmpty()) {
            context.getSource().sendError(Text.translatable("message.realmguard.building.scan.no_settlement"));
            return 0;
        }
        var history = settlement.get().treasuryHistory();
        context.getSource().sendFeedback(() -> Text.translatable(
                "message.realmguard.treasury.history_header",
                settlement.get().name(),
                history.size()
        ), false);
        history.stream().skip(Math.max(0, history.size() - 10)).forEach(transaction ->
                context.getSource().sendFeedback(() -> Text.translatable(
                        "message.realmguard.treasury.history_entry",
                        transaction.amount(),
                        transaction.itemId().toString(),
                        transaction.reason(),
                        transaction.gameTime(),
                        transaction.actorId().toString()
                ), false));
        return Math.max(1, history.size());
    }

    private static int createProject(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        Identifier itemId = Identifier.tryParse(StringArgumentType.getString(context, "item"), "minecraft");
        if (itemId == null) {
            context.getSource().sendError(Text.translatable("message.realmguard.project.invalid_item"));
            return 0;
        }
        return sendProjectResult(context.getSource(), PROJECTS.create(
                context.getSource().getPlayerOrThrow(),
                StringArgumentType.getString(context, "key"),
                itemId,
                IntegerArgumentType.getInteger(context, "amount")
        ));
    }

    private static int fundProject(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return sendProjectResult(context.getSource(), PROJECTS.fund(
                context.getSource().getPlayerOrThrow(),
                StringArgumentType.getString(context, "key"),
                IntegerArgumentType.getInteger(context, "amount")
        ));
    }

    private static int completeProject(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return sendProjectResult(context.getSource(), PROJECTS.complete(
                context.getSource().getPlayerOrThrow(),
                StringArgumentType.getString(context, "key")
        ));
    }

    private static int cancelProject(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return sendProjectResult(context.getSource(), PROJECTS.cancel(
                context.getSource().getPlayerOrThrow(),
                StringArgumentType.getString(context, "key")
        ));
    }

    private static int listProjects(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Optional<SettlementRecord> settlement = SETTLEMENTS.nearestOwned(player);
        if (settlement.isEmpty()) {
            context.getSource().sendError(Text.translatable("message.realmguard.project.no_settlement"));
            return 0;
        }
        List<SettlementProjectRecord> projects = PROJECTS.projects(player);
        context.getSource().sendFeedback(() -> Text.translatable(
                "message.realmguard.project.list_header", settlement.get().name(), projects.size()
        ), false);
        for (SettlementProjectRecord project : projects) {
            context.getSource().sendFeedback(() -> Text.translatable(
                    "message.realmguard.project.list_entry",
                    project.key(),
                    project.itemId().toString(),
                    project.reserved(),
                    project.required(),
                    project.status().asString()
            ), false);
        }
        return Math.max(1, projects.size());
    }

    private static int sendProjectResult(ServerCommandSource source, ProjectResult result) {
        if (!result.succeeded()) {
            source.sendError(result.feedback());
            return 0;
        }
        source.sendFeedback(result::feedback, false);
        return 1;
    }

    private static int appointCouncilor(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        CouncilRole role = Arrays.stream(CouncilRole.values())
                .filter(candidate -> candidate.asString().equals(StringArgumentType.getString(context, "role")))
                .findFirst()
                .orElse(null);
        UUID residentId;
        try {
            residentId = UUID.fromString(StringArgumentType.getString(context, "resident"));
        } catch (IllegalArgumentException exception) {
            residentId = null;
        }
        if (role == null || residentId == null) {
            context.getSource().sendError(Text.translatable("message.realmguard.council.invalid_arguments"));
            return 0;
        }
        return sendGovernmentResult(context.getSource(), COUNCIL.appoint(
                context.getSource().getPlayerOrThrow(), role, residentId
        ));
    }

    private static int listCouncil(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (SETTLEMENTS.nearestOwned(player).isEmpty()) {
            context.getSource().sendError(Text.translatable("message.realmguard.government.no_settlement"));
            return 0;
        }
        var seats = COUNCIL.council(player);
        context.getSource().sendFeedback(() -> Text.translatable("message.realmguard.council.list_header", seats.size()), false);
        seats.forEach(seat -> context.getSource().sendFeedback(() -> Text.translatable(
                "message.realmguard.council.list_entry", seat.role().asString(), seat.residentId().toString()
        ), false));
        return Math.max(1, seats.size());
    }

    private static int issueDecree(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        DecreeType type = Arrays.stream(DecreeType.values())
                .filter(candidate -> candidate.asString().equals(StringArgumentType.getString(context, "type")))
                .findFirst()
                .orElse(null);
        if (type == null) {
            context.getSource().sendError(Text.translatable("message.realmguard.decree.invalid_type"));
            return 0;
        }
        return sendGovernmentResult(context.getSource(), DECREES.issue(context.getSource().getPlayerOrThrow(), type));
    }

    private static int decreeStatus(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Optional<SettlementRecord> settlement = SETTLEMENTS.nearestOwned(player);
        if (settlement.isEmpty()) {
            context.getSource().sendError(Text.translatable("message.realmguard.government.no_settlement"));
            return 0;
        }
        var decree = SETTLEMENTS.data(player.getEntityWorld()).activeDecree(
                settlement.get().id(), player.getEntityWorld().getTime()
        );
        if (decree.isEmpty()) {
            context.getSource().sendFeedback(() -> Text.translatable("message.realmguard.decree.none"), false);
            return 1;
        }
        context.getSource().sendFeedback(() -> Text.translatable(
                "message.realmguard.decree.status",
                decree.get().type().asString(),
                Math.max(0, decree.get().expiresAt() - player.getEntityWorld().getTime())
        ), false);
        return 1;
    }

    private static int sendGovernmentResult(ServerCommandSource source, GovernmentResult result) {
        if (!result.succeeded()) {
            source.sendError(result.feedback());
            return 0;
        }
        source.sendFeedback(result::feedback, false);
        return 1;
    }

    private static int residentOpinion(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        UUID residentId;
        try {
            residentId = UUID.fromString(StringArgumentType.getString(context, "resident"));
        } catch (IllegalArgumentException exception) {
            context.getSource().sendError(Text.translatable("message.realmguard.council.invalid_arguments"));
            return 0;
        }
        return sendGovernmentResult(
                context.getSource(),
                COUNCIL.opinion(context.getSource().getPlayerOrThrow(), residentId)
        );
    }
}
