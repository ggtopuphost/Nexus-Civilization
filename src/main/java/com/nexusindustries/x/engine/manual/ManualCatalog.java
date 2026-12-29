package com.nexusindustries.x.engine.manual;

import com.nexusindustries.x.core.MachineCategory;
import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.core.TechSystem;
import com.nexusindustries.x.core.TechTier;
import java.util.*;

/**
 * Single source of truth for the NEXUS Field Manual:
 * - All 21 required Guidebook Sections
 * - Auto-generated page for EVERY functional MachineSpec (82 machines!)
 * - Step-by-step Interactive Tutorials with Ponder visual scene keys
 * - Full-text search across machines, items, sections, tutorials, and FAQ
 */
public final class ManualCatalog {
	public record GuideSection(
		String id,
		int order,
		String title,
		String subtitle,
		String body,
		List<String> highlights,
		String ponderSceneId
	) {}

	public record TutorialStep(
		String title,
		String instruction,
		String requiredItem,
		String tip,
		String ponderMode // rotation | power | item | fluid | logic | robot | reactor | space | blueprint
	) {}

	public record Tutorial(
		String id,
		String title,
		TechTier tier,
		String summary,
		List<TutorialStep> steps
	) {}

	public record PonderFrame(
		String label,
		String detail,
		String mode, // rotation | power | item | fluid | logic | robot | reactor | space | blueprint
		List<String> nodes,
		int accentColor
	) {}

	public static final List<GuideSection> SECTIONS = List.of(
		new GuideSection("welcome", 1, "Welcome to NEXUS", "BUILD. AUTOMATE. INNOVATE. TRANSCEND.",
			"NEXUS INDUSTRIES X is a complete industrial engineering and futuristic civilization progression mod. Start as a field engineer turning iron and steel into rotating factories, scale up to electrical grids, smart automation, safe digital logic, robotic fleets, nuclear and fusion reactors, quantum synthesis, and launch into the real Orbital Station dimension.",
			List.of("10 Technology Tiers from Basic Engineering to Galactic Civilization", "50 cataloged Engineering Systems", "82 functional machines with real recipes and Field Manual pages", "Safe visual NEXUS Creator Engine blueprint simulator"), "rotation"),
		new GuideSection("getting_started", 2, "Getting Started", "Your first 10 minutes in survival",
			"Open your inventory anytime and click the [NEXUS] button — or press the Field Manual keybind (default: N) — to revisit this guide. Begin by mining iron, copper, and coal, crafting Steel Ingots (iron + coal/dust), pressing Steel Plates, and assembling a Machine Casing and your first Mechanical Motor.",
			List.of("Step 1: Gather Iron, Copper, Coal, Redstone", "Step 2: Craft a Research Laboratory to earn Research Points", "Step 3: Build a Mechanical Motor + Shaft + Press/Crusher", "Step 4: Use the Engineer Wrench to toggle, tune, and inspect"), "rotation"),
		new GuideSection("basic_resources", 3, "Basic Resources", "Ores, ingots, plates, dusts, and alloys",
			"Early industry runs on iron, copper, coal, and steel. Mid-game factories introduce Bronze, Titanium, Uranium, Carbon Composite, and Superconductors. Late-game orbital harvesting produces Lunar Regolith, Asteroid Ore, and Helium-3 Pellets. Use an Industrial Crusher to double raw ore yield into dusts.",
			List.of("Steel = Iron + Coal/Coal Dust (Mixer or Crafting)", "Bronze = Copper + Iron (Mixer or Crafting)", "Plates = Ingots stamped in Mechanical Press", "Dusts = Raw Ores doubled in Industrial Crusher"), "item"),
		new GuideSection("mechanical", 4, "Mechanical Engineering", "RPM, torque, gear ratios, and stress capacity",
			"Every rotational network solves connected shafts, gearboxes, gears, flywheels, clutches, and machines. Meshing a Small Gear (16T) into a Large Gear (32T) halves RPM and doubles torque while reversing direction. Total Stress Units (SU) demanded must stay within Motor + Flywheel SU capacity or the network stalls safely.",
			List.of("Mechanical Motor outputs 32 RPM and 256 SU", "Electric Motor outputs 64 RPM and 512 SU", "Flywheel adds +128 SU surge headroom", "Clutch isolates branches; Controller caps RPM"), "rotation"),
		new GuideSection("electrical", 5, "Electrical Engineering", "Voltage tiers, cables, loss, and breaker safety",
			"NEXUS Energy (NX/t) flows through connected Copper, Insulated, and Advanced Cables. Six voltage tiers exist: LV (32V), MV (128V), HV (512V), EV (2048V), IV (8192V), and QUANTUM (32768V). Always place a Transformer between mismatched voltage tiers and a Circuit Breaker upstream of sensitive wings.",
			List.of("Higher voltage drastically reduces resistive line loss", "Batteries buffer surplus generation for peak demand", "Capacitors absorb rapid startup surges", "Energy Monitor prints live grid telemetry"), "power"),
		new GuideSection("industrial", 6, "Industrial Machinery", "Crushing, pressing, mixing, smelting, assembling",
			"Process raw inputs through kinetic and powered machines: Mechanical Press forms plates, Industrial Crusher doubles ores into dusts, Industrial Mixer blends alloys, Mechanical Furnace smelts with pure rotation, and Industrial Assembler crafts multi-input circuits and chassis.",
			List.of("Right-click a machine with an item to insert it", "Right-click with empty hand (or Shift-click) to collect output", "Pair Crusher → Furnace for 2x metal efficiency", "Use Engineer Wrench to inspect live status"), "item"),
		new GuideSection("item_transport", 7, "Item Transportation", "Conveyors, vertical elevators, and sorters",
			"Mechanical Conveyors push item stacks forward into adjacent containers and machines when spinning at ≥8 RPM. Mechanical Elevators lift stacks vertically to overhead floors at ≥16 RPM. Combine with Item Sorters and Filters to split processing lines cleanly.",
			List.of("Conveyor pushes along its facing direction", "Elevator moves items strictly upward", "Connect lines cleanly into Storage Terminals", "Backpressure pauses movement without deleting items"), "item"),
		new GuideSection("fluids", 8, "Fluid Systems", "Pumps, pipes, tanks, and thermal coolants",
			"Fluid networks transport Water, Steam, Thermal Coolant, Crude Oil, Rocket Fuel, Hydrogen, Deuterium, Liquid Plasma, Antimatter Slurry, and Quantum Condensate in validated millibuckets (mB). Always keep a coolant tank attached to Reactors and Fuel loaded in Launch Platforms.",
			List.of("Fluid Tank holds 16,000 mB (16 buckets)", "Mechanical Pump draws water or pressurizes coolant", "Fluid Pipes equalize connected tanks automatically", "Fuel Canister adds 2,000 mB Fuel + 5,000 NX directly"), "fluid"),
		new GuideSection("automation", 9, "Automation", "Filters, storage terminals, and production scheduling",
			"Combine Industrial Assemblers, Item Sorters, Item Filters, Storage Terminals, and Factory Controllers into continuous production lines. Factory Controllers coordinate queued jobs safely without duplication exploits.",
			List.of("Whitelist/blacklist modes keep machine inputs pure", "Storage Terminal aggregates 9 indexed slots", "Factory Controller schedules multi-stage batches", "Upgrade to Autonomous Factory Controller in Tier 6"), "item"),
		new GuideSection("computing", 10, "Computer Engineering", "Safe digital logic, sensors, routers, and panels",
			"Automate factory decisions with Industrial Computers, Advanced Computers, Digital Terminals, Logic Gates (AND/OR/NOT/NAND/NOR/XOR/SR-LATCH/TIMER/COMPARATOR), Sensors, Programmable Controllers, Network Routers, Data Storage, Digital Displays, and Control Panels. All automation rules are declarative and strictly validated — zero arbitrary code execution.",
			List.of("Right-click Logic Gate with Wrench to cycle gate mode", "Network Routers share channel telemetry factory-wide", "Programmable Controllers evaluate safe IF/THEN rules", "Zero untrusted script or shell execution"), "logic"),
		new GuideSection("robotics", 11, "Robotics", "Arms, mining robots, haulers, and drones",
			"Deploy Robotic Arms between adjacent containers for rapid pick-and-place automation. Mining Robots excavate real blocks in front of them into internal storage. Transport Robots and Industrial Drones execute energy-consuming logistics cycles backed by Robot Charging Stations.",
			List.of("Robotic Arm transfers 1 item/cycle between opposite faces", "Mining Robot safely breaks mineable blocks ahead", "Robot Charging Station tops up adjacent robots", "Robot Controller coordinates fleet directives"), "robot"),
		new GuideSection("ai", 12, "Artificial Intelligence", "AI Core and autonomous factory supervision",
			"The AI Core is a deterministic, safe heuristic controller monitoring factory power reserves, reactor thermal limits, and robotic charge levels. Paired with an Autonomous Factory Controller, it balances production queues and warns before brownouts or stalls occur.",
			List.of("Safe heuristic logic only — no external code", "Prevents accidental energy depletion", "Coordinates Tier 6–10 manufacturing lines", "Boosts endgame automation throughput"), "robot"),
		new GuideSection("advanced_energy", 13, "Advanced Energy", "Nuclear, Fusion, cooling loops, and SCRAM safety",
			"Step beyond coal generators into High-Energy Fission Generators (1,200 NX/t) and Magnetic Fusion Reactors (6,400 NX/t). Both model real temperature, cooling ratio, stability, and automatic SCRAM shutdowns when temperature crosses safety limits. Always install a Reactor Cooling System adjacent to every core.",
			List.of("Nuclear SCRAM limit: 1,050 K", "Fusion SCRAM limit: 2,600 K", "Antimatter Containment SCRAM limit: 1,900 K", "Adjacent Reactor Cooling System adds +45% active cooling"), "reactor"),
		new GuideSection("research", 14, "Research and Development", "Unlocking all 10 technology tiers",
			"Insert materials, ores, circuits, data cores, or space samples into a Research Laboratory, Scientific Analyzer (2x bonus), or Advanced Research Computer (4x bonus) to earn Research Points (RP). Spend RP inside the Field Manual's Research tab to unlock Tiers 1–10.",
			List.of("Basic iron/copper: +4 RP | Circuits: +18–30 RP", "Titanium/Uranium: +30–45 RP | Quantum: +110 RP", "Scientific Analyzer doubles RP earned", "Advanced Research Computer quadruples RP earned"), "power"),
		new GuideSection("materials", 15, "Advanced Materials", "Titanium, composites, superconductors, and nano-circuits",
			"Late-game progression requires synthesizing Titanium Ingots, Carbon Composites, Superconductors, Nano-Circuits, and Quantum Chips inside the Advanced Material Processor and Nanotech Fabricator.",
			List.of("Titanium Ore glows subtly and spawns underground", "Carbon Composite = Steel + Coal Dust", "Superconductor = Titanium + Carbon Composite", "Nano-Circuits feed Quantum & Space engineering"), "item"),
		new GuideSection("quantum", 16, "Quantum Engineering", "Nanofab, matter synthesis, gravity, and antimatter",
			"Quantum Processors accelerate late-game breakthroughs. Matter Fabricators condense massive NX reserves into Titanium, Uranium, Superconductors, and Quantum Chips. Gravity Stabilizers project anti-fall fields within 16 blocks. Antimatter Containment traps volatile antimatter safely with active thermal SCRAM.",
			List.of("Gravity Stabilizer grants Slow Falling in 16-block radius", "Matter Fabricator runs directly off Fusion/Dyson grids", "Antimatter Cells power Warp Gates and Civilization Core", "Cryo-cooling stabilizes quantum coherence"), "reactor"),
		new GuideSection("space", 17, "Space Engineering", "Rocket assembly and real Orbital Station dimension",
			"Construct Rocket Hulls, Thruster Modules, and a Navigation Computer, assemble a Rocket Kit, install it onto a fueled Launch Platform (Fuel Canister), and right-click to launch directly into the real NEXUS Orbital Station dimension! The station auto-generates an Orbital Hull deck, Return Dock, twin Space Solar Arrays (2x output in Orbit!), and an Atmospheric Regulator.",
			List.of("Launch Platform teleports players to nexusindustries:orbital_station", "Space Solar Array outputs 960 NX/t in Orbit (double!)", "Atmospheric Regulator sustains breathable life-support", "Orbital Return Dock safely returns players to Overworld"), "space"),
		new GuideSection("galactic", 18, "Galactic Civilization", "Mega-Structures, Dyson swarms, shields, and warp",
			"Reach Type-II civilization scale with Mega-Structure Terminals (Stages 0–10), Dyson Receivers scaling with stage progress, Planetary Shields repelling hostile mobs within 24 blocks, Warp Gates enabling instant Overworld ↔ Orbit jumps, Interstellar Depots, Galactic Hubs, and the apex Civilization Core.",
			List.of("Planetary Shield actively pushes hostile mobs away", "Warp Gate links Overworld & Orbit instantaneously", "Each Mega-Structure stage boosts Dyson power by +25%", "Civilization Core tracks complete mod mastery"), "space"),
		new GuideSection("creator_engine", 19, "Creator Engine", "Visual machine blueprint design and simulation",
			"Open the NEXUS Creator Engine from the Field Manual, the Creator Tablet item, or its button. Place real NEXUS machines onto the 12x8 workspace, wire Mechanical, Electrical, Item, Fluid, or Data connections, validate topology, run deterministic multi-tick physics simulation, and save/load/export safe JSON blueprints.",
			List.of("Powered by the real MechanicalNetwork & ElectricalNetwork solvers", "Flags overstress, breaker trips, and disconnected nodes", "Includes starter Mechanical Crusher & Power Microgrid presets", "Strict JSON schema validation — zero arbitrary code execution"), "blueprint"),
		new GuideSection("troubleshooting", 20, "Troubleshooting", "Fast diagnosis for common factory problems",
			"Almost every stalled machine comes down to one of five causes: insufficient RPM, overstressed SU capacity, disconnected/underpowered NX cables, voltage mismatch tripping a Circuit Breaker, or full output slots. Right-click any block with the Diagnostic Scanner or Engineer Wrench to see the exact status line.",
			List.of("OVERSTRESSED → Add another Motor, Flywheel, or disengage a Clutch", "TRIPPED → Insert a Transformer, then Wrench-reset the Breaker", "Low NX → Check fuel slot, cable continuity, or battery reserve", "No output → Verify recipe input and empty output slots"), "power"),
		new GuideSection("faq", 21, "FAQ", "Frequently asked engineering questions",
			"Q: How do I reopen this manual? A: Open your inventory and click [NEXUS], press N, or right-click the NEXUS Field Manual item. Q: Are all 50 technology systems real? A: Yes, every system is cataloged honestly with functional gameplay; galactic mega-structures, orbital shipments, and gravity/atmosphere fields are explicitly marked as System Simulations where appropriate. Q: Is multiplayer safe? A: Yes — all machine ticks, inventories, launches, and blueprints are server-authoritative and validated.",
			List.of("Default Manual Keybind: N (rebindable in Controls)", "All blueprints use safe declarative JSON", "Works in Survival, Creative, Singleplayer, and Multiplayer", "Full documentation bundled in docs/ and in-game"), "blueprint")
	);

	public static final List<Tutorial> TUTORIALS = List.of(
		new Tutorial("getting_started", "First Mechanical Factory", TechTier.TIER_2,
			"Build your very first working rotational ore-processing line from scratch.", List.of(
			new TutorialStep("Gather Starter Materials", "Mine Iron Ore, Copper Ore, and Coal. Smelt Iron and Copper ingots.", "minecraft:iron_ingot", "You need at least 16 iron, 8 copper, and 8 coal.", "rotation"),
			new TutorialStep("Craft Steel & Shafts", "Combine Iron and Coal into Steel Ingots, then craft Mechanical Shafts.", "nexusindustries:mechanical_shaft", "Shafts carry rotation straight across your factory floor.", "rotation"),
			new TutorialStep("Add a Gearbox", "Craft a Gearbox to redirect or reverse shaft rotation around corners.", "nexusindustries:gearbox", "Use Small + Large Gears to change speed/torque 2:1.", "rotation"),
			new TutorialStep("Build a Mechanical Motor", "Craft and place a Mechanical Motor as your rotational source (32 RPM, 256 SU).", "nexusindustries:mechanical_motor", "Place shafts directly aligned against the Motor face.", "rotation"),
			new TutorialStep("Connect Components", "Link Motor → Shaft → Gearbox → Industrial Crusher in a continuous chain.", "nexusindustries:industrial_crusher", "Check RPM using the Engineer Wrench!", "rotation"),
			new TutorialStep("Insert Raw Ore", "Right-click the Industrial Crusher while holding Raw Iron or Raw Copper.", "minecraft:raw_iron", "Each raw ore yields 2x refined metal dust!", "item"),
			new TutorialStep("Collect Dust Output", "Wait 2 seconds and right-click with an empty hand (or route via Conveyor) to collect.", "nexusindustries:iron_dust", "Chain a Mechanical Furnace after the Crusher for automated smelting.", "item")
		)),
		new Tutorial("electrical_basics", "Tier 3 Electrical Microgrid", TechTier.TIER_3,
			"Generate, store, transform, and protect NEXUS Energy (NX/t) networks.", List.of(
			new TutorialStep("Craft Copper Cables", "Craft Copper Cable segments to link generators, batteries, and machines.", "nexusindustries:copper_cable", "Upgrade to Insulated Cable later to cut line loss.", "power"),
			new TutorialStep("Place an Electric Generator", "Place an Electric Generator and insert Coal or Charcoal into its fuel slot.", "nexusindustries:electric_generator", "Outputs steady +80 NX/t into connected cables.", "power"),
			new TutorialStep("Buffer With a Battery", "Connect a Battery inline to store surplus energy (50,000 NX).", "nexusindustries:battery", "Prevents brownouts when multiple machines start together.", "power"),
			new TutorialStep("Add Transformer & Breaker", "Place a Transformer when mixing LV/MV/HV, plus a Circuit Breaker for protection.", "nexusindustries:circuit_breaker", "If tripped, fix voltage mismatch then Wrench-reset.", "power"),
			new TutorialStep("Inspect With Monitor", "Use an Energy Monitor or Diagnostic Scanner to verify generation vs demand.", "nexusindustries:energy_monitor", "Healthy grids show positive net NX and zero trips.", "power")
		)),
		new Tutorial("automation_basics", "Conveyor & Fluid Automation", TechTier.TIER_4,
			"Move items and fluids hands-free between processing stages.", List.of(
			new TutorialStep("Place Conveyors", "Chain Mechanical Conveyors from your machine toward a Storage Terminal.", "nexusindustries:mechanical_conveyor", "Conveyors push items along their facing direction.", "item"),
			new TutorialStep("Add Sorters & Filters", "Place an Item Filter to allow only intended materials into each line.", "nexusindustries:item_filter", "Prevents clogged inputs on multi-step factories.", "item"),
			new TutorialStep("Install Fluid Loop", "Connect a Mechanical Pump → Fluid Pipe → Fluid Tank near water or reactors.", "nexusindustries:fluid_tank", "Tanks store up to 16,000 mB (16 buckets).", "fluid"),
			new TutorialStep("Coordinate With Controller", "Place a Factory Controller to oversee scheduled batch production.", "nexusindustries:factory_controller", "Upgrade to AI-driven autonomy in Tier 6.", "logic")
		)),
		new Tutorial("robotics_tutorial", "Robotics & Safe Computing", TechTier.TIER_6,
			"Deploy Robotic Arms, Mining Robots, and safe declarative logic.", List.of(
			new TutorialStep("Configure a Logic Gate", "Place a Logic Gate and Wrench-click to cycle AND/OR/NOT/XOR/TIMER.", "nexusindustries:logic_gate", "Zero arbitrary scripts — 100% safe industrial logic.", "logic"),
			new TutorialStep("Place a Robotic Arm", "Put a Robotic Arm between two chests or machines and power it.", "nexusindustries:robotic_arm", "Moves 1 stack item per cycle from back to front.", "robot"),
			new TutorialStep("Charge Your Fleet", "Place a Robot Charging Station beside Mining Robots or Drones.", "nexusindustries:robot_charging_station", "Low-power robots pause automatically until recharged.", "robot")
		)),
		new Tutorial("space_tutorial", "Launch to Orbital Station", TechTier.TIER_9,
			"Build a rocket, fuel the Launch Platform, and enter the real Orbital dimension.", List.of(
			new TutorialStep("Assemble a Rocket Kit", "Combine Rocket Hull, Thruster Module, and Navigation Computer.", "nexusindustries:rocket_kit", "Keep an extra Fuel Canister for ignition!", "space"),
			new TutorialStep("Place Launch Platform", "Set up a Launch Platform outdoors and insert your Rocket Kit.", "nexusindustries:launch_platform", "Right-click with Fuel Canister to add 2,000 mB fuel.", "space"),
			new TutorialStep("Liftoff!", "Right-click the fueled Launch Platform with an empty hand to ascend to Orbit.", "nexusindustries:orbital_return_dock", "Right-click the Orbital Return Dock anytime to descend safely.", "space")
		)),
		new Tutorial("creator_tutorial", "NEXUS Creator Engine", TechTier.TIER_5,
			"Design, validate, simulate, and export factory blueprints before building.", List.of(
			new TutorialStep("Open Creator Engine", "Click [Creator Engine] in the Field Manual or use the Creator Tablet.", "nexusindustries:creator_tablet", "Works anywhere without consuming survival blocks.", "blueprint"),
			new TutorialStep("Place & Wire Nodes", "Select machines from the palette, click the grid to place, and link ports.", "nexusindustries:mechanical_shaft", "Supports Mechanical, Electrical, Item, Fluid, and Data ports.", "blueprint"),
			new TutorialStep("Simulate & Save", "Run Simulation to check RPM, SU, NX/t, loss, and breaker trips, then export JSON.", "nexusindustries:data_storage", "Safe declarative blueprint format with schema checking.", "blueprint")
		))
	);

	public static final Map<String, List<PonderFrame>> PONDER_SCENES = Map.of(
		"rotation", List.of(
			new PonderFrame("Rotational Power Chain", "Mechanical Motor generates 32 RPM / 256 SU along coaxial shafts.", "rotation",
				List.of("Motor", "Shaft", "Gearbox", "Crusher"), 0xFFF59E0B),
			new PonderFrame("2:1 Gear Ratio", "Small Gear (16T) driving Large Gear (32T) halves RPM & doubles torque.", "rotation",
				List.of("Small 16T", "Large 32T", "High Torque", "Flywheel"), 0xFFD97706)
		),
		"power", List.of(
			new PonderFrame("Power Grid Flow", "Generator feeds Copper/Insulated Cables into Battery & Consumers.", "power",
				List.of("Generator", "Cable", "Battery", "Motor"), 0xFF38BDF8),
			new PonderFrame("Voltage Safety", "Step down HV → LV with a Transformer; Breaker guards against trips.", "power",
				List.of("HV Source", "Transformer", "Breaker", "LV Line"), 0xFF0EA5E9)
		),
		"item", List.of(
			new PonderFrame("Ore Doubling Line", "Raw Ore → Crusher (2x Dust) → Furnace → Conveyor → Storage.", "item",
				List.of("Raw Ore", "Crusher", "Furnace", "Storage"), 0xFF10B981)
		),
		"fluid", List.of(
			new PonderFrame("Pressurized Cooling Loop", "Pump draws water/coolant through Pipes into Tank & Reactor.", "fluid",
				List.of("Pump", "Pipe", "16kB Tank", "Reactor"), 0xFF06B6D4)
		),
		"logic", List.of(
			new PonderFrame("Safe Automation Loop", "Sensor reads metric → Logic Gate → Controller → Machine Relay.", "logic",
				List.of("Sensor", "Logic Gate", "Controller", "Relay"), 0xFF818CF8)
		),
		"robot", List.of(
			new PonderFrame("Autonomous Robotics Cell", "Charger powers Mining Robot & Robotic Arm transferring into storage.", "robot",
				List.of("Charger", "Miner", "Arm", "Chest"), 0xFFEC4899)
		),
		"reactor", List.of(
			new PonderFrame("Thermal Safety & SCRAM", "Keep coolant ≥50% to stabilize core below critical SCRAM limit.", "reactor",
				List.of("Fuel Rod", "Core", "Coolant", "SCRAM"), 0xFFF43F5E)
		),
		"space", List.of(
			new PonderFrame("Orbital Insertion", "Fueled Launch Platform ascends to Orbital Station (Return Dock included).", "space",
				List.of("Rocket Kit", "Launch Pad", "Orbit", "Solar x2"), 0xFF22D3EE)
		),
		"blueprint", List.of(
			new PonderFrame("Creator Engine Workflow", "Place Components → Wire Ports → Validate → Simulate → Export JSON.", "blueprint",
				List.of("Palette", "Wire", "Simulate", "JSON"), 0xFFA855F7)
		)
	);

	private ManualCatalog() {}

	public static List<MachineSpec> searchMachines(String query, MachineCategory categoryFilter) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		List<MachineSpec> result = new ArrayList<>();
		for (MachineSpec spec : MachineSpec.ALL) {
			if (categoryFilter != null && spec.category() != categoryFilter) {
				continue;
			}
			if (q.isEmpty()
				|| spec.name().toLowerCase(Locale.ROOT).contains(q)
				|| spec.id().toLowerCase(Locale.ROOT).contains(q)
				|| spec.description().toLowerCase(Locale.ROOT).contains(q)
				|| spec.category().title().toLowerCase(Locale.ROOT).contains(q)
				|| spec.tier().title().toLowerCase(Locale.ROOT).contains(q)) {
				result.add(spec);
			}
		}
		return result;
	}

	public static List<GuideSection> searchSections(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		if (q.isEmpty()) {
			return SECTIONS;
		}
		List<GuideSection> out = new ArrayList<>();
		for (GuideSection s : SECTIONS) {
			if (s.title().toLowerCase(Locale.ROOT).contains(q)
				|| s.subtitle().toLowerCase(Locale.ROOT).contains(q)
				|| s.body().toLowerCase(Locale.ROOT).contains(q)) {
				out.add(s);
			}
		}
		return out;
	}

	public static List<Tutorial> searchTutorials(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		if (q.isEmpty()) {
			return TUTORIALS;
		}
		List<Tutorial> out = new ArrayList<>();
		for (Tutorial t : TUTORIALS) {
			if (t.title().toLowerCase(Locale.ROOT).contains(q)
				|| t.summary().toLowerCase(Locale.ROOT).contains(q)) {
				out.add(t);
			}
		}
		return out;
	}

	public static int totalGuidePages() {
		return SECTIONS.size() + MachineSpec.ALL.size() + TUTORIALS.size() + TechSystem.ALL.size();
	}

	public static List<PonderFrame> ponderForMachine(MachineSpec spec) {
		if (spec == null) return PONDER_SCENES.get("rotation");
		return switch (spec.machineType()) {
			case "mechanical" -> PONDER_SCENES.get("rotation");
			case "electrical" -> PONDER_SCENES.get("power");
			case "logistics" -> spec.fluidCapacityMb() > 0 ? PONDER_SCENES.get("fluid") : PONDER_SCENES.get("item");
			case "industrial" -> PONDER_SCENES.get("item");
			case "computer" -> PONDER_SCENES.get("logic");
			case "robot" -> PONDER_SCENES.get("robot");
			case "reactor", "science", "quantum" -> PONDER_SCENES.get("reactor");
			case "space", "galactic" -> PONDER_SCENES.get("space");
			default -> PONDER_SCENES.get("rotation");
		};
	}
}
