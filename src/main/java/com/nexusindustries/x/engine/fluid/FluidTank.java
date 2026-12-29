package com.nexusindustries.x.engine.fluid;

/**
 * Validated, non-duplicating millibucket (mB) fluid storage tank.
 */
public class FluidTank {
	private final int capacityMb;
	private NexusFluidType fluid = NexusFluidType.EMPTY;
	private int amountMb = 0;

	public FluidTank(int capacityMb) {
		this.capacityMb = Math.max(0, capacityMb);
	}

	public int insert(NexusFluidType incoming, int amount, boolean simulate) {
		if (incoming == null || incoming == NexusFluidType.EMPTY || amount <= 0) {
			return 0;
		}
		if (this.fluid != NexusFluidType.EMPTY && this.fluid != incoming) {
			return 0;
		}
		int space = Math.max(0, capacityMb - amountMb);
		int accepted = Math.min(space, amount);
		if (!simulate && accepted > 0) {
			this.fluid = incoming;
			this.amountMb += accepted;
		}
		return accepted;
	}

	public int extract(int amount, boolean simulate) {
		if (amount <= 0 || amountMb <= 0 || fluid == NexusFluidType.EMPTY) {
			return 0;
		}
		int removed = Math.min(amountMb, amount);
		if (!simulate) {
			amountMb -= removed;
			if (amountMb == 0) {
				fluid = NexusFluidType.EMPTY;
			}
		}
		return removed;
	}

	public int transferTo(FluidTank target, int maxRateMb) {
		if (target == null || fluid == NexusFluidType.EMPTY || amountMb <= 0 || maxRateMb <= 0) {
			return 0;
		}
		int canPull = extract(maxRateMb, true);
		int accepted = target.insert(fluid, canPull, false);
		if (accepted > 0) {
			extract(accepted, false);
		}
		return accepted;
	}

	public void load(NexusFluidType fluid, int amountMb) {
		if (fluid == null || fluid == NexusFluidType.EMPTY || amountMb <= 0) {
			this.fluid = NexusFluidType.EMPTY;
			this.amountMb = 0;
		} else {
			this.fluid = fluid;
			this.amountMb = Math.min(capacityMb, amountMb);
		}
	}

	public NexusFluidType fluid() { return fluid; }
	public int amountMb() { return amountMb; }
	public int capacityMb() { return capacityMb; }
	public double fillRatio() { return capacityMb == 0 ? 0.0 : (double) amountMb / (double) capacityMb; }
}
