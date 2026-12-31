package com.example.moreores.base;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Rolls loot tables and puts the results away neatly. */
public final class Loot {
	private static final Map<String, String> LABELS = Map.ofEntries(
			Map.entry("stash_valuables", "Valuables"), Map.entry("stash_gear", "Gear"), Map.entry("stash_end", "End Loot"),
			Map.entry("stash_blocks", "Blocks"), Map.entry("stash_food", "Food"), Map.entry("stash_redstone", "Redstone"),
			Map.entry("starter", "Supplies"), Map.entry("farm", "Crops"), Map.entry("mine", "Ores"),
			Map.entry("library", "Books"), Map.entry("spawner", "Mob Drops"));

	private Loot() { }

	public static List<ItemStack> roll(ServerLevel level, String table, Vec3 where, RandomSource random) {
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, where)
				.create(LootContextParamSets.CHEST);
		// a non-zero seed keeps this off the world's shared random, which world generation may not touch
		return level.getServer().reloadableRegistries()
				.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("moreores", table)))
				.getRandomItems(params, random.nextLong() | 1L);
	}

	/** Combines matching stacks and keeps the same items next to each other. */
	public static List<ItemStack> tidy(List<ItemStack> loose) {
		List<ItemStack> merged = new ArrayList<>();

		for (ItemStack stack : loose) {
			ItemStack rest = stack.copy();

			for (ItemStack have : merged) {
				if (!rest.isEmpty() && ItemStack.isSameItemSameComponents(have, rest)) {
					int moved = Math.min(rest.getCount(), have.getMaxStackSize() - have.getCount());
					have.grow(moved);
					rest.shrink(moved);
				}
			}

			if (!rest.isEmpty()) merged.add(rest);
		}

		merged.sort(Comparator.comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())
				.thenComparing(ItemStack::getCount, Comparator.reverseOrder()));
		return merged;
	}

	/** Fills a chest, barrel, shulker box or hopper from the top left, and labels it. */
	public static void fill(ServerLevel level, RandomizableContainerBlockEntity container, String table, RandomSource random) {
		List<ItemStack> items = tidy(roll(level, "chests/" + table, Vec3.atCenterOf(container.getBlockPos()), random));

		// label first: applying components also resets the inventory
		String label = LABELS.get(table);

		if (label != null) {
			container.applyComponents(DataComponentMap.builder().set(DataComponents.CUSTOM_NAME, Component.literal(label)).build(),
					DataComponentPatch.EMPTY);
		}

		for (int slot = 0; slot < Math.min(items.size(), container.getContainerSize()); slot++) {
			container.setItem(slot, items.get(slot));
		}
	}
}
