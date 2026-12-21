package dev.optimise.ui;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import dev.optimise.config.ModConfig;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The in-mod technique guide: every category from the reference document,
 * browsable with category / entry / page controls plus a search box. The
 * content lives in assets/optimise/guide.txt and is parsed once.
 */
public class GuideScreen extends Screen {

	record Entry(String title, String body) {
	}

	record Category(String name, String desc, List<Entry> entries) {
	}

	private static List<Category> categories = List.of();

	private int catIndex;
	private int entryIndex;
	private int page;
	private EditBox search;

	public GuideScreen() {
		super(Component.literal("Optimise Guide"));
		load();
	}

	public static void load() {
		if (!categories.isEmpty()) {
			return;
		}
		List<Category> parsed = new ArrayList<>();
		try (InputStream stream = GuideScreen.class
				.getResourceAsStream("/assets/optimise/guide.txt")) {
			if (stream == null) {
				return;
			}
			String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
			Category current = null;
			Entry entry = null;
			StringBuilder body = new StringBuilder();
			for (String raw : text.split("\n")) {
				String line = raw.strip();
				if (line.startsWith("@C|")) {
					flush(parsed, current, entry, body);
					body.setLength(0);
					entry = null;
					String[] parts = line.split("\\|", 4);
					String name = parts.length > 1 ? parts[1].trim() : "?";
					String desc = parts.length > 3 ? parts[3].trim() : "";
					current = new Category(name, desc, new ArrayList<>());
				} else if (line.startsWith("@E|")) {
					flush(parsed, current, entry, body);
					body.setLength(0);
					String title = line.substring(3).strip();
					entry = new Entry(title, "");
				} else if (current != null && !line.isEmpty()) {
					if (body.length() > 0) {
						body.append(' ');
					}
					body.append(line);
				}
			}
			flush(parsed, current, entry, body);
		} catch (Exception ignored) {
			// a broken guide file just shows an empty screen
		}
		categories = parsed;
	}

	private static void flush(List<Category> parsed, Category current, Entry entry,
			StringBuilder body) {
		if (current == null || entry == null) {
			return;
		}
		((List<Entry>) current.entries()).add(new Entry(entry.title(), body.toString().strip()));
	}

	/** Called from ScreenEvents.AFTER_INIT for this screen instance. */
	public void buildWidgets() {
		Screens.getWidgets(this).clear();
		int pw = panelWidth();
		int px = panelX();
		int py = panelY();
		int ph = panelHeight();

		int bx = px + 10;
		int by = py + ph - 24;
		String[][] nav = {
				{ "<cat", "catIndex", "-1" },
				{ "cat>", "catIndex", "1" },
				{ "<entry", "entryIndex", "-1" },
				{ "entry>", "entryIndex", "1" },
				{ "<page", "page", "-1" },
				{ "page>", "page", "1" }
		};
		for (String[] item : nav) {
			final String field = item[1];
			final int delta = Integer.parseInt(item[2]);
			Button button = Button.builder(Component.literal(item[0]), b -> {
				step(field, delta);
				ModConfig.save();
			}).bounds(bx, by, 52, 16).build();
			bx += 56;
			Screens.getWidgets(this).add(button);
		}
		Button back = Button.builder(Component.literal("Back"), b -> Minecraft.getInstance()
				.gui.setScreen(new OptimiseScreen())).bounds(px + pw - 70, by, 60, 16).build();
		Screens.getWidgets(this).add(back);

		search = new EditBox(Minecraft.getInstance().font, px + pw - 150, py + 6, 110, 14,
				Component.literal("search"));
		search.setValue("");
		search.setResponder(value -> {
		});
		Screens.getWidgets(this).add(search);
		Button find = Button.builder(Component.literal("Find"), b -> findNext())
				.bounds(px + pw - 36, py + 6, 30, 14).build();
		Screens.getWidgets(this).add(find);
	}

	private void step(String field, int delta) {
		if (categories.isEmpty()) {
			return;
		}
		if (field.equals("catIndex")) {
			catIndex = Math.floorMod(catIndex + delta, categories.size());
			entryIndex = 0;
		} else if (field.equals("entryIndex")) {
			int size = categories.get(catIndex).entries().size();
			if (size > 0) {
				entryIndex = Math.floorMod(entryIndex + delta, size);
			}
		} else if (field.equals("page")) {
			page = Math.max(0, page + delta);
		}
	}

	private void findNext() {
		if (search == null || categories.isEmpty()) {
			return;
		}
		String query = search.getValue().strip().toLowerCase(Locale.ROOT);
		if (query.isEmpty()) {
			return;
		}
		int cats = categories.size();
		for (int c = 0; c < cats; c++) {
			Category category = categories.get((catIndex + c) % cats);
			int entries = category.entries().size();
			int startEntry = c == 0 ? entryIndex + 1 : 0;
			for (int e = startEntry; e < entries; e++) {
				Entry entry = category.entries().get(e);
				if (entry.title().toLowerCase(Locale.ROOT).contains(query)
						|| entry.body().toLowerCase(Locale.ROOT).contains(query)) {
					catIndex = (catIndex + c) % cats;
					entryIndex = e;
					page = 0;
					return;
				}
			}
		}
	}

	private List<String> currentLines() {
		List<String> lines = new ArrayList<>();
		if (categories.isEmpty()) {
			return lines;
		}
		Category category = categories.get(catIndex);
		if (category.entries().isEmpty()) {
			return lines;
		}
		Entry entry = category.entries()
				.get(Math.min(entryIndex, category.entries().size() - 1));
		Font font = Minecraft.getInstance().font;
		int maxWidth = panelWidth() - 24;
		for (String paragraph : (entry.title() + " :: " + entry.body()).split("(?= :: )")) {
			String[] words = paragraph.split(" ");
			StringBuilder line = new StringBuilder();
			for (String word : words) {
				if (font.width(line + word) > maxWidth && line.length() > 0) {
					lines.add(line.toString());
					line.setLength(0);
				}
				if (line.length() > 0) {
					line.append(' ');
				}
				line.append(word);
			}
			if (line.length() > 0) {
				lines.add(line.toString());
			}
		}
		return lines;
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
		graphics.drawString(font, "OPTIMISE GUIDE", px + 10, py + 7, 0xFFE8EEF5, true);

		if (categories.isEmpty()) {
			graphics.drawString(font, "guide.txt not found", px + 12, py + 40, 0xFFFF8888,
					false);
			super.extractRenderState(graphics, mouseX, mouseY, partialTick);
			return;
		}
		Category category = categories.get(catIndex);
		String header = category.name() + "  ("
				+ (entryIndex + 1) + "/" + category.entries().size() + ")";
		graphics.drawString(font, header, px + 12, py + 28, 0xFFFFCC88, false);
		if (!category.desc().isEmpty()) {
			graphics.drawString(font, wrapFirst(font, category.desc(), pw - 24), px + 12,
					py + 40, 0xFF8FA3B8, false);
		}

		List<String> lines = currentLines();
		int perPage = Math.max(4, (ph - 96) / 10);
		int start = page * perPage;
		int y = py + 58;
		for (int i = start; i < Math.min(lines.size(), start + perPage); i++) {
			graphics.drawString(font, lines.get(i), px + 12, y, 0xFFD8DEE8, false);
			y += 10;
		}
		int pages = Math.max(1, (lines.size() + perPage - 1) / perPage);
		if (page >= pages) {
			page = pages - 1;
		}
		String pageLabel = "page " + (page + 1) + "/" + pages;
		graphics.drawString(font, pageLabel, px + pw - 10 - font.width(pageLabel), py + 28,
				0xFF8FA3B8, false);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	private static String wrapFirst(Font font, String text, int maxWidth) {
		if (font.width(text) <= maxWidth) {
			return text;
		}
		String[] words = text.split(" ");
		StringBuilder line = new StringBuilder();
		for (String word : words) {
			if (font.width(line + word) > maxWidth && line.length() > 0) {
				break;
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		return line.toString();
	}

	private int panelWidth() {
		return Math.min(460, this.width - 20);
	}

	private int panelHeight() {
		return Math.min(300, this.height - 30);
	}

	private int panelX() {
		return (this.width - panelWidth()) / 2;
	}

	private int panelY() {
		return (this.height - panelHeight()) / 2;
	}
}
