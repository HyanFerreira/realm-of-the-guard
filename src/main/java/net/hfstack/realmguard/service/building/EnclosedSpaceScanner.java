package net.hfstack.realmguard.service.building;

import net.hfstack.realmguard.domain.building.BuildingBounds;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public final class EnclosedSpaceScanner {
    public static final int MAXIMUM_RADIUS = 24;
    public static final int MAXIMUM_HEIGHT = 32;
    public static final int MAXIMUM_INTERIOR_CELLS = 4_096;
    public static final int MAXIMUM_BLOCK_BUDGET = 8_192;
    public static final long MAXIMUM_VOLUME = 32_768L;
    private static final long MAXIMUM_NANOS = 20_000_000L;

    public Scan scan(ServerWorld world, BlockPos seed) {
        if (!isPassable(world, seed)) {
            return Scan.failure(BuildingScanOutcome.START_BLOCKED, 0);
        }

        Queue<BlockPos> pending = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        pending.add(seed.toImmutable());
        visited.add(seed.asLong());
        int inspected = 0;
        int minX = seed.getX();
        int minY = seed.getY();
        int minZ = seed.getZ();
        int maxX = seed.getX();
        int maxY = seed.getY();
        int maxZ = seed.getZ();
        long deadline = System.nanoTime() + MAXIMUM_NANOS;

        while (!pending.isEmpty()) {
            if (visited.size() > MAXIMUM_INTERIOR_CELLS
                    || inspected >= MAXIMUM_BLOCK_BUDGET
                    || System.nanoTime() > deadline) {
                return Scan.failure(BuildingScanOutcome.LIMIT_EXCEEDED, inspected);
            }
            BlockPos current = pending.remove();
            inspected++;
            minX = Math.min(minX, current.getX());
            minY = Math.min(minY, current.getY());
            minZ = Math.min(minZ, current.getZ());
            maxX = Math.max(maxX, current.getX());
            maxY = Math.max(maxY, current.getY());
            maxZ = Math.max(maxZ, current.getZ());

            for (Direction direction : Direction.values()) {
                BlockPos neighbor = current.offset(direction);
                if (!world.isInBuildLimit(neighbor) || !isPassable(world, neighbor)) {
                    continue;
                }
                int deltaY = Math.abs(neighbor.getY() - seed.getY());
                double squaredDistance = neighbor.getSquaredDistance(seed);
                if (deltaY > MAXIMUM_HEIGHT || squaredDistance > MAXIMUM_RADIUS * MAXIMUM_RADIUS) {
                    return Scan.failure(BuildingScanOutcome.LEAKED, inspected);
                }
                if (visited.add(neighbor.asLong())) {
                    pending.add(neighbor.toImmutable());
                }
            }
        }

        BuildingBounds interior = new BuildingBounds(
                new BlockPos(minX, minY, minZ),
                new BlockPos(maxX, maxY, maxZ)
        );
        BuildingBounds structure = new BuildingBounds(
                interior.min().add(-1, -1, -1),
                interior.max().add(1, 1, 1)
        );
        if (structure.height() > MAXIMUM_HEIGHT || structure.volume() > MAXIMUM_VOLUME) {
            return Scan.failure(BuildingScanOutcome.LIMIT_EXCEEDED, inspected);
        }
        return new Scan(BuildingScanOutcome.SUCCESS, structure, visited.size(), inspected);
    }

    private static boolean isPassable(ServerWorld world, BlockPos position) {
        return world.getBlockState(position).getCollisionShape(world, position).isEmpty();
    }

    public record Scan(BuildingScanOutcome outcome, BuildingBounds bounds, int interiorCells, int inspectedBlocks) {
        public boolean succeeded() {
            return outcome == BuildingScanOutcome.SUCCESS;
        }

        private static Scan failure(BuildingScanOutcome outcome, int inspectedBlocks) {
            return new Scan(outcome, null, 0, inspectedBlocks);
        }
    }
}
