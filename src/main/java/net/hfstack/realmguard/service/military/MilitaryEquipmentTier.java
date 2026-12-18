package net.hfstack.realmguard.service.military;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

public enum MilitaryEquipmentTier {
    LEATHER(
            Items.STONE_SWORD,
            Items.LEATHER_HELMET,
            Items.LEATHER_CHESTPLATE,
            Items.LEATHER_LEGGINGS,
            Items.LEATHER_BOOTS
    ),
    IRON(
            Items.IRON_SWORD,
            Items.IRON_HELMET,
            Items.IRON_CHESTPLATE,
            Items.IRON_LEGGINGS,
            Items.IRON_BOOTS
    ),
    DIAMOND(
            Items.DIAMOND_SWORD,
            Items.DIAMOND_HELMET,
            Items.DIAMOND_CHESTPLATE,
            Items.DIAMOND_LEGGINGS,
            Items.DIAMOND_BOOTS
    );

    private final Item weapon;
    private final Item helmet;
    private final Item chestplate;
    private final Item leggings;
    private final Item boots;

    MilitaryEquipmentTier(Item weapon, Item helmet, Item chestplate, Item leggings, Item boots) {
        this.weapon = weapon;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
    }

    public Map<Item, Integer> requirements() {
        Map<Item, Integer> requirements = new LinkedHashMap<>();
        requirements.put(weapon, 1);
        requirements.put(helmet, 1);
        requirements.put(chestplate, 1);
        requirements.put(leggings, 1);
        requirements.put(boots, 1);
        return Map.copyOf(requirements);
    }

    public Map<EquipmentSlot, ItemStack> equipment() {
        return Map.of(
                EquipmentSlot.MAINHAND, new ItemStack(weapon),
                EquipmentSlot.HEAD, new ItemStack(helmet),
                EquipmentSlot.CHEST, new ItemStack(chestplate),
                EquipmentSlot.LEGS, new ItemStack(leggings),
                EquipmentSlot.FEET, new ItemStack(boots)
        );
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
