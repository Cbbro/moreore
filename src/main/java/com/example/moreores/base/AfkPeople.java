package com.example.moreores.base;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/** Player-shaped "AFK people" (mannequins) who drop their gear and full shulker boxes when killed. */
public final class AfkPeople {
	private static final String PREFIX = "[AFK] ";
	private static final String[] NAMES = {"DirtLord", "NotHere", "BrbFood", "SleepyMiner", "PearlHoarder", "ShulkerKing", "GoneFishing", "LagBeast"};

	private AfkPeople() { }

	public static void spawn(WorldGenLevel level, BlockPos pos, RandomSource random) {
		var person = EntityTypes.MANNEQUIN.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (person == null) return;

		float yaw = random.nextInt(360);
		person.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
		person.setYHeadRot(yaw);
		person.setYBodyRot(yaw);
		person.setCustomName(Component.literal(PREFIX + NAMES[random.nextInt(NAMES.length)]));
		person.setCustomNameVisible(true);

		for (ItemStack stack : roll(level.getLevel(), "afk/worn", Vec3.atCenterOf(pos), random)) {
			person.setItemSlot(person.getEquipmentSlotForItem(stack), stack);
		}

		level.addFreshEntity(person);
	}

	public static void registerDrops() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity.getType() != EntityTypes.MANNEQUIN || !(entity.level() instanceof ServerLevel level)) return;
			if (entity.getCustomName() == null || !entity.getCustomName().getString().startsWith(PREFIX)) return;

			drop(level, entity, "purple_shulker_box", "God Kit", "afk/gear");
			drop(level, entity, "yellow_shulker_box", "God Apples", "afk/apples");
			drop(level, entity, "black_shulker_box", "Riches", "afk/riches");
			// the armor and sword they were wearing
			for (ItemStack stack : roll(level, "afk/worn", entity.position(), entity.getRandom())) {
				entity.spawnAtLocation(level, stack);
			}
		});
	}

	private static void drop(ServerLevel level, LivingEntity entity, String box, String name, String table) {
		ItemStack shulker = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(box)));
		shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(roll(level, table, entity.position(), entity.getRandom())));
		shulker.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		entity.spawnAtLocation(level, shulker);
	}

	private static List<ItemStack> roll(ServerLevel level, String table, Vec3 where, RandomSource random) {
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, where)
				.create(LootContextParamSets.CHEST);
		// a non-zero seed keeps this off the world's shared random, which world generation may not touch
		return level.getServer().reloadableRegistries()
				.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("moreores", table)))
				.getRandomItems(params, random.nextLong() | 1L);
	}
}
