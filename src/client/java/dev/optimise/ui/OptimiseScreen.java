package dev.optimise.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import dev.optimise.config.ModConfig;
import dev.optimise.features.AutoBuilder;
import dev.optimise.waypoints.Waypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

/**
 * The dashboard opened with the # key: five categories, one button per module,
 * live state labels. Widgets are built once per screen init through
 * ScreenEvents.AFTER_INIT; switching categories only flips visibility so no
 * widget list is mutated while a click is being handled.
 */
public class OptimiseScreen extends Screen {

	private static final String[] CATEGORIES = { "RENDER", "HUD", "PLAYER", "PVP", "BUILD" };
	private static final int PANEL_W = 350;
	private static final int PANEL_H = 244;
	private static final int ROW_H = 18;

	private static int category = 0;

	private final List<Button> tabs = new ArrayList<>();
	private final List<List<Button>> rows = new ArrayList<>();
	private final int[] rowCounts = new int[CATEGORIES.length];

	public OptimiseScreen() {
		super(Component.literal("Optimise"));
		for (int i = 0; i < CATEGORIES.length; i++) {
			rows.add(new ArrayList<>());
		}
	}

	/** Called from ScreenEvents.AFTER_INIT for this screen instance. */
	public void buildWidgets() {
		Screens.getWidgets(this).clear();
		tabs.clear();
		for (List<Button> list : rows) {
			list.clear();
		}
		java.util.Arrays.fill(rowCounts, 0);

		int px = panelX();
		int py = panelY();
		int pw = panelWidth();
		int ph = panelHeight();

		int tabWidth = (pw - 20 - 4 * (CATEGORIES.length - 1)) / CATEGORIES.length;
		for (int i = 0; i < CATEGORIES.length; i++) {
			final int index = i;
			Button tab = Button.builder(tabLabel(i), button -> {
				category = index;
				refreshVisibility();
			}).bounds(px + 10 + i * (tabWidth + 4), py + 28, tabWidth, 16).build();
			tabs.add(tab);
			Screens.getWidgets(this).add(tab);
		}

		buildRenderRows();
		buildHudRows();
		buildPlayerRows();
		buildPvpRows();
		buildBuilderRows();

		Button close = Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(px + pw - 80, py + ph - 26, 70, 16).build();
		Screens.getWidgets(this).add(close);

		refreshVisibility();
	}

	private void buildRenderRows() {
		toggle(0, "Player ESP", () -> ModConfig.espPlayers, v -> ModConfig.espPlayers = v);
		toggle(0, "Hostile ESP", () -> ModConfig.espHostile, v -> ModConfig.espHostile = v);
		toggle(0, "Passive ESP", () -> ModConfig.espPassive, v -> ModConfig.espPassive = v);
		toggle(0, "Item ESP", () -> ModConfig.espItems, v -> ModConfig.espItems = v);
		toggle(0, "Container ESP", () -> ModConfig.espContainers, v -> ModConfig.espContainers = v);
		toggle(0, "Waypoints", () -> ModConfig.espWaypoints, v -> ModConfig.espWaypoints = v);
		cycle(0, "ESP range", () -> ModConfig.espRange, v -> ModConfig.espRange = v,
				new int[] { 32, 48, 64, 96 });
		cycle(0, "Container range", () -> ModConfig.containerRange,
				v -> ModConfig.containerRange = v, new int[] { 16, 24, 32, 48, 64 });
	}

	private void buildHudRows() {
		toggle(1, "Info stack (XYZ / FPS / clock)", () -> ModConfig.hudInfo,
				v -> ModConfig.hudInfo = v);
		toggle(1, "Keystrokes + CPS", () -> ModConfig.hudKeystrokes,
				v -> ModConfig.hudKeystrokes = v);
		toggle(1, "Armour + durability", () -> ModConfig.hudArmor, v -> ModConfig.hudArmor = v);
		toggle(1, "Potion effects", () -> ModConfig.hudEffects, v -> ModConfig.hudEffects = v);
		toggle(1, "Stock (totems / apples / pearls)", () -> ModConfig.hudStock,
				v -> ModConfig.hudStock = v);
		toggle(1, "Attack cooldown bar", () -> ModConfig.hudCooldown,
				v -> ModConfig.hudCooldown = v);
	}

	private void buildPlayerRows() {
		toggle(2, "Auto tool", () -> ModConfig.autoTool, v -> ModConfig.autoTool = v);
		toggle(2, "Auto sprint", () -> ModConfig.autoSprint, v -> ModConfig.autoSprint = v);
		toggle(2, "Auto eat", () -> ModConfig.autoEat, v -> ModConfig.autoEat = v);
		toggle(2, "Zoom (hold Z)", () -> ModConfig.zoomEnabled, v -> ModConfig.zoomEnabled = v);
		toggle(2, "Fullbright (gamma)", () -> ModConfig.fullbright, v -> ModConfig.fullbright = v);
	}

	private void buildPvpRows() {
		toggle(3, "Combo counter", () -> ModConfig.comboCounter,
				v -> ModConfig.comboCounter = v);
		toggle(3, "Reach display", () -> ModConfig.reachDisplay, v -> ModConfig.reachDisplay = v);
		toggle(3, "Target box", () -> ModConfig.targetBox, v -> ModConfig.targetBox = v);
		toggle(3, "Low-health warning", () -> ModConfig.lowHealthFlash,
				v -> ModConfig.lowHealthFlash = v);
	}

	private void buildBuilderRows() {
		toggle(4, "Schematic builder (B)", () -> ModConfig.builder, v -> ModConfig.builder = v);
		cycle(4, "Placement delay", () -> ModConfig.builderPacing, v -> ModConfig.builderPacing = v,
				new int[] { 1, 2, 3, 5, 8 });
		action(4, "Add waypoint here", () -> {
			var player = Minecraft.getInstance().player;
			if (player != null) {
				Waypoints.add("WP" + (Waypoints.all().size() + 1), player.blockPosition());
			}
		});
		action(4, "Remove nearest waypoint", () -> {
			var player = Minecraft.getInstance().player;
			if (player != null) {
				Waypoints.removeNearest(player.getX(), player.getY(), player.getZ());
			}
		});
		action(4, "Clear all waypoints", Waypoints::clear);
		action(4, "Reload schematic file", AutoBuilder::reload);
	}

	private void toggle(int cat, String label, BooleanSupplier get, Consumer<Boolean> set) {
		int index = rowCounts[cat]++;
		Button button = Button.builder(Component.literal(stateLabel(label, get.getAsBoolean())), buttonClicked -> {
			set.accept(!get.getAsBoolean());
			ModConfig.save();
			buttonClicked.setMessage(Component.literal(stateLabel(label, get.getAsBoolean())));
		}).bounds(rowX(), rowY(cat, index), rowWidth(), 16).build();
		addRow(cat, button);
	}

	private void cycle(int cat, String label, IntSupplier get, IntConsumer set, int[] values) {
		int index = rowCounts[cat]++;
		Button button = Button.builder(Component.literal(cycleLabel(label, get.getAsInt())), buttonClicked -> {
			int current = get.getAsInt();
			int position = 0;
			for (int i = 0; i < values.length; i++) {
				if (values[i] == current) {
					position = i;
					break;
				}
			}
			int next = values[(position + 1) % values.length];
			set.accept(next);
			ModConfig.save();
			buttonClicked.setMessage(Component.literal(cycleLabel(label, next)));
		}).bounds(rowX(), rowY(cat, index), rowWidth(), 16).build();
		addRow(cat, button);
	}

	private void action(int cat, String label, Runnable run) {
		int index = rowCounts[cat]++;
		Button button = Button.builder(Component.literal(label), buttonClicked -> run.run())
				.bounds(rowX(), rowY(cat, index), rowWidth(), 16).build();
		addRow(cat, button);
	}

	private void addRow(int cat, Button button) {
		rows.get(cat).add(button);
		Screens.getWidgets(this).add(button);
	}

	private void refreshVisibility() {
		for (int i = 0; i < tabs.size(); i++) {
			tabs.get(i).setMessage(tabLabel(i));
		}
		for (int cat = 0; cat < rows.size(); cat++) {
			boolean active = cat == category;
			for (Button button : rows.get(cat)) {
				button.visible = active;
			}
		}
	}

	private Component tabLabel(int index) {
		return Component.literal(index == category ? "[" + CATEGORIES[index] + "]"
				: CATEGORIES[index]);
	}

	private static String stateLabel(String label, boolean on) {
		return label + (on ? "   [ON]" : "   [off]");
	}

	private static String cycleLabel(String label, int value) {
		return label + "   [" + value + "]";
	}

	private int panelWidth() {
		return Math.min(PANEL_W, this.width - 20);
	}

	private int panelHeight() {
		return Math.min(PANEL_H, this.height - 30);
	}

	private int panelX() {
		return (this.width - panelWidth()) / 2;
	}

	private int panelY() {
		return (this.height - panelHeight()) / 2;
	}

	private int rowX() {
		return panelX() + 10;
	}

	private int rowWidth() {
		return panelWidth() - 20;
	}

	private int rowY(int cat, int index) {
		return panelY() + 52 + index * ROW_H;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
			float partialTick) {
		int px = panelX();
		int py = panelY();
		int pw = panelWidth();
		int ph = panelHeight();

		graphics.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, 0x66000000);
		graphics.fill(px, py, px + pw, py + ph, 0xF0161B22);
		graphics.fill(px, py, px + pw, py + 22, 0xFF1E2733);

		Font font = Minecraft.getInstance().font;
		graphics.drawString(font, "OPTIMISE", px + 10, py + 7, 0xFFE8EEF5, true);
		String categoryLabel = CATEGORIES[category] + "  -  press # or Esc to close";
		graphics.drawString(font, categoryLabel, px + pw - 10 - font.width(categoryLabel),
				py + 7, 0xFF8FA3B8, false);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}
}
