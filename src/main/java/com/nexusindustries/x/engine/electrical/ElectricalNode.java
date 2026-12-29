package com.nexusindustries.x.engine.electrical;

import java.util.Objects;

/**
 * Node representation inside a NEXUS ElectricalNetwork graph.
 */
public class ElectricalNode {
	public enum Role {
		GENERATOR,
		CABLE,
		CONNECTOR,
		TRANSFORMER,
		BATTERY,
		CAPACITOR,
		CONSUMER,
		BREAKER,
		MONITOR,
		CONTROLLER
	}

	private final long posKey;
	private final String machineId;
	private final Role role;
	private final VoltageTier ratedVoltage;
	private final double resistance; // Ohms per segment (affects line loss)
	private final long maxTransferRate;
	private final EnergyStorage storage;
	private final long demandPerTick;
	private final long generationPerTick;

	private boolean enabled = true;
	private boolean tripped = false; // Circuit breaker or overload trip
	private VoltageTier outputVoltage;
	private long lastDelivered = 0L;
	private long lastLoss = 0L;
	private int networkId = -1;

	public ElectricalNode(long posKey, String machineId, Role role, VoltageTier ratedVoltage,
						  double resistance, long maxTransferRate, EnergyStorage storage,
						  long generationPerTick, long demandPerTick) {
		this.posKey = posKey;
		this.machineId = Objects.requireNonNull(machineId);
		this.role = Objects.requireNonNull(role);
		this.ratedVoltage = ratedVoltage == null ? VoltageTier.LV : ratedVoltage;
		this.outputVoltage = this.ratedVoltage;
		this.resistance = Math.max(0.0, resistance);
		this.maxTransferRate = Math.max(0L, maxTransferRate);
		this.storage = storage == null ? new EnergyStorage(0, 0, 0, this.ratedVoltage) : storage;
		this.generationPerTick = Math.max(0L, generationPerTick);
		this.demandPerTick = Math.max(0L, demandPerTick);
	}

	public long posKey() { return posKey; }
	public String machineId() { return machineId; }
	public Role role() { return role; }
	public VoltageTier ratedVoltage() { return ratedVoltage; }
	public VoltageTier outputVoltage() { return outputVoltage; }
	public void setOutputVoltage(VoltageTier tier) { this.outputVoltage = tier == null ? ratedVoltage : tier; }
	public double resistance() { return resistance; }
	public long maxTransferRate() { return maxTransferRate; }
	public EnergyStorage storage() { return storage; }
	public long generationPerTick() { return generationPerTick; }
	public long demandPerTick() { return demandPerTick; }

	public boolean isEnabled() { return enabled; }
	public void setEnabled(boolean enabled) { this.enabled = enabled; }
	public boolean isTripped() { return tripped; }
	public void setTripped(boolean tripped) { this.tripped = tripped; }
	public void resetBreaker() { this.tripped = false; }

	public long lastDelivered() { return lastDelivered; }
	public long lastLoss() { return lastLoss; }
	public int networkId() { return networkId; }

	void applyTickTelemetry(int networkId, long delivered, long loss) {
		this.networkId = networkId;
		this.lastDelivered = delivered;
		this.lastLoss = loss;
	}
}
