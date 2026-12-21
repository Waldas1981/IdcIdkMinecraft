package dev.optimise.features;

import java.util.ArrayList;
import java.util.List;

import dev.optimise.config.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;

/**
 * Draws a box around nearby players that is visible through walls.
 * Rendered from WorldRenderEvents.AFTER_ENTITIES so it sits on top of the world.
 */
public final class PlayerEsp {

	private static boolean enabled = ModConfig.espEnabled;

	private PlayerEsp() {
	}

	public static void toggle() {
		enabled = !enabled;
	}

	public static void onWorldRender(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (!enabled || client.player == null || client.world == null || context.matrixStack() == null) {
			return;
		}

		var player = client.player;
		double range = ModConfig.espRange;
		Box area = new Box(
				player.getX() - range, player.getY() - range, player.getZ() - range,
				player.getX() + range, player.getY() + range, player.getZ() + range);

		List<PlayerEntity> targets = new ArrayList<>();
		for (Entity entity : client.world.getOtherEntities(player, area)) {
			if (entity instanceof PlayerEntity other && other != player) {
				targets.add(other);
			}
		}
		if (targets.isEmpty()) {
			return;
		}

		Vec3d cameraPos = context.camera().getPos();
		MatrixStack matrices = context.matrixStack();
		matrices.push();
		matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

		// depth test off so the boxes show through terrain, then put it back exactly
		// as we found it (vanilla caches GL state, so we restore rather than assume)
		boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		if (depthWasOn) {
			GL11.glDisable(GL11.GL_DEPTH_TEST);
		}
		RenderSystem.depthMask(false);
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);

		BufferBuilder buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
		Matrix4f matrix = matrices.peek().getPositionMatrix();

		int r = (ModConfig.espColour >> 16) & 0xFF;
		int g = (ModConfig.espColour >> 8) & 0xFF;
		int b = ModConfig.espColour & 0xFF;

		for (PlayerEntity target : targets) {
			double half = target.getWidth() / 2.0 + 0.05;
			double x1 = target.getX() - half;
			double x2 = target.getX() + half;
			double y1 = target.getY() - 0.05;
			double y2 = target.getY() + target.getHeight() + 0.05;
			double z1 = target.getZ() - half;
			double z2 = target.getZ() + half;

			edge(buffer, matrix, x1, y1, z1, x2, y1, z1, r, g, b);
			edge(buffer, matrix, x1, y1, z2, x2, y1, z2, r, g, b);
			edge(buffer, matrix, x1, y2, z1, x2, y2, z1, r, g, b);
			edge(buffer, matrix, x1, y2, z2, x2, y2, z2, r, g, b);

			edge(buffer, matrix, x1, y1, z1, x1, y1, z2, r, g, b);
			edge(buffer, matrix, x2, y1, z1, x2, y1, z2, r, g, b);
			edge(buffer, matrix, x1, y2, z1, x1, y2, z2, r, g, b);
			edge(buffer, matrix, x2, y2, z1, x2, y2, z2, r, g, b);

			edge(buffer, matrix, x1, y1, z1, x1, y2, z1, r, g, b);
			edge(buffer, matrix, x2, y1, z1, x2, y2, z1, r, g, b);
			edge(buffer, matrix, x1, y1, z2, x1, y2, z2, r, g, b);
			edge(buffer, matrix, x2, y1, z2, x2, y2, z2, r, g, b);
		}

		BufferRenderer.drawWithGlobalProgram(buffer.end());

		RenderSystem.depthMask(true);
		if (depthWasOn) {
			GL11.glEnable(GL11.GL_DEPTH_TEST);
		}
		matrices.pop();
	}

	private static void edge(BufferBuilder buffer, Matrix4f matrix,
			double x1, double y1, double z1, double x2, double y2, double z2,
			int r, int g, int b) {
		buffer.vertex(matrix, (float) x1, (float) y1, (float) z1).color(r, g, b, 255).next();
		buffer.vertex(matrix, (float) x2, (float) y2, (float) z2).color(r, g, b, 255).next();
	}
}
