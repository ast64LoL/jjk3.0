package com.jjk;

import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public class JjkArmorMaterial implements ArmorMaterial {
    private final String name;

    /** name вида "jjk:gojo" -> текстуры assets/jjk/textures/models/armor/gojo_layer_1.png */
    public JjkArmorMaterial(String name) {
        this.name = name;
    }

    @Override
    public int getDurability(ArmorItem.Type type) {
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * 30;
    }

    @Override
    public int getProtection(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 3;
            case CHESTPLATE -> 8;
            case LEGGINGS -> 6;
            case BOOTS -> 3;
        };
    }

    @Override public int getEnchantability() { return 15; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(Items.LEATHER); }
    @Override public String getName() { return name; }
    @Override public float getToughness() { return 2.0f; }
    @Override public float getKnockbackResistance() { return 0.05f; }
}
