package net.hfstack.realmguard.service.military;

import dev.sterner.guardvillagers.common.entity.GuardEntity;
import net.hfstack.rallyguard.api.recruitment.RecruitmentTransaction;
import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.domain.settlement.TreasuryTransactionRecord;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ArmoryService {
    public static final Identifier ARMORY_TYPE = Identifier.of("realmguard", "armory");

    private final SettlementService settlements = new SettlementService();
    private final Map<UUID, MilitaryEquipmentTier> committedKits = new ConcurrentHashMap<>();

    public boolean hasActiveArmory(ServerWorld world, UUID settlementId) {
        return settlements.data(world).buildingsFor(settlementId).stream().anyMatch(this::isActiveArmory);
    }

    public Optional<MilitaryEquipmentTier> bestAvailableTier(ServerWorld world, UUID settlementId) {
        List<Inventory> inventories = inventories(world, settlementId);
        MilitaryEquipmentTier[] tiers = MilitaryEquipmentTier.values();
        for (int index = tiers.length - 1; index >= 0; index--) {
            MilitaryEquipmentTier tier = tiers[index];
            if (tier.requirements().entrySet().stream()
                    .allMatch(entry -> count(inventories, entry.getKey()) >= entry.getValue())) {
                return Optional.of(tier);
            }
        }
        return Optional.empty();
    }

    public RecruitmentTransaction equipmentReservation(
            ServerWorld world,
            UUID settlementId,
            UUID actorId,
            UUID guardId,
            MilitaryEquipmentTier tier
    ) {
        return new ArmoryTransaction(world, settlementId, actorId, guardId, tier);
    }

    public void equipCommittedKit(GuardEntity guard) {
        MilitaryEquipmentTier tier = committedKits.remove(guard.getUuid());
        if (tier == null) {
            return;
        }
        tier.equipment().forEach(guard::equipStack);
    }

    private int count(List<Inventory> inventories, Item item) {
        int total = 0;
        for (Inventory inventory : inventories) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (inventory.getStack(slot).isOf(item)) {
                    total = Math.addExact(total, inventory.getStack(slot).getCount());
                }
            }
        }
        return total;
    }

    private List<Inventory> inventories(ServerWorld world, UUID settlementId) {
        Set<Inventory> unique = Collections.newSetFromMap(new IdentityHashMap<>());
        for (BuildingRecord building : settlements.data(world).buildingsFor(settlementId)) {
            if (!isActiveArmory(building)) {
                continue;
            }
            for (BlockPos position : BlockPos.iterate(building.bounds().min(), building.bounds().max())) {
                if (world.getBlockEntity(position) instanceof Inventory inventory) {
                    unique.add(inventory);
                }
            }
        }
        return List.copyOf(unique);
    }

    private boolean isActiveArmory(BuildingRecord building) {
        return building.status() == BuildingStatus.ACTIVE && building.type().equals(ARMORY_TYPE);
    }

    private final class ArmoryTransaction implements RecruitmentTransaction {
        private final ServerWorld world;
        private final UUID settlementId;
        private final UUID actorId;
        private final UUID guardId;
        private final MilitaryEquipmentTier tier;
        private final List<SlotBackup> backups = new ArrayList<>();
        private final List<UUID> auditIds = new ArrayList<>();
        private boolean reserved;
        private boolean committed;
        private boolean rolledBack;

        private ArmoryTransaction(
                ServerWorld world,
                UUID settlementId,
                UUID actorId,
                UUID guardId,
                MilitaryEquipmentTier tier
        ) {
            this.world = world;
            this.settlementId = settlementId;
            this.actorId = actorId;
            this.guardId = guardId;
            this.tier = tier;
        }

        @Override
        public Optional<Text> reserve() {
            if (reserved) {
                throw new IllegalStateException("Armory transaction was already reserved");
            }
            List<Inventory> available = inventories(world, settlementId);
            for (Map.Entry<Item, Integer> requirement : tier.requirements().entrySet()) {
                if (count(available, requirement.getKey()) < requirement.getValue()) {
                    return Optional.of(Text.translatable("message.realmguard.recruitment.equipment_changed"));
                }
            }
            for (Map.Entry<Item, Integer> requirement : tier.requirements().entrySet()) {
                int remaining = requirement.getValue();
                for (Inventory inventory : available) {
                    for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
                        ItemStack stack = inventory.getStack(slot);
                        if (!stack.isOf(requirement.getKey())) {
                            continue;
                        }
                        backups.add(new SlotBackup(inventory, slot, stack.copy()));
                        int removed = Math.min(remaining, stack.getCount());
                        stack.decrement(removed);
                        remaining -= removed;
                        inventory.markDirty();
                    }
                }
                if (remaining != 0) {
                    rollback();
                    return Optional.of(Text.translatable("message.realmguard.recruitment.equipment_changed"));
                }
            }
            reserved = true;
            return Optional.empty();
        }

        @Override
        public void commit() {
            if (!reserved || rolledBack) {
                throw new IllegalStateException("Cannot commit an inactive armory transaction");
            }
            var current = settlements.data(world);
            SettlementRecord settlement = current.byId(settlementId).orElseThrow();
            for (Map.Entry<Item, Integer> requirement : tier.requirements().entrySet()) {
                UUID auditId = UUID.randomUUID();
                auditIds.add(auditId);
                settlement = settlement.withTreasuryTransaction(new TreasuryTransactionRecord(
                        auditId,
                        actorId,
                        Registries.ITEM.getId(requirement.getKey()),
                        -requirement.getValue(),
                        "guard_equipment:" + tier.id(),
                        world.getTime()
                ));
            }
            world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replace(settlement));
            committedKits.put(guardId, tier);
            committed = true;
        }

        @Override
        public void rollback() {
            if (rolledBack) {
                return;
            }
            for (int index = backups.size() - 1; index >= 0; index--) {
                SlotBackup backup = backups.get(index);
                backup.inventory().setStack(backup.slot(), backup.original().copy());
                backup.inventory().markDirty();
            }
            committedKits.remove(guardId);
            if (committed) {
                var current = settlements.data(world);
                SettlementRecord settlement = current.byId(settlementId).orElseThrow();
                for (UUID auditId : auditIds) {
                    settlement = settlement.withoutTreasuryTransaction(auditId);
                }
                world.setAttached(ModAttachments.REALM_WORLD_DATA, current.replace(settlement));
            }
            rolledBack = true;
        }
    }

    private record SlotBackup(Inventory inventory, int slot, ItemStack original) {
    }
}
