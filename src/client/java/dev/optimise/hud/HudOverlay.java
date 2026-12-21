package dev.optimise.hud;

import java.util.Locale;

import dev.optimise.config.ModConfig;
import dev.optimise.esp.EspOverlay;
import dev.optimise.features.AutoBuilder;
import dev.optimise.features.Farms;
import dev.optimise.features.Traps;
import dev.optimise.features.Features;
import dev.optimise.features.Visuals;
import dev.optimise.waypoints.Waypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The modular HUD: info stack, keystrokes, armour, effects, stock counts,
 * cooldown bar, combo/reach readout, low-health flash, builder status - plus
 * the ESP pass. Each piece is gated by its ModConfig switch.
 */
public final class HudOverlay {

	private static final int LINE = 10;

	private HudOverlay() {
	}

	public static void render(GuiGraphicsExtractor graphics) {
		if (!ModConfig.hudEnabled) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		LocalPlayer player = mc.player;
		Font font = mc.font;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();

		EspOverlay.render(graphics);
		Visuals.render(graphics);

		int y = 6;
		if (ModConfig.hudInfo) {
			y = line(graphics, font, String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f",
					player.getX(), player.getY(), player.getZ()), 6, y, 0xFFE8EEF5);
			y = line(graphics, font, "Facing " + facing(player.getYRot())
					+ " (" + Math.round(player.getYRot()) + ")", 6, y, 0xFFB8C4D0);
			y = line(graphics, font, "FPS " + mc.getFps() + "  Ping " + ping(mc) + "ms  Mem "
					+ memoryPercent() + "%", 6, y, 0xFFB8C4D0);
			y = line(graphics, font, "Time " + clock(mc.level.getDayTime())
					+ "  " + biome(mc, player.blockPosition()), 6, y, 0xFFB8C4D0);
			y = line(graphics, font, String.format(Locale.ROOT, "Speed %.1f m/s",
					horizontalSpeed(player)), 6, y, 0xFFB8C4D0);
			if (ModConfig.worldDayCounter) {
				y = line(graphics, font, dayLine(mc.level.getDayTime()), 6, y, 0xFFB8C4D0);
			}
			if (ModConfig.worldMobDensity) {
				y = line(graphics, font, "Nearby: " + Farms.nearHostile() + " hostile, "
						+ Farms.nearPassive() + " passive", 6, y, 0xFFB8C4D0);
			}
			Waypoints.Waypoint nearest = Waypoints.nearest(player.getX(), player.getY(),
					player.getZ());
			if (nearest != null) {
				y = line(graphics, font, "Nearest: " + nearest.name() + " "
						+ (int) nearest.distanceTo(player.getX(), player.getY(), player.getZ())
						+ "m", 6, y, 0xFFFFCC88);
			}
		}
		if (ModConfig.comboCounter && Features.combo() > 0) {
			y = line(graphics, font, "Combo x" + Features.combo(), 6, y, 0xFFFF6666);
		}
		if (ModConfig.reachDisplay && Features.reach() > 0) {
			y = line(graphics, font, String.format(Locale.ROOT, "Reach %.1fm", Features.reach()),
					6, y, 0xFFDDDDDD);
		}
		if (ModConfig.hudStock) {
			int[] stock = Features.stockCounts(player);
			y = line(graphics, font, "Totems " + stock[0] + " | Apples " + stock[1]
					+ " | Pearls " + stock[2], 6, y, 0xFFDDDD88);
		}
		if (ModConfig.trapEnabled) {
			y = line(graphics, font, Traps.status(), 6, y, 0xFFFF8866);
		}
		if (ModConfig.farmMonitor && Farms.hasRegion()) {
			y = line(graphics, font, "Grinder: " + Farms.hostile() + " hostile, "
					+ Farms.passive() + " passive, " + Farms.items() + " items", 6, y,
					0xFF88DDFF);
		}
		if (ModConfig.worldLookingAt) {
			String looking = lookingAt(mc);
			if (looking != null) {
				y = line(graphics, font, looking, 6, y, 0xFFCCDDCC);
			}
		}

		if (ModConfig.hudKeystrokes) {
			drawKeystrokes(graphics, mc, font, 6, height - 66);
		}
		if (ModConfig.hudArmor) {
			drawArmor(graphics, font, player, width - 60, height - 74);
		}
		if (ModConfig.hudEffects) {
			drawEffects(graphics, font, player, width - 140, 6);
		}
		if (ModConfig.hudCooldown) {
			drawCooldown(graphics, player, width, height);
		}
		if (ModConfig.lowHealthFlash && player.getHealth() < 6.0F) {
			float pulse = (float) (Math.sin(System.currentTimeMillis() / 180.0) + 1.0) / 2.0F;
			int alpha = (int) (40 + pulse * 80) << 24;
			graphics.fill(0, 0, width, height, alpha | 0x661111);
		}
		if (ModConfig.builder) {
			String status = AutoBuilder.status();
			if (!"idle".equals(status)) {
				String text = "Builder " + AutoBuilder.done() + "/" + AutoBuilder.total()
						+ " - " + status;
				int textWidth = font.width(text);
				graphics.fill(width / 2 - textWidth / 2 - 3, height - 54,
						width / 2 + textWidth / 2 + 3, height - 43, 0x90000000);
				graphics.drawString(font, text, width / 2 - textWidth / 2, height - 52,
						0xFFCCFFCC, false);
			}
		}
	}

	private static int line(GuiGraphicsExtractor graphics, Font font, String text,
			int x, int y, int color) {
		int textWidth = font.width(text);
		graphics.fill(x - 2, y - 1, x + textWidth + 2, y + 9, 0x88000000);
		graphics.drawString(font, text, x, y, color, false);
		return y + LINE;
	}

	private static void drawKeystrokes(GuiGraphicsExtractor graphics, Minecraft mc,
			Font font, int x, int y) {
		int cell = 14;
		keyBox(graphics, mc.font, "W", x + cell + 2, y, cell,
				mc.options.forwardKey.isDown());
		keyBox(graphics, mc.font, "A", x, y + cell + 2, cell, mc.options.leftKey.isDown());
		keyBox(graphics, mc.font, "S", x + cell + 2, y + cell + 2, cell,
				mc.options.backKey.isDown());
		keyBox(graphics, mc.font, "D", x + 2 * (cell + 2), y + cell + 2, cell,
				mc.options.rightKey.isDown());
		keyBox(graphics, mc.font, "LMB", x, y + 2 * (cell + 2), cell * 2 + 2,
				mc.options.attackKey.isDown());
		keyBox(graphics, mc.font, "RMB", x + 2 * (cell + 2) + 2, y + 2 * (cell + 2),
				cell * 2 + 2, mc.options.useKey.isDown());
		String cps = Features.cps() + " CPS";
		graphics.drawString(font, cps, x + 2, y + 3 * (cell + 2) + 2, 0xFFCCCCCC, false);
	}

	private static void keyBox(GuiGraphicsExtractor graphics, Font font, String label,
			int x, int y, int size, boolean down) {
		int background = down ? 0xC055AAFF : 0x88000000;
		graphics.fill(x, y, x + size, y + size, background);
		graphics.drawString(font, label, x + 3, y + 3, down ? 0xFFFFFFFF : 0xFFBBBBBB, false);
	}

	private static void drawArmor(GuiGraphicsExtractor graphics, Font font, LocalPlayer player,
			int x, int y) {
		var inventory = player.getInventory();
		String[] names = { "HE", "CH", "LE", "BO" };
		for (int i = 0; i < 4; i++) {
			ItemStack stack = inventory.getItem(39 - i);
			int cellY = y + i * 17;
			graphics.fill(x, cellY, x + 16, cellY + 16, 0x88000000);
			if (stack.isEmpty()) {
				graphics.drawString(font, names[i], x + 3, cellY + 4, 0xFF666666, false);
				continue;
			}
			graphics.drawString(font, names[i], x + 3, cellY + 2, 0xFFDDDDDD, false);
			if (stack.getMaxDamage() > 0) {
				float ratio = 1.0F - (float) stack.getDamageValue() / stack.getMaxDamage();
				int barColor = ratio > 0.6F ? 0xFF55FF55
						: ratio > 0.3F ? 0xFFFFFF55 : 0xFFFF5555;
				graphics.fill(x + 1, cellY + 11, x + 15, cellY + 14, 0xFF333333);
				graphics.fill(x + 1, cellY + 11, x + 1 + (int) (13 * ratio), cellY + 14,
						barColor);
			}
		}
	}

	private static void drawEffects(GuiGraphicsExtractor graphics, Font font,
			LocalPlayer player, int x, int y) {
		int row = y;
		for (MobEffectInstance effect : player.getActiveEffects()) {
			net.minecraft.resources.Identifier key = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
			String name = key == null ? "?" : key.getPath().toUpperCase(Locale.ROOT);
			int seconds = effect.getDuration() / 20;
			String text = name + " " + (seconds / 60) + ":" + String.format(Locale.ROOT,
					"%02d", seconds % 60);
			if (effect.getAmplifier() > 0) {
				text += " " + (effect.getAmplifier() + 1);
			}
			int textWidth = font.width(text);
			graphics.fill(x - textWidth - 4, row - 1, x + 2, row + 9, 0x88000000);
			graphics.drawString(font, text, x - textWidth, row, 0xFFCCAAFF, false);
			row += LINE;
		}
	}

	private static void drawCooldown(GuiGraphicsExtractor graphics, LocalPlayer player,
			int width, int height) {
		float strength = player.getAttackStrengthScale(0.0F);
		if (strength >= 1.0F) {
			return;
		}
		int barWidth = 40;
		int x = width / 2 - barWidth / 2;
		int y = height / 2 + 14;
		graphics.fill(x, y, x + barWidth, y + 3, 0x99000000);
		int fill = (int) (barWidth * strength);
		graphics.fill(x, y, x + fill, y + 3, 0xFFEE5555);
	}

	private static String lookingAt(Minecraft mc) {
		if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult blockHit)) {
			return null;
		}
		var pos = blockHit.getBlockPos();
		var state = mc.level.getBlockState(pos);
		var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK
				.getKey(state.getBlock());
		return "Looking: " + (key == null ? "?" : key.getPath().replace('_', ' '))
				+ " " + pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}

	private static String dayLine(long dayTime) {
		long day = dayTime / 24000L + 1;
		long t = dayTime % 24000L;
		if (t < 12300L) {
			long seconds = (12300L - t) / 20L;
			return "Day " + day + " - sunset in " + seconds / 60 + ":"
					+ String.format(Locale.ROOT, "%02d", seconds % 60);
		}
		if (t < 13000L) {
			return "Day " + day + " - dusk";
		}
		return "Day " + day + " - night";
	}

	private static int ping(Minecraft mc) {
		if (mc.getConnection() == null || mc.player == null) {
			return 0;
		}
		var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null ? 0 : info.getLatency();
	}

	private static int memoryPercent() {
		Runtime runtime = Runtime.getRuntime();
		return (int) ((runtime.totalMemory() - runtime.freeMemory()) * 100L
				/ runtime.maxMemory());
	}

	private static String clock(long dayTime) {
		long total = dayTime % 24000L;
		long hours = (total + 6000L) / 1000L % 24;
		long minutes = (total % 1000L) * 60L / 1000L;
		return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
	}

	private static String facing(float yaw) {
		double normalized = ((yaw % 360) + 360) % 360;
		if (normalized < 45 || normalized >= 315) {
			return "north";
		}
		if (normalized < 135) {
			return "east";
		}
		if (normalized < 225) {
			return "south";
		}
		return "west";
	}

	private static String biome(Minecraft mc, BlockPos pos) {
		var holder = mc.level.getBiome(pos);
		var biome = holder.value();
		var key = BuiltInRegistries.BIOME.getKey(biome);
		return key == null ? "?" : key.getPath().replace('_', ' ');
	}

	private static double horizontalSpeed(LocalPlayer player) {
		Vec3 motion = player.getDeltaMovement();
		return Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 20.0;
	}
}
