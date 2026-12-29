package com.nexusindustries.x.registry;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.engine.computing.LogicGateType;
import com.nexusindustries.x.engine.fluid.NexusFluidType;
import com.nexusindustries.x.engine.science.PlayerProgress;
import com.nexusindustries.x.engine.science.ResearchNode;
import com.nexusindustries.x.engine.science.ResearchTree;
import com.nexusindustries.x.engine.space.SpaceState;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Thread-safe server-side runtime state coordinator for player progress, space megastructures,
 * and registered machine positions per dimension (no full-world scanning!).
 */
public final class ModWorldState {
	private static final Map<UUID, PlayerProgress> PLAYER_PROGRESS = new ConcurrentHashMap<>();
	private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE_MACHINES = new ConcurrentHashMap<>();
	private static final SpaceState SPACE_STATE = new SpaceState();

	private ModWorldState() {}

	public static PlayerProgress getProgress(UUID playerId) {
		return PLAYER_PROGRESS.computeIfAbsent(playerId, id -> new PlayerProgress());
	}

	public static SpaceState getSpaceState() {
		return SPACE_STATE;
	}

	public static void registerMachinePos(Level level, BlockPos pos) {
		if (level == null || level.isClientSide()) {
			return;
		}
		ACTIVE_MACHINES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
	}

	public static void unregisterMachinePos(Level level, BlockPos pos) {
		if (level == null || level.isClientSide()) {
			return;
		}
		Set<BlockPos> set = ACTIVE_MACHINES.get(level.dimension());
		if (set != null) {
			set.remove(pos);
		}
	}

	public static int getActiveMachineCount(Level level) {
		if (level == null) {
			return 0;
		}
		Set<BlockPos> set = ACTIVE_MACHINES.get(level.dimension());
		return set == null ? 0 : set.size();
	}

	public static int getTotalActiveMachinesAllDims() {
		int sum = 0;
		for (Set<BlockPos> set : ACTIVE_MACHINES.values()) {
			sum += set.size();
		}
		return sum;
	}

	public static void clearAll() {
		PLAYER_PROGRESS.clear();
		ACTIVE_MACHINES.clear();
	}

	public static String formatTierSummary(PlayerProgress progress) {
		int unlocked = progress.unlockedResearch().size();
		int total = ResearchTree.ALL.size();
		return "Tier " + progress.currentTierLevel() + " (" + progress.currentTier().title() + ") • "
			+ unlocked + "/" + total + " research • " + progress.researchPoints() + " RP";
	}

	public static List<ResearchNode> availableResearch(PlayerProgress progress) {
		List<ResearchNode> list = new ArrayList<>();
		for (ResearchNode n : ResearchTree.ALL) {
			if (!progress.hasResearch(n.id())) {
				list.add(n);
			}
		}
		return list;
	}

	public static int getSampleResearchValue(String itemId) {
		return switch (itemId) {
			case "minecraft:iron_ingot", "minecraft:copper_ingot" -> 4;
			case "minecraft:redstone", "minecraft:quartz" -> 6;
			case "minecraft:gold_ingot", "nexusindustries:steel_ingot", "nexusindustries:bronze_ingot" -> 10;
			case "nexusindustries:basic_circuit", "nexusindustries:copper_coil" -> 18;
			case "nexusindustries:titanium_ingot", "nexusindustries:advanced_circuit" -> 30;
			case "nexusindustries:uranium_cell", "nexusindustries:data_storage" -> 45;
			case "nexusindustries:nano_circuit", "nexusindustries:superconductor" -> 70;
			case "nexusindustries:quantum_chip", "nexusindustries:antimatter_cell" -> 110;
			case "nexusindustries:lunar_regolith", "nexusindustries:asteroid_ore", "nexusindustries:helium3_pellet" -> 85;
			default -> 0;
		};
	}

	public static boolean isSolidFuel(String itemId) {
		return switch (itemId) {
			case "minecraft:coal", "minecraft:charcoal", "minecraft:blaze_rod",
				 "nexusindustries:coal_dust", "minecraft:coal_block" -> true;
			default -> false;
		};
	}

	public static int getFuelEnergyValue(String itemId) {
		return switch (itemId) {
			case "minecraft:coal_block" -> 80000;
			case "minecraft:blaze_rod" -> 18000;
			case "minecraft:coal", "minecraft:charcoal" -> 9600;
			case "nexusindustries:coal_dust" -> 11000;
			default -> 0;
		};
	}

	public static String resolvePressOutput(String inputId) {
		return switch (inputId) {
			case "minecraft:iron_ingot" -> "nexusindustries:iron_plate";
			case "minecraft:copper_ingot" -> "nexusindustries:copper_plate";
			case "minecraft:gold_ingot" -> "nexusindustries:gold_plate";
			case "nexusindustries:steel_ingot" -> "nexusindustries:steel_plate";
			case "nexusindustries:titanium_ingot" -> "nexusindustries:titanium_plate";
			default -> null;
		};
	}

	public static String resolveCrusherOutput(String inputId) {
		return switch (inputId) {
			case "minecraft:raw_iron", "minecraft:iron_ore", "minecraft:deepslate_iron_ore" -> "nexusindustries:iron_dust";
			case "minecraft:raw_copper", "minecraft:copper_ore", "minecraft:deepslate_copper_ore" -> "nexusindustries:copper_dust";
			case "minecraft:raw_gold", "minecraft:gold_ore", "minecraft:deepslate_gold_ore" -> "nexusindustries:gold_dust";
			case "minecraft:coal" -> "nexusindustries:coal_dust";
			case "minecraft:sand", "minecraft:cobblestone" -> "nexusindustries:silica_dust";
			case "nexusindustries:titanium_ore", "nexusindustries:deepslate_titanium_ore" -> "nexusindustries:titanium_dust";
			case "nexusindustries:uranium_ore", "nexusindustries:deepslate_uranium_ore" -> "nexusindustries:uranium_dust";
			default -> null;
		};
	}

	public static String resolveFurnaceOutput(String inputId) {
		return switch (inputId) {
			case "nexusindustries:iron_dust", "minecraft:raw_iron" -> "minecraft:iron_ingot";
			case "nexusindustries:copper_dust", "minecraft:raw_copper" -> "minecraft:copper_ingot";
			case "nexusindustries:gold_dust", "minecraft:raw_gold" -> "minecraft:gold_ingot";
			case "nexusindustries:titanium_dust" -> "nexusindustries:titanium_ingot";
			case "nexusindustries:uranium_dust" -> "nexusindustries:uranium_cell";
			case "nexusindustries:silica_dust", "minecraft:sand" -> "minecraft:glass";
			case "minecraft:oak_log", "minecraft:spruce_log", "minecraft:birch_log" -> "minecraft:charcoal";
			default -> null;
		};
	}

	public static String resolveMixerOutput(String a, String b) {
		if ((a.equals("minecraft:iron_ingot") && b.equals("nexusindustries:coal_dust"))
			|| (b.equals("minecraft:iron_ingot") && a.equals("nexusindustries:coal_dust"))
			|| (a.equals("minecraft:iron_ingot") && b.equals("minecraft:coal"))
			|| (b.equals("minecraft:iron_ingot") && a.equals("minecraft:coal"))) {
			return "nexusindustries:steel_ingot";
		}
		if ((a.equals("minecraft:copper_ingot") && b.equals("minecraft:iron_ingot"))
			|| (b.equals("minecraft:copper_ingot") && a.equals("minecraft:iron_ingot"))) {
			return "nexusindustries:bronze_ingot";
		}
		if ((a.equals("nexusindustries:steel_ingot") && b.equals("nexusindustries:coal_dust"))
			|| (b.equals("nexusindustries:steel_ingot") && a.equals("nexusindustries:coal_dust"))) {
			return "nexusindustries:carbon_composite";
		}
		if ((a.equals("nexusindustries:titanium_ingot") && b.equals("nexusindustries:carbon_composite"))
			|| (b.equals("nexusindustries:titanium_ingot") && a.equals("nexusindustries:carbon_composite"))) {
			return "nexusindustries:superconductor";
		}
		return null;
	}

	public static String resolveSpaceProcessorOutput(String inputId) {
		return switch (inputId) {
			case "nexusindustries:lunar_regolith" -> "nexusindustries:helium3_pellet";
			case "nexusindustries:asteroid_ore" -> "nexusindustries:titanium_ingot";
			case "minecraft:end_stone" -> "nexusindustries:lunar_regolith";
			case "minecraft:deepslate" -> "nexusindustries:asteroid_ore";
			default -> null;
		};
	}

	public static String resolveMatterOutput(int cycleIndex) {
		return switch (cycleIndex % 4) {
			case 0 -> "nexusindustries:titanium_ingot";
			case 1 -> "nexusindustries:uranium_cell";
			case 2 -> "nexusindustries:superconductor";
			default -> "nexusindustries:quantum_chip";
		};
	}

	public static String resolveInterstellarOutput(int cycleIndex) {
		return switch (cycleIndex % 3) {
			case 0 -> "nexusindustries:helium3_pellet";
			case 1 -> "nexusindustries:asteroid_ore";
			default -> "nexusindustries:lunar_regolith";
		};
	}

	public static NexusFluidType defaultFluidForMachine(MachineSpec spec) {
		return switch (spec.id()) {
			case "reactor_cooling_system", "high_energy_generator", "fusion_reactor" -> NexusFluidType.COOLANT;
			case "launch_platform", "rocket_assembler" -> NexusFluidType.FUEL;
			case "quantum_processor" -> NexusFluidType.QUANTUM_FLUID;
			case "antimatter_containment" -> NexusFluidType.ANTIMATTER_SLURRY;
			default -> NexusFluidType.WATER;
		};
	}

	public static LogicGateType nextGateType(LogicGateType current) {
		LogicGateType[] vals = LogicGateType.values();
		return vals[(current.ordinal() + 1) % vals.length];
	}
}
