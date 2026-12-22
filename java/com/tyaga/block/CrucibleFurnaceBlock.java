package com.tyaga.block;

import com.tyaga.blockentity.CrucibleFurnaceBlockEntity;
import com.tyaga.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;

public class CrucibleFurnaceBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty HAS_MOLTEN = BooleanProperty.create("has_molten");

    public CrucibleFurnaceBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(LIT, false)
                .setValue(HAS_MOLTEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, LIT, HAS_MOLTEN);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(ctx)) {
            return this.defaultBlockState()
                    .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                    .setValue(HALF, DoubleBlockHalf.LOWER);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (dir.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER == (dir == Direction.UP))) {
            if (!neighborState.is(this) || neighborState.getValue(HALF) == half) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative()) {
            DoubleBlockHalf half = state.getValue(HALF);
            if (half == DoubleBlockHalf.UPPER) {
                BlockPos lowerPos = pos.below();
                BlockState lowerState = level.getBlockState(lowerPos);
                if (lowerState.is(this) && lowerState.getValue(HALF) == DoubleBlockHalf.LOWER) {
                    level.setBlock(lowerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        BlockEntity be = level.getBlockEntity(lowerPos);
        if (!(be instanceof CrucibleFurnaceBlockEntity furnace)) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        boolean isUpper = state.getValue(HALF) == DoubleBlockHalf.UPPER;

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        // Shift + ПКМ пустой рукой по верхней части: выгрузить слиток/шлак (пока без литейного стола)
        if (player.isShiftKeyDown() && held.isEmpty() && isUpper) {
            ItemStack out = furnace.extractOutput();
            if (!out.isEmpty()) {
                if (!player.addItem(out)) {
                    player.drop(out, false);
                }
                level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.1f);
                return InteractionResult.CONSUME;
            }
        }

        // Shift + ПКМ пустой рукой: статус печи
        if (player.isShiftKeyDown() && held.isEmpty()) {
            player.displayClientMessage(Component.literal(
                    String.format("Жар: %.0f°C | Тяга: %.0f%% | Топливо: %d | Шихта: %d | Бронза: %d | Шлак: %d",
                            furnace.getTemperature(),
                            furnace.getDamperOpen() * 100,
                            furnace.getBurnTime(),
                            furnace.getInputCount(),
                            furnace.getMoltenBronze() / 100,
                            furnace.getSlagCount())
            ), true);
            return InteractionResult.CONSUME;
        }

        // Нижняя часть: загрузка топлива
        if (!isUpper) {
            int burnTicks = ForgeHooks.getBurnTime(held, RecipeType.SMELTING);
            if (burnTicks > 0 && furnace.addFuel(burnTicks)) {
                if (!player.isCreative()) {
                    held.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 0.8f);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }

        // Верхняя часть пустой рукой: переключение вьюшки (заслонки)
        if (held.isEmpty()) {
            float nextDamper = furnace.cycleDamper();
            level.playSound(null, pos,
                    nextDamper > 0.5f ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                    SoundSource.BLOCKS, 0.8f, 0.9f + nextDamper * 0.2f);
            player.displayClientMessage(Component.literal(
                    "Заслонка: " + (nextDamper < 0.3f ? "Прикрыта" : nextDamper < 0.8f ? "Средне" : "На полную")
            ), true);
            return InteractionResult.CONSUME;
        }

        // Верхняя часть с медью/оловом: кидаем в тигель
        if (furnace.addChargeItem(held)) {
            if (!player.isCreative()) {
                held.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6f, 0.7f);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;

        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            double x = pos.getX() + 0.82 + (random.nextDouble() - 0.5) * 0.1;
            double y = pos.getY() + 1.55;
            double z = pos.getZ() + 0.82 + (random.nextDouble() - 0.5) * 0.1;
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0.0, 0.06, 0.0);
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.FLAME, x, y - 0.1, z, 0.0, 0.02, 0.0);
            }
            if (state.getValue(HAS_MOLTEN)) {
                double mx = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.35;
                double my = pos.getY() + 1.08;
                double mz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.35;
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.LAVA, mx, my, mz, 0.0, 0.02, 0.0);
                }
                if (random.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, mx, my, mz, 0.0, 0.03, 0.0);
                }
                if (random.nextInt(12) == 0) {
                    level.playLocalSound(mx, my, mz,
                            SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.45f, 0.9f + random.nextFloat() * 0.3f, false);
                }
            }
        } else if (random.nextInt(4) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8f, 0.8f + random.nextFloat() * 0.3f, false);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER
                ? new CrucibleFurnaceBlockEntity(pos, state)
                : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.CRUCIBLE_FURNACE.get(), CrucibleFurnaceBlockEntity::serverTick);
    }
}
