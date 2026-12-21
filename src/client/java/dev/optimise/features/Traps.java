package dev.optimise.features;

import dev.optimise.OptimiseMod;
import dev.optimise.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The trap engine. One trap profile: a trigger (block the victim stands on, a
 * pressure plate to watch, an approach radius, or "I just took damage") and a
 * set of actions that all fire through ordinary client interactions — a chat
 * alert, a right-click on a configured lever/button/TNT, and/or throwing the
 * item in your hand (facing the trigger first).
 */
public final class Traps {

	public static final int TYPE_ON_BLOCK = 0;
	public static final int TYPE_PLATE = 1;
	public static final int TYPE_APPROACH = 2;
	public static final int TYPE_HURT = 3;

	private static final String[] TYPE_NAMES = { "Player on block", "Pressure plate",
			"Approach", "I'm hurt" };
	private static final long HURT_WINDOW_MS = 1200L;

	private static long cooldownUntil;
	private static long lastFired;
	private static String lastVictim = "";

	private Traps() {
	}

	public static String typeName() {
		return TYPE_NAMES[ModConfig.trapType];
	}

	public static String status() {
		if (!ModConfig.trapEnabled) {
			return "TRAP disarmed";
		}
		if (!hasTrigger()) {
			return "TRAP - set a trigger";
		}
		long since = System.currentTimeMillis() - lastFired;
		if (since < 3000L && lastFired > 0) {
			return "TRAP FIRED at " + lastVictim;
		}
		return "TRAP armed - " + typeName() + " at " + ModConfig.trapX + ","
				+ ModConfig.trapY + "," + ModConfig.trapZ;
	}

	public static boolean hasTrigger() {
		return ModConfig.trapX != Integer.MIN_VALUE;
	}

	public static boolean hasLever() {
		return ModConfig.leverX != Integer.MIN_VALUE;
	}

	public static void clearTrigger() {
		ModConfig.trapX = Integer.MIN_VALUE;
		ModConfig.save();
	}

	public static void clearLever() {
		ModConfig.leverX = Integer.MIN_VALUE;
		ModConfig.save();
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.gameMode == null) {
			return;
		}
		if (!ModConfig.trapEnabled || !hasTrigger()) {
			return;
		}
		if (System.currentTimeMillis() < cooldownUntil) {
			return;
		}
		String victim = findVictim(mc);
		if (victim == null) {
			return;
		}
		fire(mc, victim);
	}

	private static String findVictim(Minecraft mc) {
		LocalPlayer self = mc.player;
		BlockPos trigger = new BlockPos(ModConfig.trapX, ModConfig.trapY, ModConfig.trapZ);
		int radius = ModConfig.trapRadius;

		if (ModConfig.trapType == TYPE_HURT) {
			return Features.recentlyHurt() ? "you" : null;
		}

		if (ModConfig.trapType == TYPE_PLATE) {
			BlockState state = mc.level.getBlockState(trigger);
			if (state.hasProperty(BlockStateProperties.POWERED)
					&& state.getValue(BlockStateProperties.POWERED)) {
				return "plate";
			}
			return null;
		}

		double minX = trigger.getX() - radius;
		double minY = trigger.getY() - radius;
		double minZ = trigger.getZ() - radius;
		double maxX = trigger.getX() + 1 + radius;
		double maxY = trigger.getY() + 1 + radius;
		double maxZ = trigger.getZ() + 1 + radius;
		double approachDistance = ModConfig.trapType == TYPE_APPROACH ? radius * 4.0 : 0;

		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof Player player) || player == self || !player.isAlive()) {
				continue;
			}
			var box = player.getBoundingBox();
			boolean inside;
			if (approachDistance > 0) {
				double dx = (box.minX + box.maxX) / 2 - (trigger.getX() + 0.5);
				double dy = (box.minY + box.maxY) / 2 - (trigger.getY() + 0.5);
				double dz = (box.minZ + box.maxZ) / 2 - (trigger.getZ() + 0.5);
				inside = dx * dx + dy * dy + dz * dz <= approachDistance * approachDistance;
			} else {
				inside = box.maxX > minX && box.minX < maxX
						&& box.maxY > minY && box.minY < maxY
						&& box.maxZ > minZ && box.minZ < maxZ;
			}
			if (inside) {
				return player.getName().getString();
			}
		}
		return null;
	}

	private static void fire(Minecraft mc, String victim) {
		LocalPlayer player = mc.player;
		cooldownUntil = System.currentTimeMillis() + ModConfig.trapCooldown * 1000L;
		lastFired = System.currentTimeMillis();
		lastVictim = victim;

		if (ModConfig.trapAlert) {
			String text = "TRAP " + typeName() + ": " + victim + " at "
					+ ModConfig.trapX + "," + ModConfig.trapY + "," + ModConfig.trapZ;
			mc.gui.setOverlayMessage(Component.literal(text), true);
			player.sendSystemMessage(Component.literal("[Optimise] " + text));
		}

		Vec3 aim = new Vec3(ModConfig.trapX + 0.5, ModConfig.trapY + 0.5,
				ModConfig.trapZ + 0.5);

		if (ModConfig.trapThrow && !player.getInventory()
				.getItem(player.getInventory().getSelectedSlot()).isEmpty()) {
			face(player, aim);
			mc.gameMode.useItem(player, net.minecraft.world.InteractionHand.MAIN_HAND);
		}

		if (ModConfig.trapActivate && hasLever()) {
			BlockPos lever = new BlockPos(ModConfig.leverX, ModConfig.leverY,
					ModConfig.leverZ);
			if (!mc.level.getBlockState(lever).isAir()) {
				BlockHitResult hit = new BlockHitResult(
						new Vec3(lever.getX() + 0.5, lever.getY() + 1.0, lever.getZ() + 0.5),
						net.minecraft.core.Direction.UP, lever, false);
				mc.gameMode.useItemOn(player, net.minecraft.world.InteractionHand.MAIN_HAND,
						hit);
			}
		}
	}

	/** Turns the player toward a point using plain view rotation. */
	private static void face(LocalPlayer player, Vec3 target) {
		double dx = target.x - player.getX();
		double dy = target.y - (player.getY() + 1.62);
		double dz = target.z - player.getZ();
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
		player.setXRot((float) Math.toDegrees(Math.atan2(-dy, horizontal)));
	}

	/** Name of the block under the crosshair, for the set-trigger flow. */
	public static String crosshairBlockName(Minecraft mc) {
		if (!(mc.hitResult instanceof BlockHitResult blockHit)) {
			return null;
		}
		BlockState state = mc.level.getBlockState(blockHit.getBlockPos());
		var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return key == null ? "?" : key.getPath();
	}
}
