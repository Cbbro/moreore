package com.example.moreores.test;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

public class BaseGameTest {
	/** Generates every base type a few times and checks that every container gets loot. */
	@GameTest
	public void everyBaseGeneratesWithLoot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> kinds = List.of("stash", "cabin", "starter", "farm", "mine", "library", "spawner", "bunker", "underground");
		BlockPos start = helper.absolutePos(BlockPos.ZERO);
		int slot = 0;

		for (String kind : kinds) {
			Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE)
					.getValue(ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath("moreores", "base_" + kind)));

			for (int seed = 0; seed < 3; seed++) {
				int x = start.getX() + 200 + slot++ * 64;
				int z = start.getZ() + 200;
				level.getChunk(x >> 4, z >> 4);
				int y = kind.equals("cabin") ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : start.getY() + 40;
				BlockPos origin = new BlockPos(x, y, z);
				String name = kind + " #" + seed;

				helper.assertTrue(feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), origin),
						Component.literal(name + " did not generate"));
				int containers = 0;

				for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-22, -8, -22), origin.offset(22, 20, 22))) {
					if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
						containers++;
						helper.assertTrue(container.getLootTable() != null, Component.literal(name + ": container without loot table"));
						container.unpackLootTable(null);
						helper.assertTrue(!container.isEmpty(), Component.literal(name + ": empty container at " + pos));
					}
				}

				helper.assertTrue(containers > 0, Component.literal(name + " has no containers"));
			}
		}

		helper.succeed();
	}
}
