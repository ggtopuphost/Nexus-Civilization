package com.nexusindustries.x.engine.mechanical;

import java.util.Objects;

/**
 * Pure simulation model for a single node in a rotational mechanical network.
 */
public class MechanicalNode {
	public enum Role {
		SOURCE,          // Mechanical motor / hand crank / steam-mechanical generator drive
		SHAFT,           // Transmits rotation coaxially
		GEAR_SMALL,      // 16 teeth, meshes orthogonally or changes axis
		GEAR_LARGE,      // 32 teeth, 2:1 ratio with small gear
		GEARBOX,         // Reverses or redirects rotation
		LARGE_GEARBOX,   // 6-way heavy gearbox
		CLUTCH,          // Breaks/joins network when toggled
		FLYWHEEL,        // Buffers kinetic momentum against brief stress spikes
		BEARING,         // Structural rotational bearing
		CONSUMER,        // Press, crusher, mixer, drill, saw, furnace, pump, conveyor, elevator
		GENERATOR,       // Converts mechanical rotation to electricity
		CONTROLLER       // Regulates speed/torque limits and overload cutoff
	}

	private final long posKey;
	private final String machineId;
	private final Role role;
	private final int teeth;
	private final double baseRpm;          // For SOURCE nodes
	private final double stressCapacity;   // SU provided (for SOURCE/FLYWHEEL)
	private final double stressImpact;     // SU consumed per 1 RPM (scaled)
	private final double efficiency;       // 0.0 - 1.0 transmission efficiency
	private boolean enabled = true;
	private boolean reversed = false;

	// Solved network outputs
	private double rpm = 0.0;
	private double torque = 0.0;
	private double stressLoad = 0.0;
	private int direction = 1; // +1 or -1
	private boolean overstressed = false;
	private int networkId = -1;

	public MechanicalNode(long posKey, String machineId, Role role, int teeth,
						  double baseRpm, double stressCapacity, double stressImpact, double efficiency) {
		this.posKey = posKey;
		this.machineId = Objects.requireNonNull(machineId);
		this.role = Objects.requireNonNull(role);
		this.teeth = Math.max(0, teeth);
		this.baseRpm = baseRpm;
		this.stressCapacity = Math.max(0.0, stressCapacity);
		this.stressImpact = Math.max(0.0, stressImpact);
		this.efficiency = Math.max(0.1, Math.min(1.0, efficiency));
	}

	public long posKey() { return posKey; }
	public String machineId() { return machineId; }
	public Role role() { return role; }
	public int teeth() { return teeth; }
	public double baseRpm() { return baseRpm; }
	public double stressCapacity() { return stressCapacity; }
	public double stressImpact() { return stressImpact; }
	public double efficiency() { return efficiency; }

	public boolean isEnabled() { return enabled; }
	public void setEnabled(boolean enabled) { this.enabled = enabled; }

	public boolean isReversed() { return reversed; }
	public void setReversed(boolean reversed) { this.reversed = reversed; }

	public double rpm() { return rpm; }
	public double angularVelocityRadPerSec() { return rpm * (2.0 * Math.PI / 60.0); }
	public double torque() { return torque; }
	public double stressLoad() { return stressLoad; }
	public int direction() { return direction; }
	public boolean isOverstressed() { return overstressed; }
	public int networkId() { return networkId; }
	public boolean isSpinning() { return enabled && !overstressed && Math.abs(rpm) > 0.01; }

	void applySolvedState(int networkId, double rpm, double torque, double stressLoad, int direction, boolean overstressed) {
		this.networkId = networkId;
		this.rpm = rpm;
		this.torque = torque;
		this.stressLoad = stressLoad;
		this.direction = direction;
		this.overstressed = overstressed;
	}

	void resetSolvedState() {
		this.networkId = -1;
		this.rpm = 0.0;
		this.torque = 0.0;
		this.stressLoad = 0.0;
		this.direction = 1;
		this.overstressed = false;
	}
}
