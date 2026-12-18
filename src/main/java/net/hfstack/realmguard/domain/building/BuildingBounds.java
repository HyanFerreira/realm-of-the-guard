package net.hfstack.realmguard.domain.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;

import java.util.Objects;

public record BuildingBounds(BlockPos min, BlockPos max) {
    public static final Codec<BuildingBounds> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("min").forGetter(BuildingBounds::min),
            BlockPos.CODEC.fieldOf("max").forGetter(BuildingBounds::max)
    ).apply(instance, BuildingBounds::new));

    public BuildingBounds {
        min = Objects.requireNonNull(min, "min").toImmutable();
        max = Objects.requireNonNull(max, "max").toImmutable();
        if (min.getX() > max.getX() || min.getY() > max.getY() || min.getZ() > max.getZ()) {
            throw new IllegalArgumentException("Building bounds must be normalized");
        }
    }

    public static BuildingBounds between(BlockPos first, BlockPos second) {
        return new BuildingBounds(
                new BlockPos(
                        Math.min(first.getX(), second.getX()),
                        Math.min(first.getY(), second.getY()),
                        Math.min(first.getZ(), second.getZ())
                ),
                new BlockPos(
                        Math.max(first.getX(), second.getX()),
                        Math.max(first.getY(), second.getY()),
                        Math.max(first.getZ(), second.getZ())
                )
        );
    }

    public long volume() {
        return (long) (max.getX() - min.getX() + 1)
                * (max.getY() - min.getY() + 1)
                * (max.getZ() - min.getZ() + 1);
    }

    public int height() {
        return max.getY() - min.getY() + 1;
    }

    public boolean contains(BlockPos position) {
        return position.getX() >= min.getX() && position.getX() <= max.getX()
                && position.getY() >= min.getY() && position.getY() <= max.getY()
                && position.getZ() >= min.getZ() && position.getZ() <= max.getZ();
    }

    public boolean intersects(BuildingBounds other) {
        return min.getX() <= other.max.getX() && max.getX() >= other.min.getX()
                && min.getY() <= other.max.getY() && max.getY() >= other.min.getY()
                && min.getZ() <= other.max.getZ() && max.getZ() >= other.min.getZ();
    }
}
