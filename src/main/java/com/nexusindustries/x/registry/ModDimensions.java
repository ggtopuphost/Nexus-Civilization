package com.nexusindustries.x.registry;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.core.MachineSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

/**
 * Manages real cross-dimension transport between Overworld and the NEXUS Orbital Station dimension.
 * Generates a pressurized starting orbital station deck with Return Dock, Solar Array, and Regulator.
 */
public final class ModDimensions {
	public static final ResourceKey<Level> ORBITAL_STATION = ResourceKey.create(
		Registries.DIMENSION,
		NexusIndustriesX.id("orbital_station")
	);

	public static final BlockPos STATION_SPAWN = new BlockPos(0, 128, 0);

	private ModDimensions() {}

	public static boolean isInOrbit(Level level) {
		return level != null && level.dimension().equals(ORBITAL_STATION);
	}

	public static boolean launchToOrbit(ServerPlayer player) {
		if (player == null || player.level().getServer() == null) {
			return false;
		}
		ServerLevel orbitLevel = player.level().getServer().getLevel(ORBITAL_STATION);
		if (orbitLevel == null) {
			return false;
		}
		ensureOrbitalPlatform(orbitLevel);
		Vec3 dest = new Vec3(STATION_SPAWN.getX() + 0.5, STATION_SPAWN.getY() + 1.0, STATION_SPAWN.getZ() + 0.5);
		TeleportTransition transition = new TeleportTransition(
			orbitLevel, dest, Vec3.ZERO, player.getYRot(), player.getXRot(),
			Set.of(), TeleportTransition.PLAY_PORTAL_SOUND
		);
		player.teleport(transition);
		ModWorldState.getSpaceState().recordLaunch();
		return true;
	}

	public static boolean returnToOverworld(ServerPlayer player) {
		if (player == null || player.level().getServer() == null) {
			return false;
		}
		ServerLevel overworld = player.level().getServer().overworld();
		if (overworld == null) {
			return false;
		}
		BlockPos spawn = overworld.getRespawnData().pos();
		int safeY = Math.max(overworld.getMinY() + 5, spawn.getY() + 1);
		Vec3 dest = new Vec3(spawn.getX() + 0.5, safeY, spawn.getZ() + 0.5);
		TeleportTransition transition = new TeleportTransition(
			overworld, dest, Vec3.ZERO, player.getYRot(), player.getXRot(),
			Set.of(), TeleportTransition.PLAY_PORTAL_SOUND
		);
		player.teleport(transition);
		return true;
	}

	public static void ensureOrbitalPlatform(ServerLevel orbitLevel) {
		BlockPos center = STATION_SPAWN;
		Block hull = ModBlocks.get("orbital_hull");
		Block dock = ModBlocks.get("orbital_return_dock");
		Block solar = ModBlocks.get("space_solar_array");
		Block regulator = ModBlocks.get("atmospheric_regulator");
		if (hull == null) {
			hull = Blocks.IRON_BLOCK;
		}
		if (orbitLevel.getBlockState(center).is(hull) || orbitLevel.getBlockState(center).is(dock)) {
			return;
		}
		for (int dx = -5; dx <= 5; dx++) {
			for (int dz = -5; dz <= 5; dz++) {
				BlockPos floor = center.offset(dx, 0, dz);
				boolean edge = Math.abs(dx) == 5 || Math.abs(dz) == 5;
				orbitLevel.setBlock(floor, hull.defaultBlockState(), Block.UPDATE_ALL);
				if (edge && (dx == 0 || dz == 0 || (Math.abs(dx) == 5 && Math.abs(dz) == 5))) {
					orbitLevel.setBlock(floor.above(), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		}
		if (dock != null) {
			orbitLevel.setBlock(center, dock.defaultBlockState(), Block.UPDATE_ALL);
		}
		if (solar != null) {
			orbitLevel.setBlock(center.offset(-3, 1, -3), solar.defaultBlockState(), Block.UPDATE_ALL);
			orbitLevel.setBlock(center.offset(3, 1, -3), solar.defaultBlockState(), Block.UPDATE_ALL);
		}
		if (regulator != null) {
			orbitLevel.setBlock(center.offset(0, 1, -4), regulator.defaultBlockState(), Block.UPDATE_ALL);
		}
		// Subtle station lighting
		orbitLevel.setBlock(center.offset(-4, 1, 4), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
		orbitLevel.setBlock(center.offset(4, 1, 4), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
		NexusIndustriesX.LOGGER.info("Generated NEXUS Orbital Station platform at {} in {}.", center, ORBITAL_STATION.identifier());
	}

	public static boolean isSpaceMachine(MachineSpec spec) {
		return spec != null && (spec.id().equals("launch_platform")
			|| spec.id().equals("orbital_return_dock")
			|| spec.id().equals("warp_gate"));
	}
}
