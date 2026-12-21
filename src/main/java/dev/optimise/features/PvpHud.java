package dev.optimise.features;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

import dev.optimise.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

/**
 * Lightweight PvP overlay: fps, coords, clicks per second, attack cooldown
 * and a keystroke display in the bottom-left corner.
 */
public final class PvpHud {

	private static boolean enabled = ModConfig.hudEnabled;

	private static final Deque<Long> leftClicks = new ArrayDeque<>();
	private static final Deque<Long> rightClicks = new ArrayDeque<>();
	private static boolean wasAttacking;
	private static boolean wasUsing;

	private PvpHud() {
	}

	public static void toggle() {
		enabled = !enabled;
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void onClientTick(MinecraftClient client) {
		if (client.player == null || client.options == null) {
			return;
		}
		long now = System.currentTimeMillis();

		boolean attacking = client.options.attackKey.isPressed();
		if (attacking && !wasAttacking) {
			leftClicks.addLast(now);
		}
		wasAttacking = attacking;

		boolean using = client.options.useKey.isPressed();
		if (using && !wasUsing) {
			rightClicks.addLast(now);
		}
		wasUsing = using;

		prune(leftClicks, now);
		prune(rightClicks, now);
	}

	private static void prune(Deque<Long> clicks, long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
			clicks.removeFirst();
		}
	}

	public static void onHudRender(DrawContext ctx, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!enabled || client.player == null) {
			return;
		}

		TextRenderer text = client.textRenderer;
		int colour = ModConfig.hudColour;
		int x = 4;
		int y = 4;

		ctx.drawTextWithShadow(text, "Optimise", x, y, 0xFFD75F);
		y += 10;
		ctx.drawTextWithShadow(text, client.getCurrentFps() + " fps", x, y, colour);
		y += 10;
		ctx.drawTextWithShadow(text, String.format(Locale.ROOT, "XYZ %.1f %.1f %.1f",
				client.player.getX(), client.player.getY(), client.player.getZ()), x, y, colour);
		y += 10;
		ctx.drawTextWithShadow(text, "LMB " + leftClicks.size() + "   RMB " + rightClicks.size(), x, y, colour);
		y += 10;

		float strength = client.player.getAttackCooldownProgress(0.0f);
		if (strength < 1.0f) {
			ctx.fill(x, y, x + 61, y + 4, 0x80000000);
			ctx.fill(x, y, x + (int) (60.0f * strength), y + 4, 0xFF5FD75F);
			y += 6;
		}

		String builderStatus = AutoBuilder.statusLine();
		if (builderStatus != null) {
			ctx.drawTextWithShadow(text, builderStatus, x, y, 0xFFD75F);
		}

		drawKeystrokes(ctx, text, client);
	}

	private static void drawKeystrokes(DrawContext ctx, TextRenderer text, MinecraftClient client) {
		int size = 14;
		int gap = 2;
		int left = 4;
		int bottom = client.getWindow().getScaledHeight() - 4;

		int rowMouse = bottom - size;
		int rowAds = rowMouse - gap - size;
		int rowW = rowAds - gap - size;

		key(ctx, text, "W", left + size + gap, rowW, size, client.options.forwardKey);
		key(ctx, text, "A", left, rowAds, size, client.options.leftKey);
		key(ctx, text, "S", left + size + gap, rowAds, size, client.options.backKey);
		key(ctx, text, "D", left + 2 * (size + gap), rowAds, size, client.options.rightKey);

		int wide = size * 2 + gap;
		key(ctx, text, "LMB", left, rowMouse, wide, client.options.attackKey);
		key(ctx, text, "RMB", left + wide + gap, rowMouse, wide, client.options.useKey);
	}

	private static void key(DrawContext ctx, TextRenderer text, String label,
			int x, int y, int width, KeyBinding binding) {
		boolean down = binding.isPressed();
		ctx.fill(x, y, x + width, y + 14, down ? 0xC0FFAF3F : 0x90202020);
		int textX = x + Math.max(1, (width - label.length() * 6) / 2);
		ctx.drawTextWithShadow(text, label, textX, y + 3, down ? 0xFFFFFF : 0xBBBBBB);
	}
}
