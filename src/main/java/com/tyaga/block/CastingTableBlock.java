package com.tyaga.block;

import com.tyaga.blockentity.CrucibleFurnaceBlockEntity;
import com.tyaga.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

public class CastingTableBlock extends Block {
    public CastingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        ItemStack held = player.getItemInHand(hand);
        ItemStack result = ItemStack.EMPTY;
        int cost = 0;

        if (held.is(ModItems.MOLD_INGOT.get())) {
            cost = 100;
            result = new ItemStack(ModItems.BRONZE_INGOT.get());
        } else if (held.is(ModItems.MOLD_PLATE.get())) {
            cost = 100;
            result = new ItemStack(ModItems.BRONZE_PLATE.get());
        } else if (held.is(ModItems.MOLD_GEAR.get())) {
            cost = 200;
            result = new ItemStack(ModItems.BRONZE_GEAR.get());
        } else {
            player.displayClientMessage(Component.literal("Возьми в руку форму (слиток, пластина или шестерня)."), true);
            return InteractionResult.CONSUME;
        }

        CrucibleFurnaceBlockEntity furnace = findNearbyFurnace(level, pos);
        if (furnace == null) {
            player.displayClientMessage(Component.literal("Поставь литейный стол вплотную к тигельной печи."), true);
            return InteractionResult.CONSUME;
        }

        if (furnace.consumeMoltenBronze(cost)) {
            if (!player.addItem(result)) {
                player.drop(result, false);
            }
            level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.9f);
            return InteractionResult.CONSUME;
        }

        player.displayClientMessage(Component.literal(
                String.format("Недостаточно жидкой бронзы! Нужно %d ед. (сейчас %d ед.).", cost, furnace.getMoltenBronze())
        ), true);
        return InteractionResult.CONSUME;
    }

    private CrucibleFurnaceBlockEntity findNearbyFurnace(Level level, BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(dir);
            BlockState ns = level.getBlockState(neighbor);
            if (ns.getBlock() instanceof CrucibleFurnaceBlock) {
                BlockPos lowerPos = ns.getValue(CrucibleFurnaceBlock.HALF) == DoubleBlockHalf.UPPER
                        ? neighbor.below() : neighbor;
                BlockEntity be = level.getBlockEntity(lowerPos);
                if (be instanceof CrucibleFurnaceBlockEntity furnace) {
                    return furnace;
                }
            }
        }
        return null;
    }
}
