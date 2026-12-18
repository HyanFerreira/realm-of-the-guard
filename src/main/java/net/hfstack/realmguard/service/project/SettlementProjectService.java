package net.hfstack.realmguard.service.project;

import net.hfstack.rallyguard.api.recruitment.RecruitmentTransaction;
import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.project.ProjectStatus;
import net.hfstack.realmguard.domain.project.SettlementProjectRecord;
import net.hfstack.realmguard.domain.settlement.RealmWorldData;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.treasury.WarehouseTreasuryService;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class SettlementProjectService {
    public static final int MAXIMUM_REQUIREMENT = 2304;

    private final SettlementService settlements = new SettlementService();
    private final WarehouseTreasuryService treasury = new WarehouseTreasuryService();

    public ProjectResult create(ServerPlayerEntity player, String requestedKey, Identifier itemId, int required) {
        Optional<SettlementRecord> owned = settlements.nearestOwned(player);
        if (owned.isEmpty()) {
            return failure("message.realmguard.project.no_settlement");
        }
        String key;
        try {
            key = SettlementProjectRecord.normalizeKey(requestedKey);
        } catch (IllegalArgumentException exception) {
            return failure("message.realmguard.project.invalid_key");
        }
        if (required <= 0 || required > MAXIMUM_REQUIREMENT) {
            return failure("message.realmguard.project.invalid_amount");
        }
        if (!Registries.ITEM.containsId(itemId) || Registries.ITEM.get(itemId) == Items.AIR) {
            return failure("message.realmguard.project.invalid_item");
        }

        ServerWorld world = player.getEntityWorld();
        RealmWorldData current = settlements.data(world);
        if (current.project(owned.get().id(), key).isPresent()) {
            return failure("message.realmguard.project.duplicate");
        }
        SettlementProjectRecord project = new SettlementProjectRecord(
                SettlementProjectRecord.CURRENT_SCHEMA_VERSION,
                UUID.randomUUID(),
                owned.get().id(),
                key,
                itemId,
                required,
                0,
                ProjectStatus.OPEN,
                player.getUuid(),
                world.getTime()
        );
        world.setAttached(ModAttachments.REALM_WORLD_DATA, current.addProject(project));
        return ProjectResult.success(Text.translatable("message.realmguard.project.created", key, required, itemId), project);
    }

    public ProjectResult fund(ServerPlayerEntity player, String requestedKey, int amount) {
        Optional<ProjectContext> context = context(player, requestedKey);
        if (context.isEmpty()) {
            return failure("message.realmguard.project.not_found");
        }
        SettlementProjectRecord project = context.get().project();
        if (project.status() != ProjectStatus.OPEN) {
            return failure("message.realmguard.project.not_open");
        }
        int remaining = project.required() - project.reserved();
        if (amount <= 0 || amount > remaining) {
            return ProjectResult.failure(Text.translatable("message.realmguard.project.invalid_funding", remaining));
        }

        ServerWorld world = player.getEntityWorld();
        Item item = Registries.ITEM.get(project.itemId());
        RecruitmentTransaction payment = treasury.recruitmentPayment(
                world, project.settlementId(), player.getUuid(), item, amount, "project:" + project.key()
        );
        Optional<Text> issue = payment.reserve();
        if (issue.isPresent()) {
            return ProjectResult.failure(issue.get());
        }
        SettlementProjectRecord funded = project.withReserved(project.reserved() + amount);
        try {
            RealmWorldData current = settlements.data(world);
            world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replaceProject(funded));
            payment.commit();
            return ProjectResult.success(Text.translatable(
                    "message.realmguard.project.funded", funded.key(), amount, funded.reserved(), funded.required()
            ), funded);
        } catch (RuntimeException exception) {
            payment.rollback();
            RealmWorldData current = settlements.data(world);
            if (current.projects().stream().anyMatch(candidate -> candidate.id().equals(project.id()))) {
                world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replaceProject(project));
            }
            return failure("message.realmguard.project.transaction_failed");
        }
    }

    public ProjectResult complete(ServerPlayerEntity player, String requestedKey) {
        Optional<ProjectContext> context = context(player, requestedKey);
        if (context.isEmpty()) {
            return failure("message.realmguard.project.not_found");
        }
        SettlementProjectRecord project = context.get().project();
        if (project.status() != ProjectStatus.FUNDED) {
            return failure("message.realmguard.project.not_funded");
        }
        SettlementProjectRecord completed = project.completed();
        player.getEntityWorld().setAttached(
                ModAttachments.REALM_WORLD_DATA,
                settlements.data(player.getEntityWorld()).replaceProject(completed)
        );
        return ProjectResult.success(Text.translatable("message.realmguard.project.completed", completed.key()), completed);
    }

    public ProjectResult cancel(ServerPlayerEntity player, String requestedKey) {
        Optional<ProjectContext> context = context(player, requestedKey);
        if (context.isEmpty()) {
            return failure("message.realmguard.project.not_found");
        }
        SettlementProjectRecord project = context.get().project();
        if (project.status() == ProjectStatus.COMPLETED || project.status() == ProjectStatus.CANCELLED) {
            return failure("message.realmguard.project.not_cancellable");
        }

        ServerWorld world = player.getEntityWorld();
        SettlementProjectRecord cancelled = project.cancelled();
        RecruitmentTransaction refund = null;
        if (project.reserved() > 0) {
            refund = treasury.treasuryDeposit(
                    world,
                    project.settlementId(),
                    player.getUuid(),
                    Registries.ITEM.get(project.itemId()),
                    project.reserved(),
                    "project_refund:" + project.key()
            );
            Optional<Text> issue = refund.reserve();
            if (issue.isPresent()) {
                return ProjectResult.failure(issue.get());
            }
        }
        try {
            world.setAttached(ModAttachments.REALM_WORLD_DATA, settlements.data(world).replaceProject(cancelled));
            if (refund != null) {
                refund.commit();
            }
            return ProjectResult.success(Text.translatable(
                    "message.realmguard.project.cancelled", cancelled.key(), project.reserved()
            ), cancelled);
        } catch (RuntimeException exception) {
            if (refund != null) {
                refund.rollback();
            }
            RealmWorldData current = settlements.data(world);
            world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replaceProject(project));
            return failure("message.realmguard.project.transaction_failed");
        }
    }

    public List<SettlementProjectRecord> projects(ServerPlayerEntity player) {
        return settlements.nearestOwned(player)
                .map(settlement -> settlements.data(player.getEntityWorld()).projectsFor(settlement.id()))
                .orElse(List.of());
    }

    private Optional<ProjectContext> context(ServerPlayerEntity player, String requestedKey) {
        Optional<SettlementRecord> settlement = settlements.nearestOwned(player);
        if (settlement.isEmpty()) {
            return Optional.empty();
        }
        String key;
        try {
            key = SettlementProjectRecord.normalizeKey(requestedKey);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
        return settlements.data(player.getEntityWorld()).project(settlement.get().id(), key)
                .map(project -> new ProjectContext(settlement.get(), project));
    }

    private ProjectResult failure(String translationKey) {
        return ProjectResult.failure(Text.translatable(translationKey));
    }

    private record ProjectContext(SettlementRecord settlement, SettlementProjectRecord project) {
    }
}
