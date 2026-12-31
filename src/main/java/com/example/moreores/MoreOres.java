package com.example.moreores;

import java.util.function.Predicate;

import com.example.moreores.base.AfkPeople;
import com.example.moreores.base.PlayerBaseFeature;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

public class MoreOres implements ModInitializer {
	public static final String MOD_ID = "moreores";

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("player_base"), PlayerBaseFeature.CODEC);
		AfkPeople.registerDrops();
		OffendCommand.register();
		addBase("spawn_underground");
		addBase("spawn_stash");

		Block stoneOre = register("ender_pearl_ore", Blocks.IRON_ORE);
		Block deepslateOre = register("deepslate_ender_pearl_ore", Blocks.DEEPSLATE_IRON_ORE);

		Block blazeOre = register("blaze_rod_ore", Blocks.NETHER_QUARTZ_ORE);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register((tab) -> {
			tab.accept(stoneOre.asItem());
			tab.accept(deepslateOre.asItem());
			tab.accept(blazeOre.asItem());
		});

		addOre(BiomeSelectors.foundInOverworld(), "ore_ender_pearl_upper");
		addOre(BiomeSelectors.foundInOverworld(), "ore_ender_pearl_middle");
		addOre(BiomeSelectors.foundInOverworld(), "ore_ender_pearl_small");
		addOre(BiomeSelectors.foundInTheNether(), "ore_blaze_rod");
		addOre(BiomeSelectors.foundInTheNether(), "ore_blaze_rod_small");
	}

	// Copies hardness, sounds and tool requirement from a vanilla ore.
	private static Block register(String name, Block copyFrom) {
		BlockItemId id = BlockItemId.create(id(name), id(name));
		Block block = new Block(BlockBehaviour.Properties.ofFullCopy(copyFrom).setId(id.block()));
		Registry.register(BuiltInRegistries.BLOCK, id.block(), block);

		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
		Registry.register(BuiltInRegistries.ITEM, id.item(), item);
		return block;
	}

	private static void addOre(Predicate<BiomeSelectionContext> biomes, String name) {
		BiomeModifications.addFeature(
				biomes,
				GenerationStep.Decoration.UNDERGROUND_ORES,
				ResourceKey.create(Registries.PLACED_FEATURE, id(name)));
	}

	// Last generation step, so ores and trees don't punch holes in the walls.
	private static void addBase(String name) {
		BiomeModifications.addFeature(
				BiomeSelectors.foundInOverworld(),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
				ResourceKey.create(Registries.PLACED_FEATURE, id(name)));
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
