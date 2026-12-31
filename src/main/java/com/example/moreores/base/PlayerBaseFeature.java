package com.example.moreores.base;

import java.util.Map;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Builds one randomly designed base. */
public record PlayerBaseFeature(String base) implements Feature {
	public static final MapCodec<PlayerBaseFeature> CODEC =
			Codec.STRING.fieldOf("base").xmap(PlayerBaseFeature::new, PlayerBaseFeature::base);

	@Override
	public MapCodec<PlayerBaseFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		boolean surface = base.equals("cabin");
		BlockPos floor = surface ? origin.below() : origin;

		if (floor.getY() - 8 <= level.getMinY()) return false;
		if (surface && !isFlatLand(level, origin)) return false;

		String kind = base.equals("underground")
				? BaseGenerator.UNDERGROUND.get(random.nextInt(BaseGenerator.UNDERGROUND.size()))
				: base;
		BaseGenerator design = BaseGenerator.generate(kind, random.nextLong());
		Rotation rotation = Rotation.values()[random.nextInt(Rotation.values().length)];

		for (Map.Entry<BaseGenerator.Pos, String> entry : design.blocks.entrySet()) {
			BlockPos pos = at(floor, entry.getKey(), rotation);
			if (level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
			level.setBlock(pos, parse(entry.getValue()).rotate(rotation), Block.UPDATE_CLIENTS);
		}

		// join up panes, bars and stairs now that their neighbours exist
		for (Map.Entry<BaseGenerator.Pos, String> entry : design.blocks.entrySet()) {
			String state = entry.getValue();

			if (state.contains("_pane") || state.startsWith("iron_bars") || state.contains("_stairs")) {
				BlockPos pos = at(floor, entry.getKey(), rotation);
				level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), Block.UPDATE_CLIENTS);
			}
		}

		design.loot.forEach((p, table) -> RandomizableContainer.setBlockEntityLootTable(level, random, at(floor, p, rotation),
				ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("moreores", "chests/" + table))));

		design.spawners.forEach((p, mob) -> {
			if (level.getBlockEntity(at(floor, p, rotation)) instanceof SpawnerBlockEntity spawner) {
				spawner.setEntityId(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(mob)), random);
			}
		});

		return true;
	}

	private static BlockPos at(BlockPos floor, BaseGenerator.Pos p, Rotation rotation) {
		return floor.offset(new BlockPos(p.x(), p.y(), p.z()).rotate(rotation));
	}

	private static BlockState parse(String state) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalStateException("Bad block in base design: " + state, e);
		}
	}

	/** Cabins only go on fairly level ground that is not water. */
	private static boolean isFlatLand(WorldGenLevel level, BlockPos origin) {
		for (int dx = -5; dx <= 5; dx += 5) {
			for (int dz = -5; dz <= 5; dz += 5) {
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX() + dx, origin.getZ() + dz);
				if (Math.abs(y - origin.getY()) > 2) return false;
				if (!level.getFluidState(new BlockPos(origin.getX() + dx, y - 1, origin.getZ() + dz)).isEmpty()) return false;
			}
		}

		return true;
	}
}
