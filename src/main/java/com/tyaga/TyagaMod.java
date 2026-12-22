package com.tyaga;

import com.tyaga.registry.ModBlockEntities;
import com.tyaga.registry.ModBlocks;
import com.tyaga.registry.ModCreativeTabs;
import com.tyaga.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(TyagaMod.MOD_ID)
public class TyagaMod {
    public static final String MOD_ID = "tyaga";

    public TyagaMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
    }
}
