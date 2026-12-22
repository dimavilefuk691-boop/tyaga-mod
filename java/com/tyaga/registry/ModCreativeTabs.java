package com.tyaga.registry;

import com.tyaga.TyagaMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TyagaMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TYAGA_TAB =
            CREATIVE_MODE_TABS.register("tyaga_tab", () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModBlocks.CRUCIBLE_FURNACE.get()))
                    .title(Component.translatable("itemGroup.tyaga"))
                    .displayItems((params, output) -> {
                        output.accept(ModBlocks.CRUCIBLE_FURNACE.get());
                        output.accept(ModBlocks.BELLOWS.get());
                        output.accept(ModBlocks.CASTING_TABLE.get());
                        output.accept(ModBlocks.TIN_ORE.get());
                        output.accept(ModBlocks.DEEPSLATE_TIN_ORE.get());
                        output.accept(ModItems.RAW_TIN.get());
                        output.accept(ModItems.TIN_INGOT.get());
                        output.accept(ModItems.BRONZE_INGOT.get());
                        output.accept(ModItems.BRONZE_PLATE.get());
                        output.accept(ModItems.BRONZE_GEAR.get());
                        output.accept(ModItems.SLAG.get());
                        output.accept(ModItems.MOLD_INGOT.get());
                        output.accept(ModItems.MOLD_PLATE.get());
                        output.accept(ModItems.MOLD_GEAR.get());
                        output.accept(ModItems.BRONZE_PICKAXE.get());
                        output.accept(ModItems.BRONZE_AXE.get());
                        output.accept(ModItems.BRONZE_SHOVEL.get());
                        output.accept(ModItems.BRONZE_SWORD.get());
                        output.accept(ModItems.BRONZE_HOE.get());
                        output.accept(ModItems.BRONZE_HELMET.get());
                        output.accept(ModItems.BRONZE_CHESTPLATE.get());
                        output.accept(ModItems.BRONZE_LEGGINGS.get());
                        output.accept(ModItems.BRONZE_BOOTS.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
