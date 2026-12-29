package com.nexusindustries.x.engine.creator;

import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.engine.electrical.ElectricalNetwork;
import com.nexusindustries.x.engine.electrical.ElectricalNode;
import com.nexusindustries.x.engine.electrical.EnergyStorage;
import com.nexusindustries.x.engine.mechanical.MechanicalNetwork;
import com.nexusindustries.x.engine.mechanical.MechanicalNode;
import java.util.*;

/**
 * Validates and deterministically simulates NEXUS Creator Engine blueprints
 * using the exact same MechanicalNetwork & ElectricalNetwork engines as live gameplay.
 */
public final class BlueprintEngine {
	private BlueprintEngine() {}

	public record ValidationIssue(Severity severity, String message) {
		public enum Severity { ERROR, WARNING, INFO }
	}

	public record SimulationReport(
		boolean valid,
		List<ValidationIssue> issues,
		double totalSuCapacity,
		double totalSuLoad,
		boolean mechanicalOverstressed,
		double averageRpm,
		long totalNxGeneration,
		long totalNxDemand,
		long netNxBalance,
		long resistiveLossNx,
		int trippedBreakers,
		double throughputScore,
		List<String> stepLogs
	) {}

	public static List<ValidationIssue> validate(CreatorBlueprint bp) {
		List<ValidationIssue> issues = new ArrayList<>();
		if (bp == null) {
			issues.add(new ValidationIssue(ValidationIssue.Severity.ERROR, "Blueprint is null."));
			return issues;
		}
		if (bp.schemaVersion() != CreatorBlueprint.SCHEMA_VERSION) {
			issues.add(new ValidationIssue(ValidationIssue.Severity.ERROR,
				"Unsupported schema version: " + bp.schemaVersion() + " (expected " + CreatorBlueprint.SCHEMA_VERSION + ")."));
		}
		if (bp.components().isEmpty()) {
			issues.add(new ValidationIssue(ValidationIssue.Severity.WARNING, "Workspace is empty. Place components from the library."));
			return issues;
		}

		Map<String, CreatorBlueprint.ComponentNode> byId = new HashMap<>();
		for (CreatorBlueprint.ComponentNode node : bp.components()) {
			byId.put(node.nodeId(), node);
			if (MachineSpec.byId(node.machineId()) == null) {
				issues.add(new ValidationIssue(ValidationIssue.Severity.ERROR,
					"Unknown machine ID in blueprint: '" + node.machineId() + "'."));
			}
		}

		for (CreatorBlueprint.Connection conn : bp.connections()) {
			CreatorBlueprint.ComponentNode a = byId.get(conn.fromNodeId());
			CreatorBlueprint.ComponentNode b = byId.get(conn.toNodeId());
			if (a == null || b == null) {
				issues.add(new ValidationIssue(ValidationIssue.Severity.ERROR,
					"Dangling connection: " + conn.fromNodeId() + " -> " + conn.toNodeId()));
				continue;
			}
			MachineSpec sa = MachineSpec.byId(a.machineId());
			MachineSpec sb = MachineSpec.byId(b.machineId());
			if (sa != null && sb != null && conn.portType() == CreatorBlueprint.PortType.FLUID) {
				if (sa.fluidCapacityMb() <= 0 || sb.fluidCapacityMb() <= 0) {
					issues.add(new ValidationIssue(ValidationIssue.Severity.WARNING,
						"Fluid link between non-fluid machines: " + sa.name() + " -> " + sb.name()));
				}
			}
		}

		// Detect completely disconnected nodes
		if (bp.components().size() > 1) {
			Set<String> connected = new HashSet<>();
			for (CreatorBlueprint.Connection c : bp.connections()) {
				connected.add(c.fromNodeId());
				connected.add(c.toNodeId());
			}
			for (CreatorBlueprint.ComponentNode node : bp.components()) {
				if (!connected.contains(node.nodeId())) {
					MachineSpec spec = MachineSpec.byId(node.machineId());
					issues.add(new ValidationIssue(ValidationIssue.Severity.WARNING,
						"Unconnected component: " + (spec != null ? spec.name() : node.machineId())));
				}
			}
		}

		return issues;
	}

	public static SimulationReport simulate(CreatorBlueprint bp, int ticks) {
		List<ValidationIssue> issues = validate(bp);
		boolean hasErrors = issues.stream().anyMatch(i -> i.severity() == ValidationIssue.Severity.ERROR);
		List<String> logs = new ArrayList<>();

		if (bp == null || bp.components().isEmpty()) {
			return new SimulationReport(false, issues, 0, 0, false, 0, 0, 0, 0, 0, 0, 0,
				List.of("Add components to start simulation."));
		}

		MechanicalNetwork mechNet = new MechanicalNetwork();
		ElectricalNetwork elecNet = new ElectricalNetwork();
		Map<String, Long> keyByNodeId = new HashMap<>();
		long nextKey = 1L;

		for (CreatorBlueprint.ComponentNode node : bp.components()) {
			MachineSpec spec = MachineSpec.byId(node.machineId());
			if (spec == null) {
				continue;
			}
			long pk = nextKey++;
			keyByNodeId.put(node.nodeId(), pk);

			// Add mechanical node
			MechanicalNode.Role mRole = mapMechRole(spec);
			if (mRole != null) {
				int teeth = spec.id().equals("small_gear") ? 16 : spec.id().equals("large_gear") ? 32 : 0;
				double baseRpm = spec.rpmRequirement() < 0 ? Math.abs(spec.rpmRequirement()) : 0;
				double capSu = spec.stressValue() < 0 ? Math.abs(spec.stressValue()) : 0;
				double loadSu = spec.stressValue() > 0 ? spec.stressValue() : 0;
				mechNet.addNode(new MechanicalNode(pk, spec.id(), mRole, teeth, baseRpm, capSu, loadSu, 0.98));
			}

			// Add electrical node
			ElectricalNode.Role eRole = mapElecRole(spec);
			if (eRole != null) {
				long gen = spec.energyPerTick() < 0 ? Math.abs(spec.energyPerTick()) : 0;
				long dem = spec.energyPerTick() > 0 ? spec.energyPerTick() : 0;
				double res = spec.id().equals("copper_cable") ? 1.5 : spec.id().equals("insulated_cable") ? 0.6 : 0.2;
				EnergyStorage buf = new EnergyStorage(spec.energyCapacity(), Math.max(100, spec.energyCapacity() / 20),
					Math.max(100, spec.energyCapacity() / 20), spec.voltageTier());
				elecNet.addNode(new ElectricalNode(pk, spec.id(), eRole, spec.voltageTier(), res,
					Math.max(1000, gen + dem), buf, gen, dem));
			}
		}

		for (CreatorBlueprint.Connection conn : bp.connections()) {
			Long a = keyByNodeId.get(conn.fromNodeId());
			Long b = keyByNodeId.get(conn.toNodeId());
			if (a == null || b == null) {
				continue;
			}
			if (conn.portType() == CreatorBlueprint.PortType.MECHANICAL) {
				MechanicalNode na = mechNet.getNode(a);
				MechanicalNode nb = mechNet.getNode(b);
				if (na != null && nb != null) {
					MechanicalNetwork.Link.LinkType lt = (na.teeth() > 0 && nb.teeth() > 0)
						? MechanicalNetwork.Link.LinkType.GEAR_MESH
						: (nb.role() == MechanicalNode.Role.GEARBOX ? MechanicalNetwork.Link.LinkType.REVERSED : MechanicalNetwork.Link.LinkType.COAXIAL);
					mechNet.connect(a, b, lt);
				}
			} else if (conn.portType() == CreatorBlueprint.PortType.ELECTRICAL) {
				elecNet.connect(a, b);
			}
		}

		mechNet.solve();
		int steps = Math.max(1, Math.min(200, ticks));
		for (int t = 0; t < steps; t++) {
			elecNet.tick();
		}

		double totalCapSu = 0, totalLoadSu = 0, rpmSum = 0;
		int mechActive = 0;
		boolean overstressed = false;
		for (MechanicalNetwork.NetworkStats s : mechNet.getStatsByNetwork().values()) {
			totalCapSu += s.totalCapacitySu();
			totalLoadSu += s.totalStressSu();
			overstressed |= s.overstressed();
			if (s.averageRpm() > 0) {
				rpmSum += s.averageRpm();
				mechActive++;
			}
		}
		double avgRpm = mechActive > 0 ? rpmSum / mechActive : 0.0;

		long genNx = 0, demNx = 0, lossNx = 0;
		int tripped = 0;
		for (ElectricalNetwork.GridStats g : elecNet.getStatsByNetwork().values()) {
			genNx += g.generatedNx();
			demNx += g.demandedNx();
			lossNx += g.resistiveLossNx();
			tripped += g.trippedNodes();
		}

		if (overstressed) {
			issues.add(new ValidationIssue(ValidationIssue.Severity.ERROR,
				"Mechanical overstress detected (" + Math.round(totalLoadSu) + "/" + Math.round(totalCapSu) + " SU). Add a Motor or Flywheel."));
		}
		if (tripped > 0) {
			issues.add(new ValidationIssue(ValidationIssue.Severity.ERROR,
				"Electrical breaker tripped (" + tripped + "). Insert a Transformer to match voltage tiers."));
		}
		if (demNx > genNx && genNx > 0) {
			issues.add(new ValidationIssue(ValidationIssue.Severity.WARNING,
				"Power deficit: consuming " + demNx + " NX/t but generating " + genNx + " NX/t."));
		}

		long itemLinks = bp.connections().stream().filter(c -> c.portType() == CreatorBlueprint.PortType.ITEM).count();
		double throughput = hasErrors || overstressed ? 0.0 : Math.min(100.0,
			(avgRpm * 0.6) + (genNx >= demNx ? 25.0 : 5.0) + (itemLinks * 8.0));

		logs.add("Simulated " + steps + " ticks across " + bp.components().size() + " components.");
		logs.add("Mechanical: " + Math.round(avgRpm) + " avg RPM, " + Math.round(totalLoadSu) + "/" + Math.round(totalCapSu) + " SU"
			+ (overstressed ? " [OVERSTRESSED]" : " [OK]"));
		logs.add("Electrical: " + genNx + " gen / " + demNx + " load NX/t (loss " + lossNx + " NX/t)"
			+ (tripped > 0 ? " [BREAKER TRIPPED]" : " [OK]"));
		logs.add("Throughput score: " + Math.round(throughput) + "%");

		return new SimulationReport(
			!hasErrors && !overstressed && tripped == 0,
			issues, totalCapSu, totalLoadSu, overstressed, Math.round(avgRpm * 10.0) / 10.0,
			genNx, demNx, genNx - demNx, lossNx, tripped, Math.round(throughput * 10.0) / 10.0, logs
		);
	}

	private static MechanicalNode.Role mapMechRole(MachineSpec spec) {
		if (spec.id().equals("mechanical_shaft") || spec.id().equals("bearing")) return MechanicalNode.Role.SHAFT;
		if (spec.id().equals("small_gear")) return MechanicalNode.Role.GEAR_SMALL;
		if (spec.id().equals("large_gear")) return MechanicalNode.Role.GEAR_LARGE;
		if (spec.id().equals("gearbox")) return MechanicalNode.Role.GEARBOX;
		if (spec.id().equals("large_gearbox")) return MechanicalNode.Role.LARGE_GEARBOX;
		if (spec.id().equals("clutch")) return MechanicalNode.Role.CLUTCH;
		if (spec.id().equals("flywheel")) return MechanicalNode.Role.FLYWHEEL;
		if (spec.id().equals("mechanical_controller")) return MechanicalNode.Role.CONTROLLER;
		if (spec.rpmRequirement() < 0) return MechanicalNode.Role.SOURCE;
		if (spec.rpmRequirement() > 0) return MechanicalNode.Role.CONSUMER;
		return null;
	}

	private static ElectricalNode.Role mapElecRole(MachineSpec spec) {
		if (spec.id().contains("cable")) return ElectricalNode.Role.CABLE;
		if (spec.id().equals("power_connector")) return ElectricalNode.Role.CONNECTOR;
		if (spec.id().equals("transformer")) return ElectricalNode.Role.TRANSFORMER;
		if (spec.id().equals("circuit_breaker")) return ElectricalNode.Role.BREAKER;
		if (spec.id().contains("battery") || spec.id().equals("energy_storage_facility")) return ElectricalNode.Role.BATTERY;
		if (spec.id().equals("capacitor")) return ElectricalNode.Role.CAPACITOR;
		if (spec.id().equals("energy_monitor")) return ElectricalNode.Role.MONITOR;
		if (spec.energyPerTick() < 0) return ElectricalNode.Role.GENERATOR;
		if (spec.energyPerTick() > 0) return ElectricalNode.Role.CONSUMER;
		return null;
	}
}
