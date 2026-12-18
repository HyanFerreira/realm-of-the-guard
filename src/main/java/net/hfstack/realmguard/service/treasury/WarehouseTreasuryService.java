package net.hfstack.realmguard.service.treasury;

import net.hfstack.rallyguard.api.recruitment.RecruitmentTransaction;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.settlement.TreasuryTransactionRecord;
import net.hfstack.realmguard.attachment.ModAttachments;
import net.hfstack.realmguard.service.SettlementService;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class WarehouseTreasuryService {
    public static final Identifier WAREHOUSE_TYPE = Identifier.of("realmguard", "warehouse");

    private final SettlementService settlements = new SettlementService();

    public boolean hasActiveWarehouse(ServerWorld world, UUID settlementId) {
        return settlements.data(world).buildingsFor(settlementId).stream().anyMatch(this::isActiveWarehouse);
    }

    public int count(ServerWorld world, UUID settlementId, Item item) {
        int total = 0;
        for (Inventory inventory : inventories(world, settlementId)) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (stack.isOf(item)) {
                    total = Math.addExact(total, stack.getCount());
                }
            }
        }
        return total;
    }

    public RecruitmentTransaction recruitmentPayment(
            ServerWorld world,
            UUID settlementId,
            UUID actorId,
            Item item,
            int cost,
            String reason
    ) {
        return new TreasuryTransaction(world, settlementId, actorId, item, cost, reason);
    }

    public RecruitmentTransaction treasuryDeposit(
            ServerWorld world,
            UUID settlementId,
            UUID actorId,
            Item item,
            int amount,
            String reason
    ) {
        return new TreasuryDepositTransaction(world, settlementId, actorId, item, amount, reason);
    }

    private List<Inventory> inventories(ServerWorld world, UUID settlementId) {
        Set<Inventory> unique = Collections.newSetFromMap(new IdentityHashMap<>());
        for (BuildingRecord building : settlements.data(world).buildingsFor(settlementId)) {
            if (!isActiveWarehouse(building)) {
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

    private boolean isActiveWarehouse(BuildingRecord building) {
        return building.status() == BuildingStatus.ACTIVE && building.type().equals(WAREHOUSE_TYPE);
    }

    private final class TreasuryTransaction implements RecruitmentTransaction {
        private final ServerWorld world;
        private final UUID settlementId;
        private final UUID actorId;
        private final Item item;
        private final int cost;
        private final String reason;
        private final UUID transactionId = UUID.randomUUID();
        private final List<SlotBackup> backups = new ArrayList<>();
        private boolean reserved;
        private boolean rolledBack;
        private boolean committed;

        private TreasuryTransaction(
                ServerWorld world,
                UUID settlementId,
                UUID actorId,
                Item item,
                int cost,
                String reason
        ) {
            if (cost < 0) {
                throw new IllegalArgumentException("Treasury cost cannot be negative");
            }
            this.world = world;
            this.settlementId = settlementId;
            this.actorId = actorId;
            this.item = item;
            this.cost = cost;
            this.reason = reason;
        }

        @Override
        public Optional<Text> reserve() {
            if (reserved) {
                throw new IllegalStateException("Treasury transaction was already reserved");
            }
            if (!hasActiveWarehouse(world, settlementId) || count(world, settlementId, item) < cost) {
                return Optional.of(Text.translatable(
                        "message.realmguard.recruitment.treasury_missing",
                        cost,
                        item.getName()
                ));
            }

            int remaining = cost;
            for (Inventory inventory : inventories(world, settlementId)) {
                for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
                    ItemStack stack = inventory.getStack(slot);
                    if (!stack.isOf(item)) {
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
                return Optional.of(Text.translatable(
                        "message.realmguard.recruitment.treasury_changed"
                ));
            }
            reserved = true;
            return Optional.empty();
        }

        @Override
        public void commit() {
            if (!reserved || rolledBack) {
                throw new IllegalStateException("Cannot commit an inactive treasury transaction");
            }
            if (cost == 0) {
                committed = true;
                return;
            }
            var current = settlements.data(world);
            var settlement = current.byId(settlementId).orElseThrow();
            var transaction = new TreasuryTransactionRecord(
                    transactionId,
                    actorId,
                    Registries.ITEM.getId(item),
                    -cost,
                    reason,
                    world.getTime()
            );
            world.setAttached(
                    ModAttachments.REALM_WORLD_DATA,
                    current.replace(settlement.withTreasuryTransaction(transaction))
            );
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
            if (committed && cost > 0) {
                var current = settlements.data(world);
                current.byId(settlementId).ifPresent(settlement -> world.setAttached(
                        ModAttachments.REALM_WORLD_DATA,
                        current.replace(settlement.withoutTreasuryTransaction(transactionId))
                ));
            }
            rolledBack = true;
        }
    }

    private final class TreasuryDepositTransaction implements RecruitmentTransaction {
        private final ServerWorld world;
        private final UUID settlementId;
        private final UUID actorId;
        private final Item item;
        private final int amount;
        private final String reason;
        private final UUID transactionId = UUID.randomUUID();
        private final List<SlotBackup> backups = new ArrayList<>();
        private boolean reserved;
        private boolean rolledBack;
        private boolean committed;

        private TreasuryDepositTransaction(
                ServerWorld world,
                UUID settlementId,
                UUID actorId,
                Item item,
                int amount,
                String reason
        ) {
            if (amount <= 0) {
                throw new IllegalArgumentException("Treasury deposit must be positive");
            }
            this.world = world;
            this.settlementId = settlementId;
            this.actorId = actorId;
            this.item = item;
            this.amount = amount;
            this.reason = reason;
        }

        @Override
        public Optional<Text> reserve() {
            if (reserved) {
                throw new IllegalStateException("Treasury deposit was already reserved");
            }
            List<Inventory> available = inventories(world, settlementId);
            if (available.isEmpty() || capacity(available, item) < amount) {
                return Optional.of(Text.translatable("message.realmguard.project.refund_no_space"));
            }

            int remaining = amount;
            for (Inventory inventory : available) {
                for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
                    ItemStack stack = inventory.getStack(slot);
                    if (!stack.isOf(item) || stack.getCount() >= stack.getMaxCount()) {
                        continue;
                    }
                    backups.add(new SlotBackup(inventory, slot, stack.copy()));
                    int inserted = Math.min(remaining, stack.getMaxCount() - stack.getCount());
                    stack.increment(inserted);
                    remaining -= inserted;
                    inventory.markDirty();
                }
            }
            for (Inventory inventory : available) {
                for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
                    if (!inventory.getStack(slot).isEmpty()) {
                        continue;
                    }
                    backups.add(new SlotBackup(inventory, slot, ItemStack.EMPTY));
                    int inserted = Math.min(remaining, item.getDefaultStack().getMaxCount());
                    inventory.setStack(slot, new ItemStack(item, inserted));
                    remaining -= inserted;
                    inventory.markDirty();
                }
            }
            if (remaining != 0) {
                rollback();
                return Optional.of(Text.translatable("message.realmguard.project.refund_no_space"));
            }
            reserved = true;
            return Optional.empty();
        }

        @Override
        public void commit() {
            if (!reserved || rolledBack) {
                throw new IllegalStateException("Cannot commit an inactive treasury deposit");
            }
            var current = settlements.data(world);
            var settlement = current.byId(settlementId).orElseThrow();
            var transaction = new TreasuryTransactionRecord(
                    transactionId, actorId, Registries.ITEM.getId(item), amount, reason, world.getTime()
            );
            world.setAttached(
                    ModAttachments.REALM_WORLD_DATA,
                    current.replace(settlement.withTreasuryTransaction(transaction))
            );
            committed = true;
        }

        @Override
        public void rollback() {
            if (rolledBack) {
                return;
            }
            restore(backups);
            if (committed) {
                var current = settlements.data(world);
                current.byId(settlementId).ifPresent(settlement -> world.setAttached(
                        ModAttachments.REALM_WORLD_DATA,
                        current.replace(settlement.withoutTreasuryTransaction(transactionId))
                ));
            }
            rolledBack = true;
        }
    }

    private int capacity(List<Inventory> inventories, Item item) {
        int capacity = 0;
        for (Inventory inventory : inventories) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (stack.isEmpty()) {
                    capacity = Math.addExact(capacity, item.getDefaultStack().getMaxCount());
                } else if (stack.isOf(item)) {
                    capacity = Math.addExact(capacity, stack.getMaxCount() - stack.getCount());
                }
            }
        }
        return capacity;
    }

    private void restore(List<SlotBackup> backups) {
        for (int index = backups.size() - 1; index >= 0; index--) {
            SlotBackup backup = backups.get(index);
            backup.inventory().setStack(backup.slot(), backup.original().copy());
            backup.inventory().markDirty();
        }
    }

    private record SlotBackup(Inventory inventory, int slot, ItemStack original) {
    }
}
