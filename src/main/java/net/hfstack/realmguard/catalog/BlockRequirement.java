package net.hfstack.realmguard.catalog;

import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

import java.util.Objects;

public record BlockRequirement(Identifier id, boolean tag, int minimum) {
    public BlockRequirement {
        Objects.requireNonNull(id, "id");
        if (minimum < 1) {
            throw new IllegalArgumentException("Building requirement minimum must be positive");
        }
    }

    public String key() {
        return (tag ? "#" : "") + id;
    }

    public boolean matches(BlockState state) {
        return tag
                ? state.isIn(TagKey.of(RegistryKeys.BLOCK, id))
                : Registries.BLOCK.getId(state.getBlock()).equals(id);
    }
}
