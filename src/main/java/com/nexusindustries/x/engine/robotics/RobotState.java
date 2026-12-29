package com.nexusindustries.x.engine.robotics;

/**
 * Runtime task & telemetry state for robots, robotic arms, and industrial drones.
 */
public class RobotState {
	public enum RobotType {
		ROBOTIC_ARM("Robotic Arm", 500, 10),
		MINING_ROBOT("Mining Robot", 4000, 35),
		TRANSPORT_ROBOT("Transport Robot", 3000, 20),
		INDUSTRIAL_DRONE("Industrial Drone", 2500, 25);

		private final String displayName;
		private final long energyCapacity;
		private final long energyPerCycle;

		RobotType(String displayName, long energyCapacity, long energyPerCycle) {
			this.displayName = displayName;
			this.energyCapacity = energyCapacity;
			this.energyPerCycle = energyPerCycle;
		}

		public String displayName() { return displayName; }
		public long energyCapacity() { return energyCapacity; }
		public long energyPerCycle() { return energyPerCycle; }
	}

	public enum Task {
		IDLE,
		CHARGE,
		MINE_AREA,
		TRANSFER_ITEM,
		PATROL,
		ASSIST_FACTORY
	}

	private final RobotType type;
	private Task task = Task.IDLE;
	private long energy;
	private int workProgress = 0;
	private int totalOperations = 0;
	private String statusMessage = "Standby";

	public RobotState(RobotType type) {
		this.type = type;
		this.energy = type.energyCapacity();
	}

	public RobotType type() { return type; }
	public Task task() { return task; }
	public void setTask(Task task) { this.task = task == null ? Task.IDLE : task; }
	public long energy() { return energy; }
	public long energyCapacity() { return type.energyCapacity(); }
	public void setEnergy(long energy) { this.energy = Math.max(0L, Math.min(type.energyCapacity(), energy)); }
	public int workProgress() { return workProgress; }
	public int totalOperations() { return totalOperations; }
	public String statusMessage() { return statusMessage; }

	public long recharge(long availableNx) {
		long space = Math.max(0L, type.energyCapacity() - energy);
		long drawn = Math.min(space, Math.max(0L, availableNx));
		energy += drawn;
		return drawn;
	}

	/**
	 * Executes one safe deterministic robot cycle. Returns true when an operation completes.
	 */
	public boolean stepCycle(boolean hasTarget) {
		if (task == Task.IDLE) {
			statusMessage = "Standby";
			return false;
		}
		if (energy < type.energyPerCycle()) {
			task = Task.CHARGE;
			statusMessage = "Low power — returning to charger";
			return false;
		}
		if (task == Task.CHARGE) {
			statusMessage = energy >= type.energyCapacity() ? "Charged — ready" : "Charging...";
			return false;
		}
		if (!hasTarget) {
			statusMessage = "Waiting for valid target";
			return false;
		}
		energy -= type.energyPerCycle();
		workProgress += 25;
		statusMessage = "Executing " + task.name() + " (" + Math.min(100, workProgress) + "%)";
		if (workProgress >= 100) {
			workProgress = 0;
			totalOperations++;
			return true;
		}
		return false;
	}
}
