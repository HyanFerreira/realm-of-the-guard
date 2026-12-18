package net.hfstack.realmguard.event;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.hfstack.realmguard.domain.building.BuildingRecord;
import net.hfstack.realmguard.domain.building.BuildingStatus;
import net.hfstack.realmguard.domain.settlement.SettlementRecord;
import net.hfstack.realmguard.service.SettlementService;
import net.hfstack.realmguard.service.treasury.WarehouseTreasuryService;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

public final class TreasuryProtectionEvents {
    private static final SettlementService SETTLEMENTS = new SettlementService();

    private TreasuryProtectionEvents() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!(world instanceof ServerWorld serverWorld)
                    || !(player instanceof ServerPlayerEntity serverPlayer)
                    || !(world.getBlockEntity(hitResult.getBlockPos()) instanceof Inventory)) {
                return ActionResult.PASS;
            }
            if (authorized(serverWorld, hitResult.getBlockPos(), serverPlayer)) {
                return ActionResult.PASS;
            }
            serverPlayer.sendMessage(Text.translatable("message.realmguard.treasury.protected"), true);
            return ActionResult.FAIL;
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, position, state, blockEntity) -> {
            if (!(world instanceof ServerWorld serverWorld)
                    || !(player instanceof ServerPlayerEntity serverPlayer)
                    || !(blockEntity instanceof Inventory)) {
                return true;
            }
            if (authorized(serverWorld, position, serverPlayer)) {
                return true;
            }
            serverPlayer.sendMessage(Text.translatable("message.realmguard.treasury.protected"), true);
            return false;
        });
    }

    private static boolean authorized(ServerWorld world, BlockPos position, ServerPlayerEntity player) {
        Optional<BuildingRecord> protectedWarehouse = SETTLEMENTS.data(world).buildings().stream()
                .filter(building -> building.status() == BuildingStatus.ACTIVE)
                .filter(building -> building.type().equals(WarehouseTreasuryService.WAREHOUSE_TYPE))
                .filter(building -> building.bounds().contains(position))
                .findFirst();
        if (protectedWarehouse.isEmpty()) {
            return true;
        }
        return SETTLEMENTS.data(world).byId(protectedWarehouse.get().settlementId())
                .map(SettlementRecord::ruler)
                .filter(player.getUuid()::equals)
                .isPresent();
    }
}
