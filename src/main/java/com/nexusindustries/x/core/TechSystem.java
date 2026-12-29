package com.nexusindustries.x.core;

import java.util.List;

/**
 * Catalog of all 50 technology systems in NEXUS INDUSTRIES X, honestly tracking
 * implementation depth (FUNCTIONAL vs SIMULATED_SUBSYSTEM).
 */
public record TechSystem(
	int number,
	String name,
	TechTier tier,
	MachineCategory category,
	ImplementationDepth depth,
	String summary,
	List<String> keyMachineIds
) {
	public enum ImplementationDepth {
		FUNCTIONAL("Functional"),
		SIMULATED("Functional (System Simulation)");

		private final String label;

		ImplementationDepth(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}
	}

	public static final List<TechSystem> ALL = List.of(
		// Mechanical & Industrial (1-8)
		new TechSystem(1, "Advanced Mechanical Engineering", TechTier.TIER_2, MachineCategory.MECHANICAL, ImplementationDepth.FUNCTIONAL,
			"Shafts, gearboxes, flywheels, bearings, and mechanical torque/RPM physics.", List.of("mechanical_shaft", "gearbox", "large_gearbox", "flywheel", "bearing")),
		new TechSystem(2, "Rotational Power Networks", TechTier.TIER_2, MachineCategory.MECHANICAL, ImplementationDepth.FUNCTIONAL,
			"Graph-solved rotational networks with gear ratios, direction reversal, SU stress, and overload stalls.", List.of("small_gear", "large_gear", "clutch", "mechanical_controller")),
		new TechSystem(3, "Industrial Machinery", TechTier.TIER_2, MachineCategory.INDUSTRIAL, ImplementationDepth.FUNCTIONAL,
			"Kinetic processing machines that consume RPM and stress to refine raw materials.", List.of("mechanical_press", "industrial_crusher", "industrial_mixer", "mechanical_furnace")),
		new TechSystem(4, "Mechanical Automation", TechTier.TIER_2, MachineCategory.INDUSTRIAL, ImplementationDepth.FUNCTIONAL,
			"World-interacting drills, saws, and automated industrial assemblers.", List.of("mechanical_drill", "mechanical_saw", "industrial_assembler")),
		new TechSystem(5, "Conveyor and Transportation Systems", TechTier.TIER_4, MachineCategory.LOGISTICS, ImplementationDepth.FUNCTIONAL,
			"Directional conveyor belts and vertical mechanical elevators that move real item stacks.", List.of("mechanical_conveyor", "mechanical_elevator")),
		new TechSystem(6, "Fluid Engineering", TechTier.TIER_4, MachineCategory.LOGISTICS, ImplementationDepth.FUNCTIONAL,
			"Pressurized pipes, fluid tanks, and mechanical pumps transporting water, steam, coolant, and fuel.", List.of("mechanical_pump", "fluid_pipe", "fluid_tank")),
		new TechSystem(7, "Smart Storage Networks", TechTier.TIER_4, MachineCategory.AUTOMATION, ImplementationDepth.FUNCTIONAL,
			"Indexed industrial storage terminals with real filtering, sorting, and slot management.", List.of("item_sorter", "item_filter", "storage_terminal")),
		new TechSystem(8, "Advanced Manufacturing", TechTier.TIER_4, MachineCategory.AUTOMATION, ImplementationDepth.FUNCTIONAL,
			"Multi-input automated assembly lines producing precision components and circuits.", List.of("industrial_assembler", "factory_controller")),

		// Electrical & Energy (9-15)
		new TechSystem(9, "Electrical Power Generation", TechTier.TIER_3, MachineCategory.ELECTRICAL, ImplementationDepth.FUNCTIONAL,
			"Fuel-fired and kinetic-coupled electrical generators producing NEXUS Energy (NX/t).", List.of("electric_generator", "mechanical_generator", "industrial_power_station")),
		new TechSystem(10, "Electrical Distribution Networks", TechTier.TIER_3, MachineCategory.ELECTRICAL, ImplementationDepth.FUNCTIONAL,
			"Voltage-aware cable networks with resistive losses and connected-graph balancing.", List.of("copper_cable", "insulated_cable", "advanced_cable", "power_connector")),
		new TechSystem(11, "Battery and Energy Storage", TechTier.TIER_3, MachineCategory.ELECTRICAL, ImplementationDepth.FUNCTIONAL,
			"Buffered chemical and solid-state energy storage blocks with charge/discharge limits.", List.of("battery", "advanced_battery", "capacitor", "energy_storage_facility")),
		new TechSystem(12, "Transformers and Voltage Systems", TechTier.TIER_3, MachineCategory.ELECTRICAL, ImplementationDepth.FUNCTIONAL,
			"LV/MV/HV/EV/IV/Quantum voltage step-up and step-down conversion with overload tripping.", List.of("transformer", "circuit_breaker")),
		new TechSystem(13, "Advanced Energy Management", TechTier.TIER_3, MachineCategory.ELECTRICAL, ImplementationDepth.FUNCTIONAL,
			"Real-time telemetry monitors, load prioritization, and automated breaker control.", List.of("power_controller", "energy_monitor", "electric_motor")),
		new TechSystem(14, "Nuclear Engineering", TechTier.TIER_7, MachineCategory.ENERGY_SCIENCE, ImplementationDepth.FUNCTIONAL,
			"High-output fission/high-energy generator with coolant loops, thermal safety, and auto-SCRAM.", List.of("high_energy_generator", "reactor_cooling_system")),
		new TechSystem(15, "Fusion Engineering", TechTier.TIER_7, MachineCategory.ENERGY_SCIENCE, ImplementationDepth.FUNCTIONAL,
			"Magnetic confinement fusion reactor requiring coolant, plasma stability, and high-voltage draw.", List.of("fusion_reactor", "reactor_cooling_system")),

		// Computing & Automation (16-21)
		new TechSystem(16, "Computer Engineering", TechTier.TIER_5, MachineCategory.COMPUTING, ImplementationDepth.FUNCTIONAL,
			"Industrial and advanced computers storing safe automation profiles and factory telemetry.", List.of("industrial_computer", "advanced_computer", "digital_terminal")),
		new TechSystem(17, "Digital Logic Systems", TechTier.TIER_5, MachineCategory.COMPUTING, ImplementationDepth.FUNCTIONAL,
			"Configurable AND/OR/NOT/XOR/LATCH/TIMER/COMPARATOR logic gates and world sensors.", List.of("logic_gate", "sensor")),
		new TechSystem(18, "Programmable Controllers", TechTier.TIER_5, MachineCategory.COMPUTING, ImplementationDepth.FUNCTIONAL,
			"Safe rule-based programmable controllers (zero arbitrary code execution).", List.of("programmable_controller")),
		new TechSystem(19, "Industrial Networking", TechTier.TIER_5, MachineCategory.COMPUTING, ImplementationDepth.FUNCTIONAL,
			"Channel-based packet routing connecting computers, controllers, and sensors across the factory.", List.of("network_router", "data_storage")),
		new TechSystem(20, "Factory Monitoring Systems", TechTier.TIER_5, MachineCategory.COMPUTING, ImplementationDepth.FUNCTIONAL,
			"Live digital displays and factory control panels showing RPM, voltage, alerts, and output.", List.of("digital_display", "factory_control_panel")),
		new TechSystem(21, "Automated Production Scheduling", TechTier.TIER_5, MachineCategory.AUTOMATION, ImplementationDepth.FUNCTIONAL,
			"Queued batch manufacturing jobs coordinated by the Factory Controller.", List.of("factory_controller", "industrial_computer")),

		// Robotics & AI (22-28)
		new TechSystem(22, "Robotic Arms", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Powered articulated arms transferring items between adjacent machines and conveyors.", List.of("robotic_arm")),
		new TechSystem(23, "Autonomous Mining Robots", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Energy-consuming mining units that excavate real blocks into attached storage.", List.of("mining_robot")),
		new TechSystem(24, "Transportation Robots", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Autonomous haulers moving cargo between registered pickup and dropoff nodes.", List.of("transport_robot")),
		new TechSystem(25, "Industrial Drones", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Compact aerial service drones operating from charging stations over short radii.", List.of("industrial_drone", "robot_charging_station")),
		new TechSystem(26, "Artificial Intelligence Core", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Deterministic safe heuristic core coordinating production, power reserves, and alerts.", List.of("ai_core")),
		new TechSystem(27, "Autonomous Factory Management", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Balances machine schedules and dispatches robots to prevent shortages or stalls.", List.of("autonomous_factory_controller")),
		new TechSystem(28, "Advanced Robotics", TechTier.TIER_6, MachineCategory.ROBOTICS, ImplementationDepth.FUNCTIONAL,
			"Central fleet coordination, power charging stations, and task queuing.", List.of("robot_controller", "robot_charging_station")),

		// Scientific & Futuristic (29-36)
		new TechSystem(29, "Research and Development", TechTier.TIER_7, MachineCategory.ENERGY_SCIENCE, ImplementationDepth.FUNCTIONAL,
			"Laboratories and analyzers generating Research Points to unlock Tiers 1–10.", List.of("research_laboratory", "scientific_analyzer", "advanced_research_computer")),
		new TechSystem(30, "Advanced Materials", TechTier.TIER_7, MachineCategory.ENERGY_SCIENCE, ImplementationDepth.FUNCTIONAL,
			"High-tier alloys, carbon composites, titanium, and superconductor processing.", List.of("advanced_material_processor")),
		new TechSystem(31, "Nanotechnology", TechTier.TIER_8, MachineCategory.QUANTUM, ImplementationDepth.FUNCTIONAL,
			"Precision nanofabrication converting refined feedstocks into nano-circuits and hulls.", List.of("nanotech_fabricator")),
		new TechSystem(32, "Quantum Computing", TechTier.TIER_8, MachineCategory.QUANTUM, ImplementationDepth.FUNCTIONAL,
			"Quantum processors accelerating late-game research and simulation tasks.", List.of("quantum_processor")),
		new TechSystem(33, "Quantum Engineering", TechTier.TIER_8, MachineCategory.QUANTUM, ImplementationDepth.FUNCTIONAL,
			"Entangled links and ultra-high voltage power stabilization hardware.", List.of("quantum_processor", "energy_storage_facility")),
		new TechSystem(34, "Matter Fabrication", TechTier.TIER_8, MachineCategory.QUANTUM, ImplementationDepth.FUNCTIONAL,
			"Converts massive energy reserves and coolant into synthesized raw materials.", List.of("matter_fabricator")),
		new TechSystem(35, "Gravity Engineering", TechTier.TIER_8, MachineCategory.QUANTUM, ImplementationDepth.SIMULATED,
			"Localized gravity stabilizer providing upward lift/fall mitigation field in radius.", List.of("gravity_stabilizer")),
		new TechSystem(36, "Antimatter Research", TechTier.TIER_8, MachineCategory.QUANTUM, ImplementationDepth.FUNCTIONAL,
			"High-risk containment cell converting extreme energy into antimatter canisters with SCRAM.", List.of("antimatter_containment")),

		// Space & Civilization (37-50)
		new TechSystem(37, "Rocket Engineering", TechTier.TIER_9, MachineCategory.SPACE, ImplementationDepth.FUNCTIONAL,
			"Craft multi-stage rocket hulls, thrusters, and navigation modules for launch assembly.", List.of("rocket_assembler", "launch_platform")),
		new TechSystem(38, "Space Exploration", TechTier.TIER_9, MachineCategory.SPACE, ImplementationDepth.FUNCTIONAL,
			"Launch from a fueled Launch Platform directly into the real Orbital Station dimension.", List.of("launch_platform", "navigation_computer")),
		new TechSystem(39, "Orbital Infrastructure", TechTier.TIER_9, MachineCategory.SPACE, ImplementationDepth.FUNCTIONAL,
			"Zero-atmosphere station hulls, solar arrays, and orbital relays inside the Orbital dimension.", List.of("orbital_hull", "space_solar_array")),
		new TechSystem(40, "Space Stations", TechTier.TIER_9, MachineCategory.SPACE, ImplementationDepth.FUNCTIONAL,
			"Persistent generated orbital platform with return dock and oxygen-safe beacon radius.", List.of("orbital_return_dock", "orbital_hull")),
		new TechSystem(41, "Planetary Engineering", TechTier.TIER_9, MachineCategory.SPACE, ImplementationDepth.SIMULATED,
			"Atmospheric dome generator providing breathable status & environmental control inside radius.", List.of("atmospheric_regulator")),
		new TechSystem(42, "Space Resource Processing", TechTier.TIER_9, MachineCategory.SPACE, ImplementationDepth.FUNCTIONAL,
			"Refines lunar regolith, asteroid ore, and helium-3 isotopes into endgame materials.", List.of("space_resource_processor")),
		new TechSystem(43, "Galactic Transportation", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.SIMULATED,
			"High-energy beacon/relay network scheduling long-range interstellar resource shipments.", List.of("galactic_relay")),
		new TechSystem(44, "Mega-Structure Engineering", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.SIMULATED,
			"Tracks multi-stage mega-structure construction goals consuming real delivered materials.", List.of("megastructure_terminal")),
		new TechSystem(45, "Dyson Sphere Research", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.SIMULATED,
			"Dyson collector relay channeling orbital solar swarm energy directly to linked power grids.", List.of("dyson_receiver")),
		new TechSystem(46, "Planetary Defense Systems", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.FUNCTIONAL,
			"Powered shield emitter projecting a protective perimeter and repelling hostile mobs.", List.of("planetary_shield")),
		new TechSystem(47, "Warp Drive Technology", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.FUNCTIONAL,
			"Charged warp gate linking player-built coordinates across Overworld and Orbital dimensions.", List.of("warp_gate")),
		new TechSystem(48, "Interstellar Logistics", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.SIMULATED,
			"Automated off-world trade/cargo dispatch producing exotic galactic resources on power cycles.", List.of("interstellar_depot")),
		new TechSystem(49, "Galactic Industrial Networks", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.SIMULATED,
			"Cross-dimension network hub reporting combined energy, storage, and factory output.", List.of("galactic_hub")),
		new TechSystem(50, "Galactic Civilization", TechTier.TIER_10, MachineCategory.GALACTIC, ImplementationDepth.SIMULATED,
			"Endgame civilization command spire unlocking Ascension milestones and mastery tracking.", List.of("civilization_core"))
	);

	public static TechSystem byNumber(int number) {
		for (TechSystem sys : ALL) {
			if (sys.number == number) {
				return sys;
			}
		}
		return ALL.getFirst();
	}
}
