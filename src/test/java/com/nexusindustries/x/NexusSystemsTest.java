package com.nexusindustries.x;

import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.core.TechSystem;
import com.nexusindustries.x.core.TechTier;
import com.nexusindustries.x.engine.computing.AutomationRule;
import com.nexusindustries.x.engine.computing.LogicGateType;
import com.nexusindustries.x.engine.creator.BlueprintCodec;
import com.nexusindustries.x.engine.creator.BlueprintEngine;
import com.nexusindustries.x.engine.creator.CreatorBlueprint;
import com.nexusindustries.x.engine.electrical.ElectricalNetwork;
import com.nexusindustries.x.engine.electrical.ElectricalNode;
import com.nexusindustries.x.engine.electrical.EnergyStorage;
import com.nexusindustries.x.engine.electrical.VoltageTier;
import com.nexusindustries.x.engine.fluid.FluidTank;
import com.nexusindustries.x.engine.fluid.NexusFluidType;
import com.nexusindustries.x.engine.manual.ManualCatalog;
import com.nexusindustries.x.engine.mechanical.MechanicalNetwork;
import com.nexusindustries.x.engine.mechanical.MechanicalNode;
import com.nexusindustries.x.engine.robotics.RobotState;
import com.nexusindustries.x.engine.science.PlayerProgress;
import com.nexusindustries.x.engine.science.ReactorSafetyModel;
import com.nexusindustries.x.engine.science.ResearchTree;
import com.nexusindustries.x.engine.space.SpaceState;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

public class NexusSystemsTest {

	@Test
	void catalogContains50TechSystemsAnd10Tiers() {
		assertEquals(10, TechTier.values().length);
		assertEquals(50, TechSystem.ALL.size());
		Set<Integer> nums = new HashSet<>();
		for (TechSystem s : TechSystem.ALL) {
			assertTrue(nums.add(s.number()), "Duplicate system number: " + s.number());
		}
	}

	@Test
	void machineCatalogHasUniqueIdsAndValidRecipes() {
		assertTrue(MachineSpec.ALL.size() >= 80, "Expected >=80 functional machines");
		Set<String> ids = new HashSet<>();
		for (MachineSpec m : MachineSpec.ALL) {
			assertTrue(ids.add(m.id()), "Duplicate machine id: " + m.id());
			assertNotNull(m.name());
			assertFalse(m.description().isBlank());
			assertFalse(m.troubleshooting().isBlank());
			if (!m.recipePattern().isEmpty()) {
				assertEquals(3, m.recipePattern().size(), "Recipe must have 3 rows for " + m.id());
				for (String row : m.recipePattern()) {
					assertEquals(3, row.length(), "Recipe row must have 3 cols for " + m.id());
					for (char c : row.toCharArray()) {
						if (c != ' ') {
							assertTrue(m.recipeKey().containsKey(String.valueOf(c)),
								"Missing recipe key '" + c + "' in " + m.id());
						}
					}
				}
			}
		}
	}

	@Test
	void mechanicalNetworkGearRatiosAndOverstress() {
		MechanicalNetwork net = new MechanicalNetwork();
		var motor = new MechanicalNode(1, "mechanical_motor", MechanicalNode.Role.SOURCE, 0, 32, 256, 0, 1.0);
		var small = new MechanicalNode(2, "small_gear", MechanicalNode.Role.GEAR_SMALL, 16, 0, 0, 0, 0.98);
		var large = new MechanicalNode(3, "large_gear", MechanicalNode.Role.GEAR_LARGE, 32, 0, 0, 0, 0.98);
		var crusher = new MechanicalNode(4, "industrial_crusher", MechanicalNode.Role.CONSUMER, 0, 0, 0, 32, 0.95);
		net.addNode(motor);
		net.addNode(small);
		net.addNode(large);
		net.addNode(crusher);
		net.connect(1, 2, MechanicalNetwork.Link.LinkType.COAXIAL);
		net.connect(2, 3, MechanicalNetwork.Link.LinkType.GEAR_MESH);
		net.connect(3, 4, MechanicalNetwork.Link.LinkType.COAXIAL);
		net.solve();

		assertEquals(32.0, small.rpm(), 0.01);
		assertEquals(-16.0, large.rpm(), 0.01); // 2:1 speed reduction + direction reversal
		assertFalse(crusher.isOverstressed());
		assertTrue(large.torque() > small.torque(), "Large gear must increase torque");

		// Overload with massive consumer demand
		var heavy = new MechanicalNode(5, "heavy_load", MechanicalNode.Role.CONSUMER, 0, 0, 0, 600, 1.0);
		net.addNode(heavy);
		net.connect(4, 5, MechanicalNetwork.Link.LinkType.COAXIAL);
		net.solve();
		assertTrue(crusher.isOverstressed());
		assertEquals(0.0, crusher.rpm(), 0.01);
	}

	@Test
	void mechanicalClutchIsolatesBranch() {
		MechanicalNetwork net = new MechanicalNetwork();
		var motor = new MechanicalNode(1, "motor", MechanicalNode.Role.SOURCE, 0, 32, 256, 0, 1.0);
		var clutch = new MechanicalNode(2, "clutch", MechanicalNode.Role.CLUTCH, 0, 0, 0, 0, 1.0);
		var press = new MechanicalNode(3, "press", MechanicalNode.Role.CONSUMER, 0, 0, 0, 16, 1.0);
		net.addNode(motor);
		net.addNode(clutch);
		net.addNode(press);
		net.connect(1, 2, MechanicalNetwork.Link.LinkType.COAXIAL);
		net.connect(2, 3, MechanicalNetwork.Link.LinkType.COAXIAL);
		clutch.setEnabled(false);
		net.solve();
		assertFalse(press.isSpinning());

		clutch.setEnabled(true);
		net.solve();
		assertTrue(press.isSpinning());
	}

	@Test
	void electricalNetworkBalancesStoresAndTripsBreaker() {
		ElectricalNetwork grid = new ElectricalNetwork();
		var gen = new ElectricalNode(1, "electric_generator", ElectricalNode.Role.GENERATOR, VoltageTier.LV, 0.1, 1000,
			new EnergyStorage(10000, 1000, 1000, VoltageTier.LV), 100, 0);
		var cable = new ElectricalNode(2, "copper_cable", ElectricalNode.Role.CABLE, VoltageTier.LV, 1.0, 1000, null, 0, 0);
		var bat = new ElectricalNode(3, "battery", ElectricalNode.Role.BATTERY, VoltageTier.LV, 0.1, 1000,
			new EnergyStorage(5000, 500, 500, VoltageTier.LV), 0, 0);
		var motor = new ElectricalNode(4, "electric_motor", ElectricalNode.Role.CONSUMER, VoltageTier.LV, 0.1, 1000,
			new EnergyStorage(2000, 500, 500, VoltageTier.LV), 0, 40);
		grid.addNode(gen);
		grid.addNode(cable);
		grid.addNode(bat);
		grid.addNode(motor);
		grid.connect(1, 2);
		grid.connect(2, 3);
		grid.connect(2, 4);
		grid.tick();

		assertTrue(bat.storage().stored() > 0, "Surplus generation should charge battery");
		assertEquals(40, motor.lastDelivered(), "Motor should receive full 40 NX/t");

		// Test over-voltage breaker trip (HV generator feeding LV consumer without transformer)
		ElectricalNetwork unsafe = new ElectricalNetwork();
		var hvGen = new ElectricalNode(10, "fusion_reactor", ElectricalNode.Role.GENERATOR, VoltageTier.HV, 0.0, 5000, null, 1000, 0);
		var breaker = new ElectricalNode(11, "circuit_breaker", ElectricalNode.Role.BREAKER, VoltageTier.HV, 0.0, 5000, null, 0, 0);
		var lvConsumer = new ElectricalNode(12, "lv_machine", ElectricalNode.Role.CONSUMER, VoltageTier.LV, 0.0, 500, null, 0, 20);
		unsafe.addNode(hvGen);
		unsafe.addNode(breaker);
		unsafe.addNode(lvConsumer);
		unsafe.connect(10, 11);
		unsafe.connect(11, 12);
		unsafe.tick();
		assertTrue(breaker.isTripped(), "Circuit breaker must trip on un-transformed over-voltage");
	}

	@Test
	void fluidTankPreventsMixingAndDuplication() {
		FluidTank a = new FluidTank(1000);
		FluidTank b = new FluidTank(1000);
		assertEquals(600, a.insert(NexusFluidType.COOLANT, 600, false));
		assertEquals(0, a.insert(NexusFluidType.FUEL, 200, false)); // No mixing
		assertEquals(600, a.transferTo(b, 800));
		assertEquals(0, a.amountMb());
		assertEquals(600, b.amountMb());
		assertEquals(NexusFluidType.COOLANT, b.fluid());
	}

	@Test
	void logicGatesAndSafeAutomationRules() {
		assertTrue(LogicGateType.AND.evaluate(true, true, false, 0, 0, 0, 0));
		assertFalse(LogicGateType.AND.evaluate(true, false, false, 0, 0, 0, 0));
		assertTrue(LogicGateType.XOR.evaluate(true, false, false, 0, 0, 0, 0));
		assertTrue(LogicGateType.LATCH.evaluate(false, false, true, 0, 0, 0, 0));
		assertFalse(LogicGateType.LATCH.evaluate(false, true, true, 0, 0, 0, 0));
		assertTrue(LogicGateType.COMPARATOR.evaluate(false, false, false, 80, 75, 0, 0));

		AutomationRule rule = new AutomationRule("r1", "Overheat SCRAM",
			AutomationRule.Metric.REACTOR_TEMP_K, AutomationRule.Operator.GTE, 1050,
			AutomationRule.Action.TRIGGER_SCRAM, "reactor_1", true);
		assertFalse(rule.matches(900));
		assertTrue(rule.matches(1100));
	}

	@Test
	void roboticsAutoChargeAndCycle() {
		RobotState bot = new RobotState(RobotState.RobotType.MINING_ROBOT);
		bot.setTask(RobotState.Task.MINE_AREA);
		bot.setEnergy(100);
		assertFalse(bot.stepCycle(true));
		assertFalse(bot.stepCycle(true));
		assertTrue(bot.energy() < 100);
		bot.setEnergy(5); // Below energyPerCycle
		assertFalse(bot.stepCycle(true));
		assertEquals(RobotState.Task.CHARGE, bot.task());
	}

	@Test
	void reactorAutoScramProtectsCore() {
		ReactorSafetyModel nuclear = ReactorSafetyModel.nuclear();
		nuclear.requestStart();
		for (int i = 0; i < 120; i++) {
			nuclear.tick(0.0, true); // Zero coolant!
		}
		assertEquals(ReactorSafetyModel.ReactorMode.SCRAM_SHUTDOWN, nuclear.mode());
		assertTrue(nuclear.scramCount() >= 1);
	}

	@Test
	void researchTreeProgressionAndManualState() {
		PlayerProgress prog = new PlayerProgress();
		assertTrue(prog.hasResearch("basic_engineering"));
		prog.addResearchPoints(200);
		assertTrue(ResearchTree.canUnlock(ResearchTree.byId("mechanical_industry"), prog));
		assertTrue(prog.unlockResearch("mechanical_industry", 40, TechTier.TIER_2));
		assertEquals(2, prog.currentTierLevel());
		assertTrue(prog.toggleFavorite("machine:industrial_crusher"));
		assertTrue(prog.isFavorite("machine:industrial_crusher"));
		for (int i = 0; i < 20; i++) {
			prog.recordPageView("page_" + i);
		}
		assertEquals(PlayerProgress.MAX_RECENT_PAGES, prog.recentPages().size());
	}

	@Test
	void spaceLaunchValidationAndMegastructures() {
		assertFalse(SpaceState.validateLaunch(SpaceState.Destination.ORBITAL_STATION, false, 4000, 10000).ready());
		assertFalse(SpaceState.validateLaunch(SpaceState.Destination.ORBITAL_STATION, true, 500, 10000).ready());
		assertTrue(SpaceState.validateLaunch(SpaceState.Destination.ORBITAL_STATION, true, 4000, 10000).ready());

		SpaceState ss = new SpaceState();
		assertTrue(ss.contributeMaterials(SpaceState.MATERIALS_PER_STAGE));
		assertEquals(1, ss.megastructureStage());
		assertEquals(1.25, ss.dysonMultiplier(), 0.001);
	}

	@Test
	void creatorEngineSimulationAndStrictCodec() {
		CreatorBlueprint crusher = CreatorBlueprint.starterMechanicalCrusher();
		var report = BlueprintEngine.simulate(crusher, 20);
		assertTrue(report.valid(), "Starter Mechanical Crusher must be valid");
		assertFalse(report.mechanicalOverstressed());
		assertTrue(report.averageRpm() > 0);

		CreatorBlueprint grid = CreatorBlueprint.starterPowerGrid();
		var gridReport = BlueprintEngine.simulate(grid, 20);
		assertTrue(gridReport.valid(), "Starter Power Grid must be valid");
		assertTrue(gridReport.totalNxGeneration() > gridReport.totalNxDemand());

		String json = BlueprintCodec.toJson(crusher);
		CreatorBlueprint parsed = BlueprintCodec.fromJson(json);
		assertEquals(crusher.name(), parsed.name());
		assertEquals(crusher.components().size(), parsed.components().size());
		assertEquals(crusher.connections().size(), parsed.connections().size());

		// Reject tampered schema version / unknown machine ID
		assertThrows(IllegalArgumentException.class, () ->
			BlueprintCodec.fromJson("{\"schemaVersion\":99,\"name\":\"bad\",\"components\":[]}"));
		assertThrows(IllegalArgumentException.class, () ->
			BlueprintCodec.fromJson("{\"schemaVersion\":1,\"components\":[{\"nodeId\":\"x\",\"machineId\":\"evil_script\",\"gridX\":0,\"gridY\":0}]}"));
	}

	@Test
	void fieldManualCatalogIsComplete() {
		assertEquals(21, ManualCatalog.SECTIONS.size());
		assertEquals(6, ManualCatalog.TUTORIALS.size());
		assertTrue(ManualCatalog.searchMachines("crusher", null).stream().anyMatch(m -> m.id().equals("industrial_crusher")));
		assertTrue(ManualCatalog.totalGuidePages() >= 150);
	}
}
