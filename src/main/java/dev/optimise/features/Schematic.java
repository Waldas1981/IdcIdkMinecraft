package dev.optimise.features;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * Tiny text format: one block per line, "x y z" relative to the block the
 * player is standing on. Comments start with #. Block ids in a 4th column are
 * read but ignored for now (todo: per-block materials) - whatever is in the
 * hotbar gets placed.
 *
 * A small example hut is generated into config/optimise_schematic.txt on the
 * first run so there is something to build straight away.
 */
public final class Schematic {

	private static List<int[]> cache;

	private Schematic() {
	}

	public static List<int[]> load() {
		if (cache != null) {
			return cache;
		}

		File file = new File("config/optimise_schematic.txt");
		if (!file.exists()) {
			writeDefault(file);
		}

		List<int[]> out = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
			String line;
			while ((line = reader.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				String[] parts = line.split("[\\s,]+");
				if (parts.length < 3) {
					continue;
				}
				try {
					out.add(new int[] {
							Integer.parseInt(parts[0]),
							Integer.parseInt(parts[1]),
							Integer.parseInt(parts[2])
					});
				} catch (NumberFormatException ignored) {
					// skip junk lines rather than failing the whole file
				}
			}
		} catch (Exception e) {
			System.err.println("[optimise] could not read schematic: " + e);
		}

		if (out.isEmpty()) {
			out.add(new int[] {0, 0, 0});
		}
		cache = out;
		return cache;
	}

	private static void writeDefault(File file) {
		try {
			//noinspection ResultOfMethodCallIgnored
			file.getParentFile().mkdirs();
			try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
				writer.println("# Optimise schematic");
				writer.println("# one block per line: x y z, relative to the block you stand on");
				writer.println("# a 4th column would be a block id (not used yet)");
				writer.println("# the builder takes the material from your hotbar");
				writer.println();

				writer.println("# 5x5 floor");
				for (int x = -2; x <= 2; x++) {
					for (int z = -2; z <= 2; z++) {
						writer.println(x + " 0 " + z);
					}
				}

				writer.println();
				writer.println("# two high walls with a doorway on the north side");
				for (int y = 1; y <= 2; y++) {
					for (int x = -2; x <= 2; x++) {
						for (int z = -2; z <= 2; z++) {
							boolean edge = x == -2 || x == 2 || z == -2 || z == 2;
							boolean doorway = z == -2 && x == 0;
							if (edge && !doorway) {
								writer.println(x + " " + y + " " + z);
							}
						}
					}
				}
			}
		} catch (Exception e) {
			System.err.println("[optimise] could not write default schematic: " + e);
		}
	}
}
