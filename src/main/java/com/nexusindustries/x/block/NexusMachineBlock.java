package com.nexusindustries.x.block;

import com.nexusindustries.x.blockentity.NexusMachineBlockEntity;
import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.engine.fluid.NexusFluidType;
import com.nexusindustries.x.registry.ModBlocks;
import com.nexusindustries.x.registry.ModDimensions;
import com.nexusindustries.x.registry.ModItems;
import com.nexusindustries.x.registry.NexusToolItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import java.util.function.Consumer;

/**
 * Interactive NEXUS industrial machine block supporting directional placement,
 * Wrench toggling/tuning, live telemetry inspection, real item insertion/extraction,
 * rocket launch/warp transport, and clean inventory drops on removal.
 */
public class NexusMachineBlock extends Block implements EntityBlock {
	private final MachineSpec spec;
	public static Consumer<String> CLIENT_OPEN_MANUAL_FOR_MACHINE = id -> {};

	public NexusMachineBlock(Properties properties, MachineSpec spec) {
		super(properties);
		this.spec = spec;
		registerDefaultState(this.stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
	}

	public MachineSpec spec() {
		return spec;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HorizontalDirectionalBlock.FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && placer instanceof Player p && level.getBlockEntity(pos) instanceof NexusMachineBlockEntity be) {
			be.setOwner(p.getUUID());
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new NexusMachineBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return null;
		}
		if (type == ModBlocks.MACHINE_BLOCK_ENTITY_TYPE) {
			return (lvl, p, st, be) -> NexusMachineBlockEntity.serverTick(lvl, p, st, (NexusMachineBlockEntity) be);
		}
		return null;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		if (level.getBlockEntity(pos) instanceof NexusMachineBlockEntity be) {
			Containers.dropContents(level, pos, be);
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
										  Player player, InteractionHand hand, BlockHitResult hit) {
		if (level.isClientSide()) {
			if (stack.is(ModItems.NEXUS_MANUAL)) {
				CLIENT_OPEN_MANUAL_FOR_MACHINE.accept(spec.id());
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!(level.getBlockEntity(pos) instanceof NexusMachineBlockEntity be)) {
			return InteractionResult.PASS;
		}
		if (stack.is(ModItems.ENGINEER_WRENCH)) {
			handleWrench(be, player);
			return InteractionResult.SUCCESS;
		}
		if (stack.is(ModItems.DIAGNOSTIC_SCANNER)) {
			player.sendSystemMessage(be.buildTelemetryReport());
			return InteractionResult.SUCCESS;
		}
		if (stack.is(ModItems.FUEL_CANISTER)) {
			be.getFluidTank().insert(NexusFluidType.FUEL, 2000, false);
			be.addEnergy(5000L);
			if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
			player.sendOverlayMessage(Component.literal("§eRefueled " + spec.name() + " (+2000 mB Fuel, +5000 NX)"));
			return InteractionResult.SUCCESS;
		}
		if (spec.id().equals("launch_platform") && stack.is(ModItems.ROCKET_KIT)) {
			be.setItem(0, stack.copyWithCount(1));
			if (!player.getAbilities().instabuild) {
				stack.shrink(1);
			}
			player.sendOverlayMessage(Component.literal("§bRocket Kit installed! Right-click again with fuel to launch."));
			return InteractionResult.SUCCESS;
		}
		// Generic item insertion into first available input slot
		if (!stack.isEmpty() && (spec.inputSlots() > 0 || spec.id().equals("storage_terminal") || spec.id().equals("megastructure_terminal"))) {
			int slots = Math.max(1, spec.inputSlots());
			for (int i = 0; i < slots; i++) {
				ItemStack cur = be.getItem(i);
				if (cur.isEmpty()) {
					be.setItem(i, stack.copy());
					stack.setCount(0);
					player.sendOverlayMessage(Component.literal("§aInserted into " + spec.name()));
					return InteractionResult.SUCCESS;
				} else if (ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < cur.getMaxStackSize()) {
					int move = Math.min(stack.getCount(), cur.getMaxStackSize() - cur.getCount());
					cur.grow(move);
					stack.shrink(move);
					be.setChanged();
					player.sendOverlayMessage(Component.literal("§aAdded x" + move + " to " + spec.name()));
					return InteractionResult.SUCCESS;
				}
			}
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!(level.getBlockEntity(pos) instanceof NexusMachineBlockEntity be)) {
			return InteractionResult.PASS;
		}

		// Handle real Space Dimension launches & returns
		if (player instanceof ServerPlayer serverPlayer) {
			if (spec.id().equals("launch_platform")) {
				boolean hasRocket = be.getItem(0).is(ModItems.ROCKET_KIT) || player.getAbilities().instabuild;
				if (hasRocket && (be.getFluidTank().amountMb() >= 2000 || player.getAbilities().instabuild)) {
					if (!player.getAbilities().instabuild) {
						be.getFluidTank().extract(2000, false);
					}
					serverPlayer.sendSystemMessage(Component.literal("§b[NEXUS Launch] §fIgnition! Ascending to NEXUS Orbital Station..."));
					ModDimensions.launchToOrbit(serverPlayer);
					return InteractionResult.SUCCESS;
				}
				serverPlayer.sendSystemMessage(Component.literal("§e[Launch Platform] §fInsert a Rocket Kit and refuel with a Fuel Canister to launch."));
				return InteractionResult.SUCCESS;
			}
			if (spec.id().equals("orbital_return_dock")) {
				serverPlayer.sendSystemMessage(Component.literal("§b[Return Dock] §fInitiating safe atmospheric re-entry..."));
				ModDimensions.returnToOverworld(serverPlayer);
				return InteractionResult.SUCCESS;
			}
			if (spec.id().equals("warp_gate")) {
				if (ModDimensions.isInOrbit(level)) {
					ModDimensions.returnToOverworld(serverPlayer);
				} else {
					ModDimensions.launchToOrbit(serverPlayer);
				}
				serverPlayer.sendSystemMessage(Component.literal("§d[Warp Gate] §fQuantum jump complete."));
				return InteractionResult.SUCCESS;
			}
		}

		// Pull finished output stack when sneaking or hand-collecting
		for (int i = be.getContainerSize() - 1; i >= 0; i--) {
			if (spec.inputSlots() > 0 && i < spec.inputSlots() && !player.isShiftKeyDown()) {
				continue;
			}
			ItemStack out = be.getItem(i);
			if (!out.isEmpty()) {
				player.getInventory().placeItemBackInInventory(out.copy());
				be.setItem(i, ItemStack.EMPTY);
				player.sendOverlayMessage(Component.literal("§aCollected output from " + spec.name()));
				return InteractionResult.SUCCESS;
			}
		}

		player.sendSystemMessage(be.buildTelemetryReport());
		return InteractionResult.SUCCESS;
	}

	private void handleWrench(NexusMachineBlockEntity be, Player player) {
		switch (spec.id()) {
			case "clutch" -> be.toggleEnabled();
			case "circuit_breaker" -> be.resetBreaker();
			case "mechanical_controller" -> be.cycleRpmLimit();
			case "logic_gate" -> be.cycleLogicGate();
			case "gearbox", "large_gearbox" -> be.toggleDirection();
			default -> be.toggleEnabled();
		}
		player.sendSystemMessage(be.buildTelemetryReport());
	}
}
