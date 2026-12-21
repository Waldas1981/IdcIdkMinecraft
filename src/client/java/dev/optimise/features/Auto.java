package dev.optimise.features;

import dev.optimise.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The auto-build family: surround, trap, hole filler, web and the basic
 * auto-crystal loop. Everything places and breaks through ordinary
 * useItemOn / attack calls; selection uses the hotbar only.
 */
public final class Auto {

	private static int pace;
	private static String status = "idle";
	private static int crystalPhase;
	private static int crystalDelay;

	private Auto() {
	}

	public static String status() {
		return status;
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.gameMode == null) {
			return;
		}
		LocalPlayer player = mc.player;
		if (pace > 0) {
			pace--;
			return;
		}
		pace = 2;

		if (ModConfig.surround && runSurround(mc, player)) {
			return;
		}
		if (ModConfig.autoTrap && runTrap(mc, player)) {
			return;
		}
		if (ModConfig.holeFiller && runHoleFill(mc, player)) {
			return;
		}
		if (ModConfig.autoWeb && runWeb(mc, player)) {
			return;
		}
		if (ModConfig.autoCrystal) {
			runCrystal(mc, player);
		}
	}

	private static boolean runSurround(Minecraft mc, LocalPlayer player) {
		BlockPos feet = player.blockPosition();
		BlockPos[] ring = { feet.north(), feet.south(), feet.east(), feet.west(),
				feet.north().east(), feet.north().west(), feet.south().east(),
				feet.south().west() };
		for (BlockPos pos : ring) {
			if (mc.level.getBlockState(pos).isAir()) {
				if (selectByName(mc, player, "obsidian")) {
					status = "surround " + pos.getX() + "," + pos.getZ();
					place(mc, player, pos);
					return true;
				}
				status = "surround: no obsidian";
				return false;
			}
		}
		status = "surround done";
		return false;
	}

	private static boolean runTrap(Minecraft mc, LocalPlayer player) {
		Entity victim = nearestPlayer(mc, player, 4.5);
		if (victim == null) {
			status = "trap: no target";
			return false;
		}
		BlockPos base = victim.blockPosition();
		BlockPos[] box = { base.north(), base.south(), base.east(), base.west(),
				base.above().north(), base.above().south(), base.above().east(),
				base.above().west(), base.above().above() };
		for (BlockPos pos : box) {
			if (mc.level.getBlockState(pos).isAir()) {
				if (selectByName(mc, player, "obsidian")) {
					status = "trapping " + victim.getName().getString();
					place(mc, player, pos);
					return true;
				}
				status = "trap: no obsidian";
				return false;
			}
		}
		status = "trap done";
		return false;
	}

	private static boolean runHoleFill(Minecraft mc, LocalPlayer player) {
		BlockPos origin = player.blockPosition();
		for (int r = 1; r <= 6; r++) {
			for (int x = -r; x <= r; x++) {
				for (int z = -r; z <= r; z++) {
					if (Math.abs(x) != r && Math.abs(z) != r) {
						continue;
					}
					BlockPos pos = origin.offset(x, 0, z);
					if (isHole(mc, pos)) {
						if (selectByName(mc, player, "obsidian")) {
							status = "filling hole";
							place(mc, player, pos);
							return true;
						}
						status = "fill: no obsidian";
						return false;
					}
				}
			}
		}
		status = "no holes";
		return false;
	}

	private static boolean runWeb(Minecraft mc, LocalPlayer player) {
		Entity victim = nearestPlayer(mc, player, 4.5);
		if (victim == null) {
			return false;
		}
		BlockPos feet = victim.blockPosition();
		if (!mc.level.getBlockState(feet).isAir()) {
			return false;
		}
		if (selectByName(mc, player, "cobweb")) {
			status = "webbing";
			place(mc, player, feet);
			return true;
		}
		return false;
	}

	/**
	 * Basic crystal loop: stand obsidian under the target's approach, park a
	 * crystal on it, break it when it exists. No damage calculation - it
	 * refuses to run below 10 hearts.
	 */
	private static void runCrystal(Minecraft mc, LocalPlayer player) {
		Entity victim = nearestPlayer(mc, player, 6.0);
		if (victim == null) {
			status = "crystal: no target";
			crystalPhase = 0;
			return;
		}
		if (player.getHealth() < 10.0F) {
			status = "crystal: low HP, holding";
			return;
		}
		if (crystalDelay > 0) {
			crystalDelay--;
			return;
		}

		if (crystalPhase == 0) {
			// find a spot at or next to the victim's feet that is air with a floor
			BlockPos spot = crystalSpot(mc, victim);
			if (spot == null) {
				status = "crystal: no spot";
				return;
			}
			if (mc.level.getBlockState(spot).isAir()) {
				if (selectByName(mc, player, "obsidian")) {
					place(mc, player, spot);
					crystalDelay = 3;
					status = "crystal: placing";
					return;
				}
				status = "crystal: no obsidian";
				return;
			}
			crystalPhase = 1;
		}

		if (crystalPhase == 1) {
			BlockPos floor = lastSpot;
			if (floor == null || mc.level.getBlockState(floor).isAir()) {
				crystalPhase = 0;
				return;
			}
			int crystalSlot = slotByName(mc, player, "end_crystal");
			int obsidianSlot = slotByName(mc, player, "obsidian");
			if (crystalSlot < 0 || obsidianSlot < 0) {
				status = "crystal: need obsidian + crystals";
				return;
			}
			player.getInventory().setSelectedSlot(crystalSlot);
			BlockHitResult hit = new BlockHitResult(
					new Vec3(floor.getX() + 0.5, floor.getY() + 1.0, floor.getZ() + 0.5),
					Direction.UP, floor, false);
			mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
			crystalDelay = 2;
			crystalPhase = 2;
			status = "crystal: placed";
			return;
		}

		// phase 2: break the crystal we just placed
		BlockPos floor = lastSpot;
		if (floor == null) {
			crystalPhase = 0;
			return;
		}
		double cx = floor.getX() + 0.5;
		double cy = floor.getY() + 1.5;
		double cz = floor.getZ() + 0.5;
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!entity.getClass().getSimpleName().contains("EndCrystal")) {
				continue;
			}
			double dx = entity.getX() - cx;
			double dy = entity.getY() - cy;
			double dz = entity.getZ() - cz;
			if (dx * dx + dy * dy + dz * dz < 4.0) {
				player.attack(entity);
				player.swing(InteractionHand.MAIN_HAND,
						net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
				crystalPhase = 0;
				crystalDelay = 2;
				status = "crystal: broke";
				return;
			}
		}
		crystalPhase = 0;
		status = "crystal: no crystal";
	}

	private static BlockPos lastSpot;

	private static BlockPos crystalSpot(Minecraft mc, Entity victim) {
		BlockPos feet = victim.blockPosition();
		BlockPos[] candidates = { feet.below(), feet.below().north(),
				feet.below().south(), feet.below().east(), feet.below().west(),
				feet.north(), feet.south(), feet.east(), feet.west() };
		for (BlockPos candidate : candidates) {
			BlockState state = mc.level.getBlockState(candidate);
			if (state.isAir() && !mc.level.getBlockState(candidate.below()).isAir()) {
				lastSpot = candidate;
				return candidate;
			}
			var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
			if (key != null && ("obsidian".equals(key.getPath())
					|| "bedrock".equals(key.getPath()))) {
				lastSpot = candidate;
				return candidate;
			}
		}
		return null;
	}

	private static boolean isHole(Minecraft mc, BlockPos pos) {
		if (!mc.level.getBlockState(pos).isAir()
				|| !mc.level.getBlockState(pos.above()).isAir()) {
			return false;
		}
		if (mc.level.getBlockState(pos.below()).isAir()) {
			return false;
		}
		return !mc.level.getBlockState(pos.north()).isAir()
				&& !mc.level.getBlockState(pos.south()).isAir()
				&& !mc.level.getBlockState(pos.east()).isAir()
				&& !mc.level.getBlockState(pos.west()).isAir();
	}

	/** Places into an air position by clicking the top face of its floor. */
	private static void place(Minecraft mc, LocalPlayer player, BlockPos pos) {
		BlockPos floor = pos.below();
		if (mc.level.getBlockState(floor).isAir()) {
			return;
		}
		BlockHitResult hit = new BlockHitResult(
				new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5),
				Direction.UP, floor, false);
		mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
	}

	private static Entity nearestPlayer(Minecraft mc, LocalPlayer player, double range) {
		Entity best = null;
		double bestDist = range * range;
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof Player) || entity == player || !entity.isAlive()) {
				continue;
			}
			double dx = entity.getX() - player.getX();
			double dy = entity.getY() - player.getY();
			double dz = entity.getZ() - player.getZ();
			double distSq = dx * dx + dy * dy + dz * dz;
			if (distSq < bestDist) {
				bestDist = distSq;
				best = entity;
			}
		}
		return best;
	}

	private static int slotByName(Minecraft mc, LocalPlayer player, String name) {
		var inventory = player.getInventory();
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
			if (key != null && name.equals(key.getPath())) {
				return slot;
			}
		}
		return -1;
	}

	private static boolean selectByName(Minecraft mc, LocalPlayer player, String name) {
		int slot = slotByName(mc, player, name);
		if (slot < 0) {
			return false;
		}
		if (slot != player.getInventory().getSelectedSlot()) {
			player.getInventory().setSelectedSlot(slot);
		}
		return true;
	}
}
