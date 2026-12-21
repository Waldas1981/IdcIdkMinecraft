package dev.optimise.features;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.optimise.OptimiseMod;
import dev.optimise.config.ModConfig;
import dev.optimise.esp.EspOverlay;
import dev.optimise.waypoints.Waypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.FoodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Everything that runs on the client tick: auto-tool, sprint, eating, zoom,
 * fullbright, the combo counter, the death waypoint and the container cache
 * that feeds the ESP.
 */
public final class Features {

	private static final Set<Long> CONTAINER_CACHE = new HashSet<>();
	private static int containerScanCooldown;
	private static int eatCooldown;

	private static int combo;
	private static UUID comboTarget;
	private static float lastHealth = -1;
	private static long comboStamp;
	private static long hurtStamp;
	private static double reach;
	private static int totemPulse;
	private static int totemRestore = -1;
	private static int totemRestoreTicks;

	private static Integer zoomBaseFov;
	private static double baseGamma;
	private static boolean gammaWasSet;

	private static final Deque<Long> clickTimes = new ArrayDeque<>();

	private Features() {
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		LocalPlayer player = mc.player;

		if (totemPulse > 0) {
			mc.options.keySwapOffhand.setDown(false);
			totemPulse--;
		}
		if (totemRestoreTicks > 0 && --totemRestoreTicks == 0 && totemRestore >= 0) {
			player.getInventory().setSelectedSlot(totemRestore);
			totemRestore = -1;
		}
		trackClicks();
		runAutoTotem(mc, player);
		updateCombo(mc, player);
		updateReach(mc);
		checkDeathWaypoint(mc, player);
		runAutoTool(mc, player);
		runAutoSprint(mc, player);
		runAutoEat(mc, player);
		runZoom(mc);
		runFullbright(mc);

		if (--containerScanCooldown <= 0) {
			containerScanCooldown = 10;
			scanContainers(mc);
		}
	}

	private static void trackClicks() {
		long now = System.currentTimeMillis();
		if (ModConfig.hudKeystrokes && OptimiseMod.mc().options.attackKey.isDown()) {
			clickTimes.addLast(now);
		}
		while (!clickTimes.isEmpty() && now - clickTimes.peekFirst() > 1000L) {
			clickTimes.removeFirst();
		}
	}

	public static int cps() {
		return clickTimes.size();
	}

	private static void updateCombo(Minecraft mc, LocalPlayer player) {
		long now = System.currentTimeMillis();
		if (now - comboStamp > 10_000L) {
			combo = 0;
		}
		if (lastHealth >= 0 && player.getHealth() < lastHealth) {
			combo = 0;
			hurtStamp = System.currentTimeMillis();
		}
		lastHealth = player.getHealth();

		if (!ModConfig.comboCounter) {
			return;
		}
		if (mc.options.attackKey.isDown()
				&& player.getAttackStrengthScale(0.0F) >= 0.9F
				&& mc.hitResult != null
				&& mc.hitResult.getType() == HitResult.Type.ENTITY) {
			UUID target = ((net.minecraft.world.phys.EntityHitResult) mc.hitResult).getEntity().getUUID();
			if (!target.equals(comboTarget)) {
				combo = 0;
				comboTarget = target;
			}
			combo++;
			comboStamp = now;
		}
	}

	public static int combo() {
		return combo;
	}

	private static void updateReach(Minecraft mc) {
		if (mc.player == null || mc.hitResult == null) {
			reach = 0;
			return;
		}
		if (mc.hitResult.getType() == HitResult.Type.MISS) {
			reach = 0;
			return;
		}
		reach = mc.hitResult.getLocation().distanceTo(mc.player.getEyePosition());
	}

	public static double reach() {
		return reach;
	}

	/** True shortly after the player took damage - drives the "I'm hurt" trap. */
	public static boolean recentlyHurt() {
		return System.currentTimeMillis() - hurtStamp < 1200L;
	}

	/**
	 * Swaps a hotbar totem into the offhand by pulsing the vanilla swap key
	 * when health drops below 10, then puts the hotbar selection back.
	 */
	private static void runAutoTotem(Minecraft mc, LocalPlayer player) {
		if (!ModConfig.autoTotem || player.getHealth() >= 10.0F || totemRestoreTicks > 0) {
			return;
		}
		var inventory = player.getInventory();
		if (inventory.getItem(40).is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) {
			return;
		}
		int slot = -1;
		for (int i = 0; i < 9; i++) {
			if (inventory.getItem(i).is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) {
				slot = i;
				break;
			}
		}
		if (slot < 0) {
			return;
		}
		totemRestore = inventory.getSelectedSlot();
		if (slot != totemRestore) {
			inventory.setSelectedSlot(slot);
		}
		mc.options.keySwapOffhand.setDown(true);
		totemPulse = 1;
		totemRestoreTicks = 12;
	}

	private static void checkDeathWaypoint(Minecraft mc, LocalPlayer player) {
		if (player.getHealth() <= 0.0F && lastHealth > 0.0F) {
			Waypoints.add("Death", player.blockPosition());
		}
	}

	private static void runAutoTool(Minecraft mc, LocalPlayer player) {
		boolean wanted = ModConfig.autoTool || OptimiseMod.autoToolKey.isDown();
		if (!wanted || !mc.options.attackKey.isDown()) {
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult blockHit) || mc.gameMode == null) {
			return;
		}
		var state = mc.level.getBlockState(blockHit.getBlockPos());
		if (state.isAir()) {
			return;
		}
		int best = -1;
		float bestSpeed = 1.0F;
		var inventory = player.getInventory();
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			float speed = stack.getDestroySpeed(state);
			if (speed > bestSpeed) {
				bestSpeed = speed;
				best = slot;
			}
		}
		if (best >= 0 && best != inventory.getSelectedSlot()) {
			inventory.setSelectedSlot(best);
		}
	}

	private static void runAutoSprint(Minecraft mc, LocalPlayer player) {
		if (!ModConfig.autoSprint) {
			return;
		}
		if (mc.options.forwardKey.isDown()
				&& player.getFoodData().getFoodLevel() > 6
				&& !player.isShiftKeyDown()) {
			player.setSprinting(true);
		}
	}

	private static void runAutoEat(Minecraft mc, LocalPlayer player) {
		if (!ModConfig.autoEat || --eatCooldown > 0) {
			return;
		}
		eatCooldown = 60;
		if (player.getFoodData().getFoodLevel() > 17 || player.isUsingItem()) {
			return;
		}
		ItemStack held = player.getInventory().getItem(player.getInventory().getSelectedSlot());
		if (!(held.getItem() instanceof FoodItem) || mc.gameMode == null) {
			return;
		}
		mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
	}

	private static void runZoom(Minecraft mc) {
		if (!ModConfig.zoomEnabled || mc.player == null) {
			zoomBaseFov = null;
			return;
		}
		if (OptimiseMod.zoomKey.isDown()) {
			if (zoomBaseFov == null) {
				zoomBaseFov = mc.options.fov().get();
			}
			mc.options.fov().setValue(30);
		} else if (zoomBaseFov != null) {
			mc.options.fov().setValue(zoomBaseFov);
			zoomBaseFov = null;
		}
	}

	private static void runFullbright(Minecraft mc) {
		if (ModConfig.fullbright) {
			if (!gammaWasSet) {
				baseGamma = mc.options.gamma().get();
				gammaWasSet = true;
			}
			mc.options.gamma().setValue(1.0);
		} else if (gammaWasSet) {
			mc.options.gamma().setValue(baseGamma);
			gammaWasSet = false;
		}
	}

	private static void scanContainers(Minecraft mc) {
		CONTAINER_CACHE.clear();
		if (!ModConfig.espContainers || mc.player == null) {
			return;
		}
		BlockPos origin = mc.player.blockPosition();
		int range = ModConfig.containerRange;
		List<BlockPos> found = new ArrayList<>();
		for (int x = -range; x <= range; x += 4) {
			for (int y = -range; y <= range; y += 4) {
				for (int z = -range; z <= range; z += 4) {
					BlockPos pos = origin.offset(x, y, z);
					if (mc.level.getBlockEntity(pos) instanceof net.minecraft.world.Container) {
						found.add(pos);
					}
				}
			}
		}
		for (BlockPos pos : found) {
			CONTAINER_CACHE.add(pos.asLong());
		}
		EspOverlay.setContainers(found);
	}

	/** Totems, gapples and pearls in the main inventory - shown on the HUD. */
	public static int[] stockCounts(LocalPlayer player) {
		int totems = 0;
		int gapples = 0;
		int pearls = 0;
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.is(Items.TOTEM_OF_UNDYING)) {
				totems += stack.getCount();
			} else if (stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.GOLDEN_APPLE)) {
				gapples += stack.getCount();
			} else if (stack.is(Items.ENDER_PEARL)) {
				pearls += stack.getCount();
			}
		}
		return new int[] { totems, gapples, pearls };
	}
}
