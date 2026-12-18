package net.hfstack.realmguard.catalog;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.hfstack.realmguard.RealmOfTheGuard;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@SuppressWarnings("deprecation")
public final class BuildingCatalog implements SimpleSynchronousResourceReloadListener {
    public static final BuildingCatalog INSTANCE = new BuildingCatalog();
    private static final String DIRECTORY = "realmguard/buildings";
    private static final Gson GSON = new Gson();

    private volatile Map<Identifier, BuildingDefinition> definitions = Map.of();

    private BuildingCatalog() {
    }

    public static void register() {
        ResourceManagerHelper.get(ResourceType.SERVER_DATA).registerReloadListener(INSTANCE);
    }

    public Optional<BuildingDefinition> get(Identifier id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public Map<Identifier, BuildingDefinition> definitions() {
        return definitions;
    }

    @Override
    public Identifier getFabricId() {
        return RealmOfTheGuard.id("building_catalog");
    }

    @Override
    public void reload(ResourceManager manager) {
        Map<Identifier, BuildingDefinition> loaded = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : manager.findResources(
                DIRECTORY,
                id -> id.getPath().endsWith(".json")
        ).entrySet()) {
            Identifier resourceId = entry.getKey();
            String path = resourceId.getPath();
            String definitionPath = path.substring(DIRECTORY.length() + 1, path.length() - ".json".length());
            Identifier definitionId = Identifier.of(resourceId.getNamespace(), definitionPath);
            try (Reader reader = entry.getValue().getReader()) {
                BuildingDefinition definition = parseDefinition(definitionId, GSON.fromJson(reader, JsonObject.class));
                if (loaded.put(definitionId, definition) != null) {
                    throw new IllegalArgumentException("Duplicate building definition " + definitionId);
                }
            } catch (IOException | RuntimeException exception) {
                RealmOfTheGuard.LOGGER.error(
                        "Failed to load building definition {} from pack {}",
                        resourceId,
                        entry.getValue().getPackId(),
                        exception
                );
            }
        }
        definitions = Map.copyOf(loaded);
        RealmOfTheGuard.LOGGER.info("Loaded {} Realm building definitions.", definitions.size());
    }

    static BuildingDefinition parseDefinition(Identifier id, JsonObject json) {
        if (json == null) {
            throw new IllegalArgumentException("Building definition must be a JSON object");
        }
        String translationKey = requiredString(json, "translation_key");
        String category = requiredString(json, "category");
        long minimumVolume = requiredLong(json, "minimum_volume");
        long maximumVolume = requiredLong(json, "maximum_volume");
        BuildingAllowedScanMode scanMode = BuildingAllowedScanMode.parse(requiredString(json, "scan_mode"));
        JsonArray requirementsJson = json.getAsJsonArray("requirements");
        if (requirementsJson == null) {
            throw new IllegalArgumentException("Missing requirements array");
        }
        java.util.List<BlockRequirement> requirements = new java.util.ArrayList<>();
        for (JsonElement element : requirementsJson) {
            JsonObject requirementJson = element.getAsJsonObject();
            String raw = requiredString(requirementJson, "block");
            boolean tag = raw.startsWith("#");
            Identifier blockId = Identifier.tryParse(tag ? raw.substring(1) : raw);
            if (blockId == null) {
                throw new IllegalArgumentException("Invalid block or tag identifier: " + raw);
            }
            requirements.add(new BlockRequirement(blockId, tag, Math.toIntExact(requiredLong(requirementJson, "minimum"))));
        }
        return new BuildingDefinition(
                id, translationKey, category, minimumVolume, maximumVolume, scanMode, requirements
        );
    }

    private static String requiredString(JsonObject json, String key) {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing string field " + key);
        }
        return value.getAsString();
    }

    private static long requiredLong(JsonObject json, String key) {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing integer field " + key);
        }
        return value.getAsLong();
    }
}
