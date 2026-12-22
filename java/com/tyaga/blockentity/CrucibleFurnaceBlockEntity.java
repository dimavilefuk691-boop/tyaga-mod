package com.tyaga.blockentity;

import com.tyaga.block.CrucibleFurnaceBlock;
import com.tyaga.registry.ModBlockEntities;
import com.tyaga.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public class CrucibleFurnaceBlockEntity extends BlockEntity {
    public static final float AMBIENT_TEMP = 20.0f;
    public static final float MAX_SAFE_TEMP = 1220.0f;

    public static final float MELT_TIN = 232.0f;
    public static final float MELT_BRONZE = 950.0f;
    public static final float MELT_COPPER = 1085.0f;

    private static final int MAX_BURN_TIME = 16000;
    private static final int MAX_CHARGE_COUNT = 16;

    private float temperature = AMBIENT_TEMP;
    private int burnTime = 0;
    private float fuelMaxTemp = 820.0f;
    private float damperOpen = 0.5f;
    private float bellowsBoost = 0.0f;

    private int solidCopper = 0;
    private int solidTin = 0;

    private int moltenCopper = 0;
    private int moltenTin = 0;
    private int moltenBronze = 0;
    private int slagCount = 0;
    private int overheatTicks = 0;

    public CrucibleFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRUCIBLE_FURNACE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleFurnaceBlockEntity be) {
                float draft = be.calculateDraft(level, pos);

        if (be.burnTime > 0) {
            be.burnTime--;
            float targetTemp = be.fuelMaxTemp * (0.75f + 0.50f * draft) + be.bellowsBoost;
            float heatingRate = 0.08f * (0.5f + draft);

            if (be.temperature < targetTemp) {
                be.temperature = Math.min(targetTemp, be.temperature + heatingRate);
            } else {
                be.temperature = Math.max(targetTemp, be.temperature - 0.04f);
            }
        } else {
            float cooling = (be.temperature - AMBIENT_TEMP) * 0.0012f;
            be.temperature = Math.max(AMBIENT_TEMP, be.temperature - Math.max(0.02f, cooling));
        }

        if (be.bellowsBoost > 0.0f) {
            be.bellowsBoost = Math.max(0.0f, be.bellowsBoost - 0.35f);
        }

        if (be.solidTin > 0 && be.temperature >= MELT_TIN) {
            be.solidTin--;
            be.moltenTin += 100;
            level.playSound(null, pos.above(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.7f, 1.2f);
        }

        if (be.solidCopper > 0 && be.temperature >= MELT_COPPER) {
            be.solidCopper--;
            be.moltenCopper += 100;
            level.playSound(null, pos.above(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.8f, 0.9f);
        }

        if (be.temperature >= MELT_BRONZE && be.moltenCopper >= 300 && be.moltenTin >= 100) {
            be.moltenCopper -= 300;
            be.moltenTin -= 100;
            be.moltenBronze += 400;
            level.playSound(null, pos.above(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 0.8f);
        }

        if (be.temperature > MAX_SAFE_TEMP && (be.moltenCopper + be.moltenTin + be.moltenBronze) >= 100) {
            be.overheatTicks++;
            if (be.overheatTicks >= 100) {
                be.overheatTicks = 0;
                if (be.moltenBronze >= 100) be.moltenBronze -= 100;
                else if (be.moltenCopper >= 100) be.moltenCopper -= 100;
                else if (be.moltenTin >= 100) be.moltenTin -= 100;
                be.slagCount++;
                level.playSound(null, pos.above(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.9f, 0.6f);
            }
        } else {
            be.overheatTicks = 0;
        }

        boolean isLit = be.burnTime > 0;
        boolean hasMolten = (be.moltenCopper + be.moltenTin + be.moltenBronze) > 0;
        if (state.getValue(CrucibleFurnaceBlock.LIT) != isLit
                || state.getValue(CrucibleFurnaceBlock.HAS_MOLTEN) != hasMolten) {
            level.setBlock(pos, state
                    .setValue(CrucibleFurnaceBlock.LIT, isLit)
                    .setValue(CrucibleFurnaceBlock.HAS_MOLTEN, hasMolten), Block.UPDATE_CLIENTS);
            BlockPos upperPos = pos.above();
            BlockState upperState = level.getBlockState(upperPos);
            if (upperState.is(state.getBlock()) && upperState.getValue(CrucibleFurnaceBlock.HALF) == DoubleBlockHalf.UPPER) {
                level.setBlock(upperPos, upperState
                        .setValue(CrucibleFurnaceBlock.LIT, isLit)
                        .setValue(CrucibleFurnaceBlock.HAS_MOLTEN, hasMolten), Block.UPDATE_CLIENTS);
            }
        }

        be.setChanged();
    }

    private float calculateDraft(Level level, BlockPos pos) {
        int extraChimneyHeight = 0;
        for (int i = 2; i <= 6; i++) {
            BlockState above = level.getBlockState(pos.above(i));
            if (above.is(net.minecraft.world.level.block.Blocks.BRICKS)
                    || above.is(net.minecraft.world.level.block.Blocks.BRICK_WALL)
                    || above.is(net.minecraft.world.level.block.Blocks.COBBLESTONE_WALL)
                    || above.is(net.minecraft.world.level.block.Blocks.STONE_BRICK_WALL)
                    || above.is(net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICK_WALL)) {
                extraChimneyHeight++;
            } else {
                break;
            }
        }
        float heightBonus = Math.min(0.4f, extraChimneyHeight * 0.08f);
        return Math.min(1.0f, damperOpen * 0.7f + heightBonus);
    }

    public boolean addFuel(int ticks) {
        if (burnTime + ticks > MAX_BURN_TIME) {
            return false;
        }
        burnTime += ticks;
        setChanged();
        return true;
    }

    public float cycleDamper() {
        if (damperOpen < 0.3f) {
            damperOpen = 0.6f;
        } else if (damperOpen < 0.8f) {
            damperOpen = 1.0f;
        } else {
            damperOpen = 0.2f;
        }
        setChanged();
        return damperOpen;
    }

    public boolean addChargeItem(ItemStack stack) {
        if (getInputCount() >= MAX_CHARGE_COUNT) {
            return false;
        }
        if (stack.is(Items.COPPER_INGOT) || stack.is(Items.RAW_COPPER)) {
            solidCopper++;
            setChanged();
            return true;
        }
        if (stack.is(ModItems.TIN_INGOT.get()) || stack.is(ModItems.RAW_TIN.get())) {
            solidTin++;
            setChanged();
            return true;
        }
        return false;
    }

    public boolean consumeMoltenBronze(int amount) {
        if (moltenBronze < amount) {
            return false;
        }
        moltenBronze -= amount;
        setChanged();
        return true;
    }

    public ItemStack extractOutput() {
        if (slagCount > 0) {
            slagCount--;
            setChanged();
            return new ItemStack(ModItems.SLAG.get());
        }
        if (moltenBronze >= 100) {
            moltenBronze -= 100;
            setChanged();
            return new ItemStack(ModItems.BRONZE_INGOT.get());
        }
        if (moltenTin >= 100) {
            moltenTin -= 100;
            setChanged();
            return new ItemStack(ModItems.TIN_INGOT.get());
        }
        if (moltenCopper >= 100) {
            moltenCopper -= 100;
            setChanged();
            return new ItemStack(Items.COPPER_INGOT);
        }
        return ItemStack.EMPTY;
    }

    public void pumpBellows(float heatImpulse) {
        this.bellowsBoost = Math.min(340.0f, this.bellowsBoost + heatImpulse);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Temperature", temperature);
        tag.putInt("BurnTime", burnTime);
        tag.putFloat("FuelMaxTemp", fuelMaxTemp);
        tag.putFloat("DamperOpen", damperOpen);
        tag.putFloat("BellowsBoost", bellowsBoost);
        tag.putInt("SolidCopper", solidCopper);
        tag.putInt("SolidTin", solidTin);
        tag.putInt("MoltenCopper", moltenCopper);
        tag.putInt("MoltenTin", moltenTin);
        tag.putInt("MoltenBronze", moltenBronze);
        tag.putInt("SlagCount", slagCount);
        tag.putInt("OverheatTicks", overheatTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        temperature = tag.getFloat("Temperature");
        burnTime = tag.getInt("BurnTime");
        fuelMaxTemp = tag.getFloat("FuelMaxTemp");
        damperOpen = tag.getFloat("DamperOpen");
        bellowsBoost = tag.getFloat("BellowsBoost");
        solidCopper = tag.getInt("SolidCopper");
        solidTin = tag.getInt("SolidTin");
        moltenCopper = tag.getInt("MoltenCopper");
        moltenTin = tag.getInt("MoltenTin");
        moltenBronze = tag.getInt("MoltenBronze");
        slagCount = tag.getInt("SlagCount");
        overheatTicks = tag.getInt("OverheatTicks");
    }

    public float getTemperature() { return temperature; }
    public float getDamperOpen() { return damperOpen; }
    public int getBurnTime() { return burnTime; }
    public int getInputCount() { return solidCopper + solidTin; }
    public int getMoltenBronze() { return moltenBronze; }
    public int getMoltenCopper() { return moltenCopper; }
    public int getMoltenTin() { return moltenTin; }
    public int getSlagCount() { return slagCount; }
}
