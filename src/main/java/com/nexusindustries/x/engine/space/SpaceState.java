package com.nexusindustries.x.engine.space;

import java.util.List;

/**
 * Space exploration, rocket launch validation, and galactic mega-structure progress model.
 */
public class SpaceState {
	public enum Destination {
		OVERWORLD("overworld", "Overworld Surface", 0, 0),
		ORBITAL_STATION("orbital_station", "NEXUS Orbital Station", 4000, 10000);

		private final String id;
		private final String label;
		private final int requiredFuelMb;
		private final long requiredEnergyNx;

		Destination(String id, String label, int requiredFuelMb, long requiredEnergyNx) {
			this.id = id;
			this.label = label;
			this.requiredFuelMb = requiredFuelMb;
			this.requiredEnergyNx = requiredEnergyNx;
		}

		public String id() { return id; }
		public String label() { return label; }
		public int requiredFuelMb() { return requiredFuelMb; }
		public long requiredEnergyNx() { return requiredEnergyNx; }
	}

	public record LaunchCheckResult(boolean ready, String message) {}

	public static LaunchCheckResult validateLaunch(Destination dest, boolean hasRocketKit, int fuelMb, long energyNx) {
		if (dest == Destination.OVERWORLD) {
			return new LaunchCheckResult(true, "Re-entry window nominal.");
		}
		if (!hasRocketKit) {
			return new LaunchCheckResult(false, "Missing assembled Rocket Kit.");
		}
		if (fuelMb < dest.requiredFuelMb()) {
			return new LaunchCheckResult(false, "Insufficient rocket fuel: " + fuelMb + "/" + dest.requiredFuelMb() + " mB.");
		}
		if (energyNx < dest.requiredEnergyNx()) {
			return new LaunchCheckResult(false, "Insufficient launch pad charge: " + energyNx + "/" + dest.requiredEnergyNx() + " NX.");
		}
		return new LaunchCheckResult(true, "All launch systems GREEN. Ready for Orbital insertion.");
	}

	private int megastructureStage = 0; // 0 to 10
	private int materialsDelivered = 0;
	private int interstellarShipments = 0;
	private int totalLaunches = 0;

	public static final int MAX_STAGE = 10;
	public static final int MATERIALS_PER_STAGE = 16;

	public void recordLaunch() { totalLaunches++; }
	public int totalLaunches() { return totalLaunches; }

	public void recordShipment() { interstellarShipments++; }
	public int interstellarShipments() { return interstellarShipments; }

	public int megastructureStage() { return megastructureStage; }
	public int materialsDelivered() { return materialsDelivered; }

	public boolean contributeMaterials(int count) {
		if (count <= 0 || megastructureStage >= MAX_STAGE) {
			return false;
		}
		materialsDelivered += count;
		boolean leveled = false;
		while (materialsDelivered >= MATERIALS_PER_STAGE && megastructureStage < MAX_STAGE) {
			materialsDelivered -= MATERIALS_PER_STAGE;
			megastructureStage++;
			leveled = true;
		}
		return leveled;
	}

	public double dysonMultiplier() {
		return 1.0 + (megastructureStage * 0.25);
	}

	public static List<String> stageNames() {
		return List.of(
			"Stage 0: Planning",
			"Stage 1: Orbital Anchor",
			"Stage 2: Solar Spine",
			"Stage 3: Ring Segment Alpha",
			"Stage 4: Swarm Relays",
			"Stage 5: Microwave Collectors",
			"Stage 6: Ring Segment Beta",
			"Stage 7: Quantum Lattice",
			"Stage 8: Dyson Shell Partial",
			"Stage 9: Galactic Beacon",
			"Stage 10: Type-II Civilization"
		);
	}
}
