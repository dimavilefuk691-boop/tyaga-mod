package com.tyaga.block;

import com.tyaga.blockentity.CrucibleFurnaceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class BellowsBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BellowsBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            Direction dir = state.getValue(FACING);
            double x = pos.getX() + 0.5 + dir.getStepX() * 0.6;
            double y = pos.getY() + 0.5;
            double z = pos.getZ() + 0.5 + dir.getStepZ() * 0.6;
            for (int i = 0; i < 4; i++) {
                level.addParticle(ParticleTypes.CLOUD, x, y, z,
                        dir.getStepX() * 0.08, 0.02, dir.getStepZ() * 0.08);
            }
            return InteractionResult.SUCCESS;
        }

        Direction facing = state.getValue(FACING);
        BlockPos targetPos = pos.relative(facing);
        BlockState targetState = level.getBlockState(targetPos);

        if (targetState.getBlock() instanceof CrucibleFurnaceBlock) {
            BlockPos lowerPos = targetState.getValue(CrucibleFurnaceBlock.HALF) == DoubleBlockHalf.UPPER
                    ? targetPos.below() : targetPos;
            BlockEntity be = level.getBlockEntity(lowerPos);
            if (be instanceof CrucibleFurnaceBlockEntity furnace) {
                furnace.pumpBellows(75.0f);
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35f, 0.6f);
                player.causeFoodExhaustion(0.05f);
                return InteractionResult.CONSUME;
            }
        }

        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.BLOCKS, 0.6f, 0.7f);
        return InteractionResult.CONSUME;
    }
}
