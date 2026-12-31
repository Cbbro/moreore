package com.example.moreores;

import java.util.Comparator;
import java.util.Optional;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** /offend kills the nearest NPC (the player-shaped AFK people) and plays the ban sound to everyone for 30 seconds. */
public final class OffendCommand {
	private static final Identifier SOUND = Identifier.fromNamespaceAndPath(MoreOres.MOD_ID, "offend");
	private static final int SOUND_TICKS = 30 * 20;
	private static final double RANGE = 100;

	private static int ticksLeft = 0;

	private OffendCommand() { }

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("offend")
						// cheats / operators only
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.executes(context -> offend(context.getSource()))));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (ticksLeft > 0 && --ticksLeft == 0) stopSound(server);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ticksLeft = 0);
	}

	private static int offend(CommandSourceStack source) {
		Vec3 here = source.getPosition();
		
		Optional<Mannequin> target = source.getLevel()
				.getEntitiesOfClass(Mannequin.class, new AABB(here, here).inflate(RANGE), LivingEntity::isAlive)
				.stream()
				.min(Comparator.comparingDouble((Mannequin e) -> e.distanceToSqr(here)));

		if (target.isEmpty()) {
			source.sendFailure(Component.literal("No NPC nearby to ban"));
			return 0;
		}

		Component name = target.get().getDisplayName();
		target.get().kill(source.getLevel());

		MinecraftServer server = source.getServer();
		stopSound(server);

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			// attached to the player, so it follows them around
			player.connection.send(new ClientboundSoundEntityPacket(Holder.direct(SoundEvent.createVariableRangeEvent(SOUND)),
					SoundSource.MASTER, player, 1.0F, 1.0F, player.getRandom().nextLong()));
		}

		ticksLeft = SOUND_TICKS;
		source.sendSuccess(() -> Component.literal("Banned ").append(name), true);
		return 1;
	}

	private static void stopSound(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			player.connection.send(new ClientboundStopSoundPacket(SOUND, SoundSource.MASTER));
		}
	}
}
