package com.nexusindustries.x.engine.computing;

/**
 * Safe, declarative automation rule for Programmable Controllers & AI Factory Directors.
 * Never executes arbitrary scripts, Java code, or shell commands.
 */
public record AutomationRule(
	String id,
	String name,
	Metric metric,
	Operator operator,
	double threshold,
	Action action,
	String targetChannel,
	boolean enabled
) {
	public enum Metric {
		ENERGY_PERCENT,
		STRESS_PERCENT,
		RPM,
		REACTOR_TEMP_K,
		STORAGE_FILL_PERCENT,
		FLUID_LEVEL_PERCENT,
		REDSTONE_SIGNAL
	}

	public enum Operator {
		LT, LTE, GT, GTE, EQ
	}

	public enum Action {
		ENABLE_TARGET,
		DISABLE_TARGET,
		TRIGGER_SCRAM,
		SET_LOW_POWER_MODE,
		DISPATCH_ROBOT,
		EMIT_ALERT,
		SCHEDULE_BATCH
	}

	public boolean matches(double measuredValue) {
		if (!enabled) {
			return false;
		}
		return switch (operator) {
			case LT -> measuredValue < threshold;
			case LTE -> measuredValue <= threshold;
			case GT -> measuredValue > threshold;
			case GTE -> measuredValue >= threshold;
			case EQ -> Math.abs(measuredValue - threshold) < 0.001;
		};
	}
}
