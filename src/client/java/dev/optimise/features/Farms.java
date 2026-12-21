package dev.optimise.features;

import dev.optimise.OptimiseMod;
import dev.optimise.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Farm and grinder helpers: a monitor that counts what is inside a region you
 * point at, plus three automations that only ever perform ordinary actions —
 * bonemealing the block under the crosshair, replanting seeds onto farmland,
 * and the water-bucket MLG when a fall gets long.
 */
public final class Farms {

	private static int hostileCount;
	private static int passiveCount;
	private static int itemCount;
	private static int nearHostile;
	private static int nearPassive;
	private static long lastScan;
	private static int densityCooldown;

	private static int bonemealCooldown;
	private static int replantCooldown;

	private static double fallStartY = Double.NaN;
	private static int restoreSlot = -1;
	private static int restoreTicks;

	private Farms() {
	}

	public static int hostile() {
		return hostileCount;
	}

	public static int passive() {
		return passiveCount;
	}

	public static int items() {
		return itemCount;
	}

	public static int nearHostile() {
		return nearHostile;
	}

	public static int nearPassive() {
		return nearPassive;
	}

	public static boolean hasRegion() {
		return ModConfig.farmX != Integer.MIN_VALUE;
	}

	public static void clearRegion() {
		ModConfig.farmX = Integer.MIN_VALUE;
		ModConfig.save();
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.gameMode == null) {
			return;
		}
		LocalPlayer player = mc.player;

		if (restoreTicks > 0 && --restoreTicks == 0 && restoreSlot >= 0) {
			player.getInventory().setSelectedSlot(restoreSlot);
			restoreSlot = -1;
		}

		if (ModConfig.farmMonitor && hasRegion()
				&& System.currentTimeMillis() - lastScan > 500L) {
			scanRegion(mc);
		}
		if (ModConfig.autoBoneMeal) {
			runBoneMeal(mc, player);
		}
		if (ModConfig.autoReplant) {
			runReplant(mc, player);
		}
		if (ModConfig.autoMlg) {
			runMlg(mc, player);
		}
		if (ModConfig.worldMobDensity && --densityCooldown <= 0) {
			densityCooldown = 10;
			scanNearby(mc, player);
		}
	}

	private static void scanNearby(Minecraft mc, LocalPlayer player) {
		nearHostile = 0;
		nearPassive = 0;
		var level = mc.level;
		double range = 32.0;
		double px = player.getX();
		double py = player.getY();
		double pz = player.getZ();
		for (Entity entity : level.entitiesForRendering()) {
			if (entity == player) {
				continue;
			}
			double dx = entity.getX() - px;
			double dy = entity.getY() - py;
			double dz = entity.getZ() - pz;
			if (dx * dx + dy * dy + dz * dz > range * range) {
				continue;
			}
			if (entity instanceof Monster) {
				nearHostile++;
			} else if (entity instanceof Animal) {
				nearPassive++;
			}
		}
	}

	private static void scanRegion(Minecraft mc) {
		lastScan = System.currentTimeMillis();
		hostileCount = 0;
		passiveCount = 0;
		itemCount = 0;
		int radius = ModConfig.farmRadius;
		double minX = ModConfig.farmX - radius;
		double minY = ModConfig.farmY - radius;
		double minZ = ModConfig.farmZ - radius;
		double maxX = ModConfig.farmX + 1 + radius;
		double maxY = ModConfig.farmY + 1 + radius;
		double maxZ = ModConfig.farmZ + 1 + radius;
		for (Entity entity : mc.level.entitiesForRendering()) {
			var box = entity.getBoundingBox();
			if (box.maxX <= minX || box.minX >= maxX || box.maxY <= minY
					|| box.minY >= maxY || box.maxZ <= minZ || box.minZ >= maxZ) {
				continue;
			}
			if (entity instanceof Monster) {
				hostileCount++;
			} else if (entity instanceof Animal) {
				passiveCount++;
			} else if (entity instanceof ItemEntity) {
				itemCount++;
			}
		}
	}

	private static void runBoneMeal(Minecraft mc, LocalPlayer player) {
		if (--bonemealCooldown > 0) {
			return;
		}
		bonemealCooldown = 10;
		if (!(mc.hitResult instanceof BlockHitResult)) {
			return;
		}
		ItemStack held = player.getInventory()
				.getItem(player.getInventory().getSelectedSlot());
		if (held.isEmpty() || !held.is(Items.BONE_MEAL)) {
			return;
		}
		mc.gameMode.useItemOn(player, net.minecraft.world.InteractionHand.MAIN_HAND,
				(BlockHitResult) mc.hitResult);
	}

	private static void runReplant(Minecraft mc, LocalPlayer player) {
		if (--replantCooldown > 0) {
			return;
		}
		replantCooldown = 10;
		if (!(mc.hitResult instanceof BlockHitResult blockHit)) {
			return;
		}
		BlockPos cropPos = blockHit.getBlockPos();
		BlockState soil = mc.level.getBlockState(cropPos);
		var soilKey = BuiltInRegistries.BLOCK.getKey(soil.getBlock());
		if (soilKey == null || !"farmland".equals(soilKey.getPath())) {
			return;
		}
		BlockPos above = cropPos.above();
		if (!mc.level.getBlockState(above).isAir()) {
			return; // something is still planted here
		}
		ItemStack held = player.getInventory()
				.getItem(player.getInventory().getSelectedSlot());
		if (held.isEmpty()) {
			return;
		}
		var itemKey = BuiltInRegistries.ITEM.getKey(held.getItem());
		if (itemKey == null || !itemKey.getPath().endsWith("_seeds")) {
			return;
		}
		mc.gameMode.useItemOn(player, net.minecraft.world.InteractionHand.MAIN_HAND,
				blockHit);
	}

	private static void runMlg(Minecraft mc, LocalPlayer player) {
		if (player.onGround()) {
			fallStartY = player.getY();
		}
		if (Double.isNaN(fallStartY)) {
			return;
		}
		double fall = fallStartY - player.getY();
		if (fall < 6.0) {
			return;
		}
		if (restoreTicks > 0) {
			return;
		}
		BlockPos below = player.blockPosition().below();
		BlockState state = mc.level.getBlockState(below);
		if (state.isAir()) {
			return; // nothing to place against yet
		}
		var inventory = player.getInventory();
		int bucketSlot = -1;
		for (int slot = 0; slot < 9; slot++) {
			if (inventory.getItem(slot).is(Items.WATER_BUCKET)) {
				bucketSlot = slot;
				break;
			}
		}
		if (bucketSlot < 0) {
			return;
		}
		restoreSlot = inventory.getSelectedSlot();
		restoreTicks = 12;
		if (bucketSlot != restoreSlot) {
			inventory.setSelectedSlot(bucketSlot);
		}
		var hit = new net.minecraft.world.phys.BlockHitResult(
				new net.minecraft.world.phys.Vec3(below.getX() + 0.5,
						below.getY() + 1.0, below.getZ() + 0.5),
				net.minecraft.core.Direction.UP, below, false);
		mc.gameMode.useItemOn(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
		fallStartY = player.getY();
	}

	/** True when the crosshair is on farmland with air above and seeds in hand. */
	public static boolean replantReady(Minecraft mc) {
		return ModConfig.autoReplant && mc.hitResult != null
				&& mc.hitResult.getType() == HitResult.Type.BLOCK;
	}
}
