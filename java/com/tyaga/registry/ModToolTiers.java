package com.tyaga.registry;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;

public class ModToolTiers {
    public static final Tier BRONZE = new ForgeTier(
            2,          // mining level (same as iron)
            360,        // durability (iron is 250)
            6.5f,       // mining speed (iron is 6.0f)
            2.0f,       // attack damage bonus
            14,         // enchantability
            BlockTags.NEEDS_IRON_TOOL,
            () -> Ingredient.of(ModItems.BRONZE_INGOT.get())
    );
}
