package com.chocohead.AdvMachines.te;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

import com.chocohead.AdvMachines.AdvMachinesBlocks;
import com.chocohead.AdvMachines.AdvRecipes;

import ic2.api.recipe.IRecipeInput;
import ic2.api.recipe.MachineRecipe;
import ic2.api.recipe.MachineRecipeResult;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityRecycler;
import ic2.core.ref.Ic2SoundEvents;
import ic2.core.util.StackUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class TileEntityCompactingRecycler extends TileEntityHeatingMachine {
	private static final Method RECIPE_ACCESSOR = findRecipeAccessor();

	private static Method findRecipeAccessor() {
		// IC2 2.10.30 changed MachineRecipeResult to a record with a recipe() accessor.
		Class<?> type = MachineRecipeResult.class;
		try {
			return type.getMethod(type.isRecord() ? "recipe" : "getRecipe");
		} catch (NoSuchMethodException e) {
			throw new IllegalStateException("Could not find the IC2 recipe accessor", e);
		}
	}

	private static CompoundTag getRecipeMetadata(MachineRecipeResult<?, ?, ?> result) {
		try {
			return ((MachineRecipe<?, ?>) RECIPE_ACCESSOR.invoke(result)).getMetaData();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not read IC2 recipe metadata", e);
		}
	}

	public TileEntityCompactingRecycler(BlockPos pos, BlockState state) {
		super(AdvMachinesBlocks.BE_COMPACTING_RECYCLER.get(), pos, state, 1, AdvRecipes.COMPACTING_RECYCLER);
	}

	@Override
	protected int getSpeedFactor() {
		return 12;
	}

	@Override
	public void operate() {
		MachineRecipeResult<IRecipeInput, Collection<ItemStack>, ItemStack> recipe = this.inputSlot.process();
		CompoundTag meta = getRecipeMetadata(recipe);
		int chance = meta == null ? TileEntityRecycler.recycleChance() : meta.getInt("chance");
		Collection<ItemStack> output = new ArrayList<>(StackUtil.copy(recipe.getOutput()));
		if (chance > 1) {
			Iterator<ItemStack> it = output.iterator();
			while (it.hasNext()) {
				it.next();
				if (IC2.random.nextInt(chance) != 0) {
					it.remove();
				}
			}
		}

		this.processUpgrades(output);
		this.outputSlot.add(output);
		this.inputSlot.consume(recipe);
	}

	@Override
	public int getHeat() {
		return this.heat * 9;
	}

	@Override
	public SoundEvent getLoopingSoundEvent() {
		return Ic2SoundEvents.MACHINE_RECYCLER_OPERATE;
	}
}
