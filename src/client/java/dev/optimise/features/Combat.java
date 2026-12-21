package dev.optimise.features;

import dev.optimise.OptimiseMod;
import dev.optimise.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Combat automation: killaura / triggerbot / aim assist / autoclicker,
 * plus the W-tap and crit helpers. Attacks go through the ordinary
 * player.attack + swing path with self-rotation done by plain view writes.
 */
public final class Combat {

	private static long lastAttack;
	private static long lastSwing;
	private static boolean wTapPending;
	private static int wTapTicks;
	private static boolean jumpBoosted;

	private Combat() {
	}

	public static Entity currentTarget() {
		return target;
	}

	private static Entity target;

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		LocalPlayer player = mc.player;

		if (wTapPending && --wTapTicks <= 0) {
			mc.options.forwardKey.setDown(true);
			wTapPending = false;
		}
		if (player.onGround()) {
			jumpBoosted = false;
		}

		boolean aura = ModConfig.killAura || ModConfig.triggerBot;
		target = aura ? findTarget(mc, player) : null;

		if (aura && target != null) {
			double range = 4.5;
			double dx = target.getX() - player.getX();
			double dy = (target.getY() + target.getBbHeight() * 0.85) - (player.getY() + 1.62);
			double dz = target.getZ() - player.getZ();
			double distSq = dx * dx + dy * dy + dz * dz;
			if (ModConfig.aimAssist || ModConfig.killAura) {
				Traps.face(player, new Vec3(target.getX() + target.getBbWidth() / 2,
						target.getY() + target.getBbHeight() * 0.85,
						target.getZ() + target.getBbWidth() / 2));
			}
			boolean crosshairOk = true;
			if (ModConfig.triggerBot && !ModConfig.killAura) {
				crosshairOk = mc.hitResult instanceof EntityHitResult hit
						&& hit.getEntity() == target;
			}
			long now = System.currentTimeMillis();
			long delay = Math.max(50L, 1000L / Math.max(1, ModConfig.clickCps));
			boolean ready = player.getAttackStrengthScale(0.0F) >= 0.95F
					&& now - lastAttack >= delay;
			if (ready && crosshairOk && distSq <= range * range) {
				player.attack(target);
				player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
				lastAttack = now;
				if (ModConfig.wTap) {
					mc.options.forwardKey.setDown(false);
					wTapPending = true;
					wTapTicks = 2;
				}
			}
		}

		if (ModConfig.autoClicker && mc.options.attackKey.isDown()) {
			long delay = Math.max(50L, 1000L / Math.max(1, ModConfig.clickCps));
			if (System.currentTimeMillis() - lastSwing >= delay) {
				player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
				lastSwing = System.currentTimeMillis();
			}
		}

		if (ModConfig.crits && mc.options.attackKey.isDown() && player.onGround()
				&& !jumpBoosted && target != null) {
			var motion = player.getDeltaMovement();
			player.setDeltaMovement(motion.add(0, 0.42, 0));
			jumpBoosted = true;
		}
	}

	private static Entity findTarget(Minecraft mc, LocalPlayer player) {
		Entity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity == player || !entity.isAlive()) {
				continue;
			}
			boolean playerTarget = entity instanceof Player;
			boolean mobTarget = entity instanceof Monster;
			if (playerTarget && !ModConfig.auraPlayers) {
				continue;
			}
			if (!playerTarget && !mobTarget) {
				continue;
			}
			if (mobTarget && !ModConfig.auraMobs) {
				continue;
			}
			double dx = entity.getX() - player.getX();
			double dy = entity.getY() - player.getY();
			double dz = entity.getZ() - player.getZ();
			double distSq = dx * dx + dy * dy + dz * dz;
			if (distSq < bestDist && distSq <= 4.5 * 4.5) {
				bestDist = distSq;
				best = entity;
			}
		}
		return best;
	}
}
