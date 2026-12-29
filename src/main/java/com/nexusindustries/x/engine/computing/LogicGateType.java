package com.nexusindustries.x.engine.computing;

/**
 * Supported digital logic gate operations evaluated safely with zero arbitrary code execution.
 */
public enum LogicGateType {
	AND("AND", "Outputs ON only when both A and B are ON."),
	OR("OR", "Outputs ON when A or B (or both) are ON."),
	NOT("NOT", "Inverts input A."),
	NAND("NAND", "Outputs OFF only when both A and B are ON."),
	NOR("NOR", "Outputs ON only when both A and B are OFF."),
	XOR("XOR", "Outputs ON when A and B differ."),
	XNOR("XNOR", "Outputs ON when A and B match."),
	LATCH("SR-Latch", "Set on A, reset on B; holds state safely."),
	TIMER("Timer", "Pulses ON at configured tick intervals."),
	COMPARATOR("Comparator", "Outputs ON when numeric signal A >= threshold B.");

	private final String label;
	private final String description;

	LogicGateType(String label, String description) {
		this.label = label;
		this.description = description;
	}

	public String label() { return label; }
	public String description() { return description; }

	public boolean evaluate(boolean a, boolean b, boolean previousState, int numericA, int thresholdB, int tickCounter, int periodTicks) {
		return switch (this) {
			case AND -> a && b;
			case OR -> a || b;
			case NOT -> !a;
			case NAND -> !(a && b);
			case NOR -> !(a || b);
			case XOR -> a ^ b;
			case XNOR -> a == b;
			case LATCH -> a || (!b && previousState);
			case TIMER -> periodTicks > 0 && (tickCounter % periodTicks == 0);
			case COMPARATOR -> numericA >= thresholdB;
		};
	}
}
