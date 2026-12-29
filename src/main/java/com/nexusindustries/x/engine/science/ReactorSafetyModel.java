package com.nexusindustries.x.engine.science;

/**
 * Thermal safety, cooling, and auto-SCRAM model for nuclear, fusion, and antimatter reactors.
 */
public class ReactorSafetyModel {
	public enum ReactorMode {
		OFFLINE,
		STARTING,
		ACTIVE,
		SCRAM_SHUTDOWN,
		COOLING_DOWN
	}

	private final double ambientTempK;
	private final double optimalTempK;
	private final double scramTempK;
	private final double criticalTempK;
	private final double heatPerActiveTick;
	private final double baseCoolingPerTick;

	private double temperatureK;
	private double stability = 1.0; // 0.0 - 1.0
	private ReactorMode mode = ReactorMode.OFFLINE;
	private int scramCount = 0;
	private String safetyAlert = "Nominal";

	public ReactorSafetyModel(double ambientTempK, double optimalTempK, double scramTempK,
							  double criticalTempK, double heatPerActiveTick, double baseCoolingPerTick) {
		this.ambientTempK = ambientTempK;
		this.optimalTempK = optimalTempK;
		this.scramTempK = scramTempK;
		this.criticalTempK = criticalTempK;
		this.heatPerActiveTick = heatPerActiveTick;
		this.baseCoolingPerTick = baseCoolingPerTick;
		this.temperatureK = ambientTempK;
	}

	public static ReactorSafetyModel nuclear() {
		return new ReactorSafetyModel(293, 680, 1050, 1300, 14.0, 4.5);
	}

	public static ReactorSafetyModel fusion() {
		return new ReactorSafetyModel(293, 1800, 2600, 3200, 28.0, 8.0);
	}

	public static ReactorSafetyModel antimatter() {
		return new ReactorSafetyModel(293, 1200, 1900, 2300, 22.0, 6.0);
	}

	public void requestStart() {
		if (mode == ReactorMode.OFFLINE && temperatureK < scramTempK * 0.85) {
			mode = ReactorMode.ACTIVE;
			safetyAlert = "Reactor active";
		} else if (mode == ReactorMode.SCRAM_SHUTDOWN || mode == ReactorMode.COOLING_DOWN) {
			safetyAlert = "Cooling required before restart";
		}
	}

	public void triggerManualScram(String reason) {
		if (mode != ReactorMode.SCRAM_SHUTDOWN) {
			mode = ReactorMode.SCRAM_SHUTDOWN;
			scramCount++;
			safetyAlert = "SCRAM: " + (reason == null ? "Manual emergency shutdown" : reason);
		}
	}

	/**
	 * Advances thermal simulation by one step.
	 * @param coolantRatio 0.0 (no coolant) to 1.0 (full cooling loop)
	 * @param hasFuel whether valid fuel/catalyst is present
	 * @return effective power output multiplier (0.0 to 1.0)
	 */
	public double tick(double coolantRatio, boolean hasFuel) {
		double clampedCoolant = Math.max(0.0, Math.min(1.0, coolantRatio));
		double cooling = baseCoolingPerTick * (0.35 + 1.65 * clampedCoolant);

		if (mode == ReactorMode.ACTIVE) {
			if (!hasFuel) {
				mode = ReactorMode.OFFLINE;
				safetyAlert = "Fuel depleted — standby";
			} else {
				temperatureK += heatPerActiveTick - cooling;
			}
		} else {
			temperatureK -= cooling;
		}

		if (temperatureK < ambientTempK) {
			temperatureK = ambientTempK;
		}

		if (mode == ReactorMode.ACTIVE && temperatureK >= scramTempK) {
			triggerManualScram("Thermal limit exceeded (" + Math.round(temperatureK) + " K)");
		}

		if (mode == ReactorMode.SCRAM_SHUTDOWN && temperatureK <= ambientTempK + 60) {
			mode = ReactorMode.OFFLINE;
			safetyAlert = "Cooldown complete — safe to restart";
		}

		// Compute plasma / containment stability
		if (temperatureK <= optimalTempK) {
			stability = 1.0;
		} else {
			double over = (temperatureK - optimalTempK) / Math.max(1.0, criticalTempK - optimalTempK);
			stability = Math.max(0.0, Math.min(1.0, 1.0 - over));
		}

		if (mode == ReactorMode.ACTIVE) {
			double tempFactor = Math.min(1.0, Math.max(0.2, (temperatureK - ambientTempK) / Math.max(1.0, optimalTempK - ambientTempK)));
			return tempFactor * (0.5 + 0.5 * stability);
		}
		return 0.0;
	}

	public double temperatureK() { return temperatureK; }
	public double optimalTempK() { return optimalTempK; }
	public double scramTempK() { return scramTempK; }
	public double stability() { return stability; }
	public ReactorMode mode() { return mode; }
	public int scramCount() { return scramCount; }
	public String safetyAlert() { return safetyAlert; }
	public void setTemperatureK(double tempK) { this.temperatureK = Math.max(ambientTempK, tempK); }
}
