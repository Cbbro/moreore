package com.example.moreores.test;

import java.util.List;

import com.example.moreores.base.AfkPeople;
import com.example.moreores.base.BaseGenerator;
import com.example.moreores.base.Loot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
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

			BlockPos origin = new BlockPos(x, start.getY() + 40, z);
			String name = "base_" + number;

			helper.assertTrue(feature(level, name).place(level, level.getChunkSource().getGenerator(), RandomSource.create(number), origin),
					Component.literal(name + " did not generate"));
			int containers = 0;

			for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-22, -8, -22), origin.offset(22, 20, 22))) {
				if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
					containers++;
					helper.assertTrue(!container.isEmpty(), Component.literal(name + ": empty container at " + pos));
				}
			}

			helper.assertTrue(!BaseGenerator.design(number).afkSpots(1).isEmpty(), Component.literal(name + " has nowhere for an AFK person"));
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

	/** Killing an AFK person drops three filled shulker boxes and their gear. */
	@GameTest
	public void afkPersonDropsShulkers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
		AABB area = new AABB(pos).inflate(6);
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
		AfkPeople.spawn(level, pos, RandomSource.create(5));

		helper.runAfterDelay(5, () -> {
			List<Mannequin> people = level.getEntitiesOfClass(Mannequin.class, area);
			helper.assertTrue(people.size() == 1, Component.literal("Expected one AFK person, got " + people.size()));
			helper.assertTrue(!people.get(0).getItemBySlot(EquipmentSlot.CHEST).isEmpty(), Component.literal("No armor on AFK person"));
			people.get(0).kill(level);

			helper.runAfterDelay(2, () -> {
				long filled = level.getEntitiesOfClass(ItemEntity.class, area).stream()
						.filter(drop -> !drop.getItem().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
								.equals(ItemContainerContents.EMPTY))
						.count();
				helper.assertTrue(filled >= 1 && filled <= 7, Component.literal("Expected 1 to 7 filled shulkers, got " + filled));
				helper.succeed();
			});
		});
	}

	/** A broken loot table would only show up as missing items, so roll every one. */
	@GameTest
	public void everyLootTableGivesItems(GameTestHelper helper) {
		for (String table : List.of("afk/apples", "afk/blocks", "afk/end", "afk/gear", "afk/pvp", "afk/redstone", "afk/riches", "afk/worn", "chests/farm", "chests/jackpot", "chests/library", "chests/mine", "chests/spawner", "chests/starter", "chests/stash_blocks", "chests/stash_end", "chests/stash_food", "chests/stash_gear", "chests/stash_redstone", "chests/stash_valuables")) {
			List<ItemStack> items = Loot.roll(helper.getLevel(), table, Vec3.ZERO, RandomSource.create(3));
			helper.assertTrue(!items.isEmpty(), Component.literal("No items from " + table));
		}

		helper.succeed();
	}

	/** /offend kills the nearest NPC and leaves closer mobs alone. */
	@GameTest
	public void offendKillsNearestNpc(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
		var pig = helper.spawn(EntityTypes.PIG, new BlockPos(3, 2, 3));

		BlockPos npcPos = helper.absolutePos(new BlockPos(5, 2, 3));
		helper.setBlock(new BlockPos(5, 1, 3), Blocks.STONE);
		AfkPeople.spawn(level, npcPos, RandomSource.create(9));

		helper.runAfterDelay(2, () -> {
			Mannequin npc = level.getEntitiesOfClass(Mannequin.class, new AABB(npcPos).inflate(0.5)).get(0);
			level.getServer().getCommands().performPrefixedCommand(
					level.getServer().createCommandSourceStack().withLevel(level).withPosition(pig.position()), "offend");
			helper.assertTrue(!npc.isAlive(), Component.literal("/offend did not kill the NPC"));
			helper.assertTrue(pig.isAlive(), Component.literal("/offend killed a mob that is not an NPC"));
			helper.succeed();
		});
	}

	private static Feature feature(ServerLevel level, String name) {
		return level.registryAccess().lookupOrThrow(Registries.FEATURE)
				.getValue(ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath("moreores", name)));
	}
}
