package com.nexusindustries.x.blockentity;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.engine.computing.LogicGateType;
import com.nexusindustries.x.engine.electrical.EnergyStorage;
import com.nexusindustries.x.engine.electrical.VoltageTier;
import com.nexusindustries.x.engine.fluid.FluidTank;
import com.nexusindustries.x.engine.fluid.NexusFluidType;
import com.nexusindustries.x.engine.robotics.RobotState;
import com.nexusindustries.x.engine.science.ReactorSafetyModel;
import com.nexusindustries.x.registry.ModBlocks;
import com.nexusindustries.x.registry.ModDimensions;
import com.nexusindustries.x.registry.ModItems;
import com.nexusindustries.x.registry.ModWorldState;
import com.nexusindustries.x.registry.NexusToolItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import java.util.List;
import java.util.UUID;

/**
 * Unified server-authoritative BlockEntity powering all 82 NEXUS machines.
 * Handles real inventory slots, NX energy buffers, fluid tanks, rotational RPM propagation,
 * reactor thermal safety & auto-SCRAM, robotics tasks, space launches, shield/gravity fields,
 * and full persistence via Minecraft 26.2 ValueOutput/ValueInput.
 */
public class NexusMachineBlockEntity extends BlockEntity implements Container {
	public static final int DEFAULT_SLOTS = 9;

	private String machineId = "mechanical_shaft";
	private final NonNullList<ItemStack> items = NonNullList.withSize(DEFAULT_SLOTS, ItemStack.EMPTY);

	private long storedEnergy = 0L;
	private long energyCapacity = 10000L;
	private VoltageTier voltageTier = VoltageTier.LV;

	private final FluidTank fluidTank = new FluidTank(16000);
	private ReactorSafetyModel reactorModel = null;
	private RobotState robotState = null;
	private LogicGateType logicGateType = LogicGateType.AND;

	private double currentRpm = 0.0;
	private int rpmLimit = 256;
	private double currentStressLoad = 0.0;
	private double currentStressCapacity = 0.0;
	private boolean overstressed = false;
	private boolean enabled = true;
	private boolean breakerTripped = false;
	private boolean reversed = false;

	private int processProgress = 0;
	private int maxProgress = 40;
	private int cycleCounter = 0;
	private int tickOffset = 0;
	private UUID ownerId = null;
	private String lastStatus = "Idle";

	public NexusMachineBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.MACHINE_BLOCK_ENTITY_TYPE, pos, state);
		var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		if (key != null && key.getNamespace().equals(NexusIndustriesX.MOD_ID)) {
			this.machineId = key.getPath();
		}
		initializeFromSpec();
		this.tickOffset = Math.abs(pos.hashCode()) % 20;
	}

	private void initializeFromSpec() {
		MachineSpec spec = getSpec();
		if (spec == null) {
			return;
		}
		this.energyCapacity = Math.max(0L, spec.energyCapacity());
		this.voltageTier = spec.voltageTier();
		if (spec.id().equals("high_energy_generator")) {
			this.reactorModel = ReactorSafetyModel.nuclear();
		} else if (spec.id().equals("fusion_reactor")) {
			this.reactorModel = ReactorSafetyModel.fusion();
		} else if (spec.id().equals("antimatter_containment")) {
			this.reactorModel = ReactorSafetyModel.antimatter();
		}
		if (spec.id().equals("robotic_arm")) {
			this.robotState = new RobotState(RobotState.RobotType.ROBOTIC_ARM);
		} else if (spec.id().equals("mining_robot")) {
			this.robotState = new RobotState(RobotState.RobotType.MINING_ROBOT);
		} else if (spec.id().equals("transport_robot")) {
			this.robotState = new RobotState(RobotState.RobotType.TRANSPORT_ROBOT);
		} else if (spec.id().equals("industrial_drone")) {
			this.robotState = new RobotState(RobotState.RobotType.INDUSTRIAL_DRONE);
		}
		if (spec.id().equals("launch_platform")) {
			this.fluidTank.load(NexusFluidType.FUEL, 0);
		}
	}

	public MachineSpec getSpec() {
		return MachineSpec.byId(machineId);
	}

	public String getMachineId() { return machineId; }
	public long getStoredEnergy() { return storedEnergy; }
	public long getEnergyCapacity() { return energyCapacity; }
	public VoltageTier getVoltageTier() { return voltageTier; }
	public FluidTank getFluidTank() { return fluidTank; }
	public double getCurrentRpm() { return currentRpm; }
	public int getRpmLimit() { return rpmLimit; }
	public boolean isOverstressed() { return overstressed; }
	public boolean isEnabled() { return enabled; }
	public boolean isBreakerTripped() { return breakerTripped; }
	public boolean isReversed() { return reversed; }
	public int getProcessProgress() { return processProgress; }
	public int getMaxProgress() { return maxProgress; }
	public String getLastStatus() { return lastStatus; }
	public LogicGateType getLogicGateType() { return logicGateType; }
	public ReactorSafetyModel getReactorModel() { return reactorModel; }
	public RobotState getRobotState() { return robotState; }

	public void setOwner(UUID uuid) {
		this.ownerId = uuid;
		setChanged();
	}

	public void toggleEnabled() {
		this.enabled = !this.enabled;
		this.lastStatus = enabled ? "Enabled" : "Disabled";
		setChanged();
	}

	public void resetBreaker() {
		this.breakerTripped = false;
		this.lastStatus = "Breaker reset";
		setChanged();
	}

	public void cycleRpmLimit() {
		rpmLimit = switch (rpmLimit) {
			case 16 -> 32;
			case 32 -> 64;
			case 64 -> 128;
			case 128 -> 256;
			default -> 16;
		};
		lastStatus = "RPM cap: " + rpmLimit;
		setChanged();
	}

	public void cycleLogicGate() {
		logicGateType = ModWorldState.nextGateType(logicGateType);
		lastStatus = "Logic mode: " + logicGateType.label();
		setChanged();
	}

	public void toggleDirection() {
		reversed = !reversed;
		lastStatus = reversed ? "Direction: Reversed" : "Direction: Normal";
		setChanged();
	}

	public void addEnergy(long amount) {
		if (energyCapacity <= 0L) return;
		long next = Math.max(0L, Math.min(energyCapacity, storedEnergy + amount));
		if (next != storedEnergy) {
			storedEnergy = next;
			setChanged();
		}
	}

	public long extractEnergy(long amount) {
		long taken = Math.min(storedEnergy, Math.max(0L, amount));
		if (taken > 0L) {
			storedEnergy -= taken;
			setChanged();
		}
		return taken;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, NexusMachineBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel) || !be.enabled) {
			return;
		}
		MachineSpec spec = be.getSpec();
		if (spec == null) {
			return;
		}

		ModWorldState.registerMachinePos(level, pos);
		long gameTime = serverLevel.getGameTime();

		// 1. Update local mechanical rotation every 10 ticks (no full-world scans)
		if ((gameTime + be.tickOffset) % 10 == 0) {
			be.updateMechanicalNeighborhood(serverLevel, pos, spec);
			be.shareEnergyAndFluidWithNeighbors(serverLevel, pos, spec);
		}

		// 2. Execute machine behavior once per second or faster for key machines
		boolean fastTick = spec.id().equals("mechanical_conveyor") || spec.id().equals("mechanical_elevator");
		if (!fastTick && (gameTime + be.tickOffset) % 20 != 0) {
			return;
		}

		if (be.breakerTripped) {
			be.lastStatus = "TRIPPED — Reset breaker";
			return;
		}

		switch (spec.id()) {
			case "mechanical_press" -> be.tickProcessor(spec, true, false, false, input -> ModWorldState.resolvePressOutput(input), 1);
			case "industrial_crusher" -> be.tickProcessor(spec, true, false, false, input -> ModWorldState.resolveCrusherOutput(input), 2);
			case "mechanical_furnace" -> be.tickProcessor(spec, true, false, false, input -> ModWorldState.resolveFurnaceOutput(input), 1);
			case "space_resource_processor" -> be.tickProcessor(spec, false, true, false, input -> ModWorldState.resolveSpaceProcessorOutput(input), 2);
			case "industrial_mixer" -> be.tickMixer(spec);
			case "industrial_assembler" -> be.tickAssembler(spec);
			case "electric_generator", "industrial_power_station" -> be.tickFuelGenerator(spec);
			case "mechanical_generator" -> be.tickMechanicalGenerator(spec);
			case "space_solar_array" -> {
				long gen = ModDimensions.isInOrbit(serverLevel) ? 9600L : 4800L; // per second (20t)
				be.addEnergy(gen);
				be.lastStatus = ModDimensions.isInOrbit(serverLevel) ? "Orbital Peak (960 NX/t)" : "Solar Active (480 NX/t)";
			}
			case "dyson_receiver" -> {
				double mult = ModWorldState.getSpaceState().dysonMultiplier();
				long gen = Math.round(16000L * 20L * mult);
				be.addEnergy(Math.min(be.energyCapacity, gen / 4));
				be.lastStatus = "Dyson Beam x" + String.format("%.2f", mult);
			}
			case "high_energy_generator", "fusion_reactor", "antimatter_containment" -> be.tickReactor(serverLevel, pos, spec);
			case "reactor_cooling_system" -> be.tickCoolingUnit(serverLevel, pos, spec);
			case "research_laboratory", "scientific_analyzer", "advanced_research_computer" -> be.tickResearch(serverLevel, pos, spec);
			case "mechanical_conveyor" -> { if (gameTime % 10 == 0) be.tickItemPush(serverLevel, pos, state.getValue(HorizontalDirectionalBlock.FACING)); }
			case "mechanical_elevator" -> { if (gameTime % 10 == 0) be.tickItemPush(serverLevel, pos, Direction.UP); }
			case "robotic_arm" -> be.tickRoboticArm(serverLevel, pos, state.getValue(HorizontalDirectionalBlock.FACING));
			case "mining_robot" -> be.tickMiningRobot(serverLevel, pos, state.getValue(HorizontalDirectionalBlock.FACING), spec);
			case "mechanical_drill" -> be.tickMechanicalDrill(serverLevel, pos, state.getValue(HorizontalDirectionalBlock.FACING));
			case "transport_robot", "industrial_drone" -> be.tickRobotCycle(spec);
			case "robot_charging_station" -> be.tickChargingStation(serverLevel, pos);
			case "mechanical_pump" -> be.tickPump(serverLevel, pos);
			case "matter_fabricator" -> be.tickMatterFabricator(spec);
			case "interstellar_depot" -> be.tickInterstellarDepot(spec);
			case "megastructure_terminal" -> be.tickMegastructure(spec);
			case "planetary_shield" -> be.tickPlanetaryShield(serverLevel, pos, spec);
			case "gravity_stabilizer" -> be.tickGravityStabilizer(serverLevel, pos, spec);
			case "atmospheric_regulator" -> be.tickAtmosphericRegulator(serverLevel, pos, spec);
			case "energy_storage_facility", "battery", "advanced_battery", "capacitor" -> {
				be.lastStatus = "Stored: " + be.storedEnergy + "/" + be.energyCapacity + " NX";
			}
			default -> {
				if (spec.energyPerTick() < 0) {
					be.addEnergy(Math.abs(spec.energyPerTick()) * 20L);
				}
			}
		}
	}

	private void updateMechanicalNeighborhood(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (spec.rpmRequirement() < 0) {
			if (spec.energyPerTick() > 0 && storedEnergy < spec.energyPerTick() * 2L) {
				currentRpm = 0;
				lastStatus = "Needs NX power";
				return;
			}
			if (spec.energyPerTick() > 0) {
				extractEnergy(spec.energyPerTick() * 10L);
			}
			currentRpm = Math.min(rpmLimit, Math.abs(spec.rpmRequirement())) * (reversed ? -1 : 1);
			currentStressCapacity = Math.abs(spec.stressValue());
			overstressed = false;
			lastStatus = "Driving " + Math.round(Math.abs(currentRpm)) + " RPM";
			return;
		}
		// Inherit strongest neighbor rotational speed
		double bestRpm = 0.0;
		double bestCap = 0.0;
		double neighborLoad = Math.max(0, spec.stressValue());
		for (Direction dir : Direction.values()) {
			BlockPos np = pos.relative(dir);
			if (level.getBlockEntity(np) instanceof NexusMachineBlockEntity nbe && nbe.enabled && !nbe.breakerTripped) {
				MachineSpec ns = nbe.getSpec();
				if (ns != null && (ns.id().equals("clutch") && !nbe.enabled)) {
					continue;
				}
				double nRpm = Math.abs(nbe.currentRpm);
				if (nRpm > bestRpm) {
					if (spec.id().equals("large_gear") && ns != null && ns.id().equals("small_gear")) {
						bestRpm = nRpm * 0.5;
					} else if (spec.id().equals("small_gear") && ns != null && ns.id().equals("large_gear")) {
						bestRpm = nRpm * 2.0;
					} else {
						bestRpm = nRpm;
					}
					bestCap = Math.max(bestCap, nbe.currentStressCapacity);
				}
			}
		}
		if (spec.id().equals("flywheel")) {
			bestCap += Math.abs(spec.stressValue());
		}
		if (spec.id().equals("mechanical_controller")) {
			bestRpm = Math.min(bestRpm, rpmLimit);
		}
		this.currentRpm = Math.min(rpmLimit, bestRpm) * (reversed ? -1 : 1);
		this.currentStressCapacity = bestCap;
		this.currentStressLoad = neighborLoad;
		this.overstressed = bestRpm > 0 && bestCap > 0 && neighborLoad > bestCap;
		if (this.overstressed) {
			this.currentRpm = 0;
			this.lastStatus = "OVERSTRESSED";
		}
	}

	private void shareEnergyAndFluidWithNeighbors(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (energyCapacity > 0 && storedEnergy > 0 && !spec.consumesPower()) {
			for (Direction dir : Direction.values()) {
				BlockPos np = pos.relative(dir);
				if (level.getBlockEntity(np) instanceof NexusMachineBlockEntity nbe && nbe.energyCapacity > nbe.storedEnergy) {
					long push = Math.min(storedEnergy / 2 + 1, Math.min(5000L, nbe.energyCapacity - nbe.storedEnergy));
					if (push > 0) {
						nbe.addEnergy(extractEnergy(push));
					}
				}
			}
		}
		// Conduct through cables
		if (spec.id().contains("cable") || spec.id().equals("power_connector") || spec.id().equals("transformer")) {
			for (Direction dir : Direction.values()) {
				BlockPos np = pos.relative(dir);
				if (level.getBlockEntity(np) instanceof NexusMachineBlockEntity nbe && nbe.energyCapacity > 0) {
					if (storedEnergy > nbe.storedEnergy + 10) {
						long diff = (storedEnergy - nbe.storedEnergy) / 2;
						nbe.addEnergy(extractEnergy(diff));
					}
				}
			}
		}
		if (fluidTank.amountMb() > 0 && (spec.id().equals("fluid_pipe") || spec.id().equals("mechanical_pump") || spec.id().equals("fluid_tank"))) {
			for (Direction dir : Direction.values()) {
				if (level.getBlockEntity(pos.relative(dir)) instanceof NexusMachineBlockEntity nbe) {
					if (nbe.getFluidTank().capacityMb() > nbe.getFluidTank().amountMb()) {
						fluidTank.transferTo(nbe.getFluidTank(), 500);
					}
				}
			}
		}
	}

	@FunctionalInterface
	private interface SingleRecipeResolver {
		String resolve(String inputId);
	}

	private void tickProcessor(MachineSpec spec, boolean needsRpm, boolean needsPower, boolean isSpace,
							   SingleRecipeResolver resolver, int outCount) {
		if (needsRpm && Math.abs(currentRpm) < Math.max(8, spec.rpmRequirement())) {
			lastStatus = "Needs ≥" + spec.rpmRequirement() + " RPM";
			return;
		}
		if (needsPower && storedEnergy < spec.energyPerTick() * 20L) {
			lastStatus = "Low NX power";
			return;
		}
		ItemStack in = items.get(0);
		if (in.isEmpty()) {
			processProgress = 0;
			lastStatus = "Ready (insert input)";
			return;
		}
		String outId = resolver.resolve(NexusToolItem.resolveItemId(in));
		if (outId == null) {
			lastStatus = "Invalid recipe input";
			return;
		}
		Item outItem = resolveAnyItem(outId);
		if (outItem == null || !canFitOutput(1, outItem, outCount)) {
			lastStatus = "Output full";
			return;
		}
		if (needsPower) {
			extractEnergy(spec.energyPerTick() * 20L);
		}
		processProgress += 20;
		lastStatus = "Processing " + Math.min(100, (processProgress * 100) / maxProgress) + "%";
		if (processProgress >= maxProgress) {
			processProgress = 0;
			in.shrink(1);
			addOutput(1, outItem, outCount);
			lastStatus = "Completed cycle";
			setChanged();
		}
	}

	private void tickMixer(MachineSpec spec) {
		if (Math.abs(currentRpm) < 16) {
			lastStatus = "Needs ≥16 RPM";
			return;
		}
		ItemStack a = items.get(0);
		ItemStack b = items.get(1);
		if (a.isEmpty() || b.isEmpty()) {
			lastStatus = "Insert 2 ingredients";
			return;
		}
		String outId = ModWorldState.resolveMixerOutput(NexusToolItem.resolveItemId(a), NexusToolItem.resolveItemId(b));
		if (outId == null) {
			lastStatus = "No matching alloy recipe";
			return;
		}
		Item outItem = resolveAnyItem(outId);
		if (outItem == null || !canFitOutput(2, outItem, 1)) {
			lastStatus = "Output full";
			return;
		}
		processProgress += 20;
		if (processProgress >= maxProgress) {
			processProgress = 0;
			a.shrink(1);
			b.shrink(1);
			addOutput(2, outItem, 1);
			lastStatus = "Mixed " + outId;
			setChanged();
		}
	}

	private void tickAssembler(MachineSpec spec) {
		long cost = Math.max(20L, spec.energyPerTick()) * 20L;
		if (storedEnergy < cost) {
			lastStatus = "Needs NX power";
			return;
		}
		if (items.get(0).isEmpty() || items.get(1).isEmpty()) {
			lastStatus = "Insert circuit/plate parts";
			return;
		}
		String id0 = NexusToolItem.resolveItemId(items.get(0));
		String id1 = NexusToolItem.resolveItemId(items.get(1));
		String outId = null;
		if (id0.contains("steel_plate") && id1.contains("redstone")) outId = "nexusindustries:basic_circuit";
		else if (id0.contains("basic_circuit") && id1.contains("copper_coil")) outId = "nexusindustries:advanced_circuit";
		else if (id0.contains("titanium_plate") && id1.contains("advanced_circuit")) outId = "nexusindustries:robot_chassis";
		else if (id0.contains("steel_plate") && id1.contains("iron_ingot")) outId = "nexusindustries:machine_casing";
		if (outId == null) {
			lastStatus = "No assembly match";
			return;
		}
		Item outItem = resolveAnyItem(outId);
		if (outItem == null || !canFitOutput(3, outItem, 1)) {
			lastStatus = "Output full";
			return;
		}
		extractEnergy(cost);
		items.get(0).shrink(1);
		items.get(1).shrink(1);
		addOutput(3, outItem, 1);
		lastStatus = "Assembled " + outId;
		setChanged();
	}

	private void tickFuelGenerator(MachineSpec spec) {
		ItemStack fuel = items.get(0);
		if (!fuel.isEmpty() && storedEnergy < energyCapacity) {
			String fid = NexusToolItem.resolveItemId(fuel);
			if (ModWorldState.isSolidFuel(fid)) {
				long gain = ModWorldState.getFuelEnergyValue(fid);
				fuel.shrink(1);
				addEnergy(gain);
				lastStatus = "Generating +" + Math.abs(spec.energyPerTick()) + " NX/t";
				setChanged();
				return;
			}
		}
		lastStatus = storedEnergy >= energyCapacity ? "Buffer full" : "Insert coal/charcoal fuel";
	}

	private void tickMechanicalGenerator(MachineSpec spec) {
		if (Math.abs(currentRpm) >= 16) {
			long gen = Math.round(Math.abs(spec.energyPerTick()) * 20L * Math.min(3.0, Math.abs(currentRpm) / 32.0));
			addEnergy(gen);
			lastStatus = "Dynamo +" + Math.round(gen / 20.0) + " NX/t";
		} else {
			lastStatus = "Needs ≥16 RPM";
		}
	}

	private void tickReactor(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (reactorModel == null) {
			return;
		}
		boolean hasFuel = !items.get(0).isEmpty();
		double coolantRatio = fluidTank.fillRatio();
		// Bonus cooling from adjacent Reactor Cooling System
		for (Direction dir : Direction.values()) {
			if (level.getBlockEntity(pos.relative(dir)) instanceof NexusMachineBlockEntity nbe
				&& nbe.machineId.equals("reactor_cooling_system")) {
				coolantRatio = Math.min(1.0, coolantRatio + 0.45);
			}
		}
		if (hasFuel && reactorModel.mode() == ReactorSafetyModel.ReactorMode.OFFLINE && coolantRatio >= 0.25) {
			reactorModel.requestStart();
		}
		double mult = reactorModel.tick(coolantRatio, hasFuel);
		if (mult > 0.0) {
			long gen = Math.round(Math.abs(spec.energyPerTick()) * 20L * mult);
			addEnergy(gen);
			if (fluidTank.amountMb() > 0) {
				fluidTank.extract(25, false);
			}
			cycleCounter++;
			if (cycleCounter % 15 == 0) {
				items.get(0).shrink(1);
			}
			if (spec.id().equals("antimatter_containment") && cycleCounter % 10 == 0) {
				Item am = resolveAnyItem("nexusindustries:antimatter_cell");
				if (am != null && canFitOutput(1, am, 1)) {
					addOutput(1, am, 1);
				}
			}
		}
		lastStatus = reactorModel.safetyAlert() + " (" + Math.round(reactorModel.temperatureK()) + "K)";
		setChanged();
	}

	private void tickCoolingUnit(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (fluidTank.amountMb() < fluidTank.capacityMb()) {
			fluidTank.insert(NexusFluidType.COOLANT, 150, false);
		}
		lastStatus = "Coolant: " + fluidTank.amountMb() + "/" + fluidTank.capacityMb() + " mB";
	}

	private void tickResearch(ServerLevel level, BlockPos pos, MachineSpec spec) {
		long cost = Math.max(10L, spec.energyPerTick()) * 20L;
		if (storedEnergy < cost) {
			lastStatus = "Needs NX power";
			return;
		}
		ItemStack sample = items.get(0);
		if (sample.isEmpty()) {
			lastStatus = "Insert research sample";
			return;
		}
		int value = ModWorldState.getSampleResearchValue(NexusToolItem.resolveItemId(sample));
		if (value <= 0) {
			lastStatus = "Unknown sample item";
			return;
		}
		int bonus = spec.id().equals("scientific_analyzer") ? 2 : spec.id().equals("advanced_research_computer") ? 4 : 1;
		extractEnergy(cost);
		sample.shrink(1);
		int awarded = value * bonus;
		if (ownerId != null) {
			ModWorldState.getProgress(ownerId).addResearchPoints(awarded);
		} else {
			Player nearest = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16.0, false);
			if (nearest != null) {
				ModWorldState.getProgress(nearest.getUUID()).addResearchPoints(awarded);
			}
		}
		lastStatus = "Researched +" + awarded + " RP";
		setChanged();
	}

	private void tickItemPush(ServerLevel level, BlockPos pos, Direction dir) {
		ItemStack stack = items.get(0);
		if (stack.isEmpty()) {
			return;
		}
		BlockPos targetPos = pos.relative(dir);
		if (level.getBlockEntity(targetPos) instanceof Container target) {
			for (int i = 0; i < target.getContainerSize(); i++) {
				ItemStack existing = target.getItem(i);
				if (existing.isEmpty()) {
					target.setItem(i, stack.copyWithCount(1));
					stack.shrink(1);
					target.setChanged();
					setChanged();
					lastStatus = "Transferred item";
					return;
				} else if (ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
					existing.grow(1);
					stack.shrink(1);
					target.setChanged();
					setChanged();
					lastStatus = "Transferred item";
					return;
				}
			}
		}
	}

	private void tickRoboticArm(ServerLevel level, BlockPos pos, Direction facing) {
		if (robotState == null) return;
		robotState.setEnergy(storedEnergy);
		BlockPos srcPos = pos.relative(facing.getOpposite());
		BlockPos dstPos = pos.relative(facing);
		boolean moved = false;
		if (level.getBlockEntity(srcPos) instanceof Container src && level.getBlockEntity(dstPos) instanceof Container dst) {
			for (int i = 0; i < src.getContainerSize(); i++) {
				ItemStack s = src.getItem(i);
				if (!s.isEmpty() && insertIntoContainer(dst, s.copyWithCount(1))) {
					s.shrink(1);
					src.setChanged();
					dst.setChanged();
					moved = true;
					break;
				}
			}
		}
		robotState.setTask(RobotState.Task.TRANSFER_ITEM);
		robotState.stepCycle(moved);
		storedEnergy = Math.min(energyCapacity, robotState.energy());
		lastStatus = robotState.statusMessage();
	}

	private void tickMiningRobot(ServerLevel level, BlockPos pos, Direction facing, MachineSpec spec) {
		if (robotState == null) return;
		robotState.setEnergy(storedEnergy);
		BlockPos target = pos.relative(facing);
		BlockState ts = level.getBlockState(target);
		boolean canMine = !ts.isAir() && ts.getDestroySpeed(level, target) >= 0;
		robotState.setTask(RobotState.Task.MINE_AREA);
		if (robotState.stepCycle(canMine) && canMine) {
			Item drop = ts.getBlock().asItem();
			if (drop != null && canFitOutput(0, drop, 1)) {
				level.destroyBlock(target, false);
				addOutput(0, drop, 1);
				setChanged();
			}
		}
		storedEnergy = Math.min(energyCapacity, robotState.energy());
		lastStatus = robotState.statusMessage();
	}

	private void tickMechanicalDrill(ServerLevel level, BlockPos pos, Direction facing) {
		if (Math.abs(currentRpm) < 16) {
			lastStatus = "Needs ≥16 RPM";
			return;
		}
		BlockPos target = pos.relative(facing);
		BlockState ts = level.getBlockState(target);
		if (!ts.isAir() && ts.getDestroySpeed(level, target) >= 0) {
			Item drop = ts.getBlock().asItem();
			if (drop != null && canFitOutput(0, drop, 1)) {
				level.destroyBlock(target, false);
				addOutput(0, drop, 1);
				lastStatus = "Excavated " + ts.getBlock().getName().getString();
				setChanged();
			}
		} else {
			lastStatus = "Scanning block face";
		}
	}

	private void tickRobotCycle(MachineSpec spec) {
		if (robotState == null) return;
		robotState.setEnergy(storedEnergy);
		robotState.setTask(RobotState.Task.ASSIST_FACTORY);
		robotState.stepCycle(true);
		storedEnergy = Math.min(energyCapacity, robotState.energy());
		lastStatus = robotState.statusMessage();
	}

	private void tickChargingStation(ServerLevel level, BlockPos pos) {
		for (Direction dir : Direction.values()) {
			if (level.getBlockEntity(pos.relative(dir)) instanceof NexusMachineBlockEntity nbe && nbe.robotState != null) {
				long space = nbe.energyCapacity - nbe.storedEnergy;
				long charge = Math.min(space, Math.min(1000L, storedEnergy));
				if (charge > 0) {
					nbe.addEnergy(extractEnergy(charge));
					lastStatus = "Charging " + nbe.machineId;
				}
			}
		}
	}

	private void tickPump(ServerLevel level, BlockPos pos) {
		if (Math.abs(currentRpm) < 8) {
			lastStatus = "Needs ≥8 RPM";
			return;
		}
		BlockState below = level.getBlockState(pos.below());
		if (below.is(Blocks.WATER) || below.is(Blocks.WATER_CAULDRON)) {
			fluidTank.insert(NexusFluidType.WATER, 250, false);
			lastStatus = "Pumping Water (" + fluidTank.amountMb() + " mB)";
		} else {
			fluidTank.insert(NexusFluidType.COOLANT, 50, false);
			lastStatus = "Pressurizing (" + fluidTank.amountMb() + " mB)";
		}
	}

	private void tickMatterFabricator(MachineSpec spec) {
		long cost = Math.max(1200L, spec.energyPerTick()) * 20L;
		if (storedEnergy < cost) {
			lastStatus = "Charging (" + storedEnergy + "/" + cost + " NX)";
			return;
		}
		extractEnergy(cost);
		cycleCounter++;
		String outId = ModWorldState.resolveMatterOutput(cycleCounter);
		Item outItem = resolveAnyItem(outId);
		if (outItem != null && canFitOutput(0, outItem, 1)) {
			addOutput(0, outItem, 1);
			lastStatus = "Synthesized " + outId;
			setChanged();
		}
	}

	private void tickInterstellarDepot(MachineSpec spec) {
		long cost = 400L * 20L;
		if (storedEnergy < cost) {
			lastStatus = "Needs EV power";
			return;
		}
		extractEnergy(cost);
		cycleCounter++;
		if (cycleCounter % 5 == 0) {
			String outId = ModWorldState.resolveInterstellarOutput(cycleCounter);
			Item outItem = resolveAnyItem(outId);
			if (outItem != null && canFitOutput(1, outItem, 1)) {
				addOutput(1, outItem, 1);
				ModWorldState.getSpaceState().recordShipment();
				lastStatus = "Cargo received: " + outId;
				setChanged();
			}
		} else {
			lastStatus = "Dispatch in transit...";
		}
	}

	private void tickMegastructure(MachineSpec spec) {
		ItemStack in = items.get(0);
		if (!in.isEmpty()) {
			String id = NexusToolItem.resolveItemId(in);
			if (id.contains("titanium") || id.contains("superconductor") || id.contains("quantum_chip")) {
				int count = Math.min(4, in.getCount());
				in.shrink(count);
				boolean leveled = ModWorldState.getSpaceState().contributeMaterials(count);
				lastStatus = leveled ? "STAGE UP! " + ModWorldState.getSpaceState().megastructureStage() + "/10"
					: "Contributed +" + count + " mats";
				setChanged();
			}
		}
	}

	private void tickPlanetaryShield(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (storedEnergy < 2000L) {
			lastStatus = "Shield Offline (Low NX)";
			return;
		}
		extractEnergy(2000L);
		AABB box = new AABB(pos).inflate(24.0);
		List<Monster> hostiles = level.getEntitiesOfClass(Monster.class, box);
		for (Monster mob : hostiles) {
			double dx = mob.getX() - (pos.getX() + 0.5);
			double dz = mob.getZ() - (pos.getZ() + 0.5);
			double dist = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
			mob.push((dx / dist) * 0.85, 0.25, (dz / dist) * 0.85);
		}
		lastStatus = "Shield Active (" + hostiles.size() + " repelled)";
	}

	private void tickGravityStabilizer(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (storedEnergy < 1000L) {
			lastStatus = "Offline (Low NX)";
			return;
		}
		extractEnergy(1000L);
		AABB box = new AABB(pos).inflate(16.0);
		for (Player p : level.getEntitiesOfClass(Player.class, box)) {
			p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
		}
		lastStatus = "Gravity Field Active";
	}

	private void tickAtmosphericRegulator(ServerLevel level, BlockPos pos, MachineSpec spec) {
		if (storedEnergy < 800L) {
			lastStatus = "Low Oxygen Power";
			return;
		}
		extractEnergy(800L);
		AABB box = new AABB(pos).inflate(24.0);
		for (Player p : level.getEntitiesOfClass(Player.class, box)) {
			p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, true, false));
		}
		lastStatus = "Atmosphere Pressurized";
	}

	private boolean canFitOutput(int slot, Item item, int count) {
		if (slot < 0 || slot >= items.size()) return false;
		ItemStack existing = items.get(slot);
		if (existing.isEmpty()) return true;
		return existing.is(item) && existing.getCount() + count <= existing.getMaxStackSize();
	}

	private void addOutput(int slot, Item item, int count) {
		ItemStack existing = items.get(slot);
		if (existing.isEmpty()) {
			items.set(slot, new ItemStack(item, count));
		} else if (existing.is(item)) {
			existing.grow(count);
		}
	}

	private boolean insertIntoContainer(Container dst, ItemStack stack) {
		for (int i = 0; i < dst.getContainerSize(); i++) {
			ItemStack existing = dst.getItem(i);
			if (existing.isEmpty()) {
				dst.setItem(i, stack);
				return true;
			}
			if (ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() + stack.getCount() <= existing.getMaxStackSize()) {
				existing.grow(stack.getCount());
				return true;
			}
		}
		return false;
	}

	private static Item resolveAnyItem(String fullId) {
		Identifier id = Identifier.tryParse(fullId);
		if (id == null) return null;
		if (id.getNamespace().equals(NexusIndustriesX.MOD_ID)) {
			return ModItems.get(id.getPath());
		}
		return BuiltInRegistries.ITEM.getValue(id);
	}

	public Component buildTelemetryReport() {
		MachineSpec spec = getSpec();
		String name = spec != null ? spec.name() : machineId;
		StringBuilder sb = new StringBuilder();
		sb.append("§b[").append(name).append("] §f").append(lastStatus);
		if (energyCapacity > 0) {
			sb.append(" §7| §eNX: ").append(storedEnergy).append("/").append(energyCapacity).append(" (").append(voltageTier.name()).append(")");
		}
		if (Math.abs(currentRpm) > 0 || (spec != null && spec.rpmRequirement() != 0)) {
			sb.append(" §7| §6RPM: ").append(Math.round(currentRpm)).append(overstressed ? " [OVERSTRESSED]" : "");
		}
		if (fluidTank.capacityMb() > 0 && fluidTank.amountMb() > 0) {
			sb.append(" §7| §3Fluid: ").append(fluidTank.fluid().displayName()).append(" ").append(fluidTank.amountMb()).append("mB");
		}
		return Component.literal(sb.toString());
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.putString("MachineId", machineId);
		out.putLong("StoredEnergy", storedEnergy);
		out.putLong("EnergyCapacity", energyCapacity);
		out.putInt("VoltageTier", voltageTier.index());
		out.putString("FluidId", fluidTank.fluid().id());
		out.putInt("FluidMb", fluidTank.amountMb());
		out.putDouble("CurrentRpm", currentRpm);
		out.putInt("RpmLimit", rpmLimit);
		out.putBoolean("Enabled", enabled);
		out.putBoolean("BreakerTripped", breakerTripped);
		out.putBoolean("Reversed", reversed);
		out.putInt("LogicGate", logicGateType.ordinal());
		out.putInt("ProcessProgress", processProgress);
		out.putInt("CycleCounter", cycleCounter);
		out.putString("LastStatus", lastStatus);
		if (ownerId != null) {
			out.putString("OwnerId", ownerId.toString());
		}
		ContainerHelper.saveAllItems(out, items);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		this.machineId = in.getStringOr("MachineId", this.machineId);
		initializeFromSpec();
		this.storedEnergy = in.getLongOr("StoredEnergy", 0L);
		this.energyCapacity = Math.max(this.energyCapacity, in.getLongOr("EnergyCapacity", this.energyCapacity));
		this.voltageTier = VoltageTier.fromIndex(in.getIntOr("VoltageTier", this.voltageTier.index()));
		this.fluidTank.load(NexusFluidType.byId(in.getStringOr("FluidId", "empty")), in.getIntOr("FluidMb", 0));
		this.currentRpm = in.getDoubleOr("CurrentRpm", 0.0);
		this.rpmLimit = in.getIntOr("RpmLimit", 256);
		this.enabled = in.getBooleanOr("Enabled", true);
		this.breakerTripped = in.getBooleanOr("BreakerTripped", false);
		this.reversed = in.getBooleanOr("Reversed", false);
		int lg = in.getIntOr("LogicGate", 0);
		LogicGateType[] vals = LogicGateType.values();
		this.logicGateType = vals[Math.max(0, Math.min(vals.length - 1, lg))];
		this.processProgress = in.getIntOr("ProcessProgress", 0);
		this.cycleCounter = in.getIntOr("CycleCounter", 0);
		this.lastStatus = in.getStringOr("LastStatus", "Idle");
		String ownerStr = in.getStringOr("OwnerId", "");
		if (!ownerStr.isEmpty()) {
			try {
				this.ownerId = UUID.fromString(ownerStr);
			} catch (IllegalArgumentException ignored) {
				this.ownerId = null;
			}
		}
		ContainerHelper.loadAllItems(in, items);
	}

	@Override
	public int getContainerSize() { return items.size(); }

	@Override
	public boolean isEmpty() {
		for (ItemStack s : items) {
			if (!s.isEmpty()) return false;
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) { return items.get(slot); }

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack res = ContainerHelper.removeItem(items, slot, amount);
		if (!res.isEmpty()) setChanged();
		return res;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		if (stack.getCount() > getMaxStackSize()) {
			stack.setCount(getMaxStackSize());
		}
		setChanged();
	}

	@Override
	public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

	@Override
	public void clearContent() { items.clear(); }

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (this.level != null && !this.level.isClientSide()) {
			ModWorldState.unregisterMachinePos(this.level, this.worldPosition);
		}
	}
}
