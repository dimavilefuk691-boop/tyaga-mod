package com.tyaga.registry;

import com.tyaga.TyagaMod;
import com.tyaga.blockentity.CrucibleFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, TyagaMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<CrucibleFurnaceBlockEntity>> CRUCIBLE_FURNACE =
            BLOCK_ENTITIES.register("crucible_furnace", () ->
                    BlockEntityType.Builder.of(
                            CrucibleFurnaceBlockEntity::new,
                            ModBlocks.CRUCIBLE_FURNACE.get()
                    ).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
