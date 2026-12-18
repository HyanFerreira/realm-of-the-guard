package net.hfstack.realmguard.catalog;

import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Objects;

public record BuildingDefinition(
        Identifier id,
        String translationKey,
        String category,
        long minimumVolume,
        long maximumVolume,
        BuildingAllowedScanMode scanMode,
        List<BlockRequirement> requirements
) {
    public BuildingDefinition {
        Objects.requireNonNull(id, "id");
        translationKey = Objects.requireNonNull(translationKey, "translationKey");
        category = Objects.requireNonNull(category, "category");
        Objects.requireNonNull(scanMode, "scanMode");
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        if (translationKey.isBlank() || category.isBlank() || minimumVolume < 1 || maximumVolume < minimumVolume) {
            throw new IllegalArgumentException("Invalid building definition metadata for " + id);
        }
        if (requirements.isEmpty()) {
            throw new IllegalArgumentException("Building definition requires at least one block requirement: " + id);
        }
    }
}
