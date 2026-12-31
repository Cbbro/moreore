package com.example.moreores.test;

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
	/** Generates all 100 bases and checks that every container gets loot. */
	@GameTest
	public void allHundredBasesGenerateWithLoot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = helper.absolutePos(BlockPos.ZERO);

		for (int number = 1; number <= 100; number++) {
			int x = start.getX() + 200 + (number % 10) * 64;
			int z = start.getZ() + 200 + (number / 10) * 64;

			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) level.getChunk((x >> 4) + dx, (z >> 4) + dz);
			}

			boolean cabin = number > 20 && number <= 36;
			int y = cabin ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : start.getY() + 40;
			BlockPos origin = new BlockPos(x, y, z);
			String name = "base_" + number;

			helper.assertTrue(feature(level, name).place(level, level.getChunkSource().getGenerator(), RandomSource.create(number), origin),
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

		helper.succeed();
	}

	/** Exactly one chunk in each grid square gets an underground base. */
	@GameTest
	public void basesSpawnOncePerSquare(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Feature spawn = feature(level, "spawn_underground");
		int built = 0;

		for (int chunkX = 1000; chunkX < 1010; chunkX++) {
			for (int chunkZ = 1000; chunkZ < 1010; chunkZ++) {
				BlockPos origin = new BlockPos(chunkX * 16 + 8, 0, chunkZ * 16 + 8);
				if (spawn.place(level, level.getChunkSource().getGenerator(), RandomSource.create(1), origin)) built++;
			}
		}

		helper.assertTrue(built == 1, Component.literal("Expected 1 base in the square, got " + built));
		helper.succeed();
	}

	private static Feature feature(ServerLevel level, String name) {
		return level.registryAccess().lookupOrThrow(Registries.FEATURE)
				.getValue(ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath("moreores", name)));
	}
}
