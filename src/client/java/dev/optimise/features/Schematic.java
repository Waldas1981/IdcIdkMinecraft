package dev.optimise.features;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import dev.optimise.OptimiseMod;
import net.minecraft.core.BlockPos;

/**
 * Reads "x y z block" lines. Blank lines and lines starting with '#' are
 * skipped; the first other line is treated as the structure name.
 */
public final class Schematic {

	private Schematic() {
	}

	public static List<BlockPos> load() {
		List<BlockPos> result = new ArrayList<>();
		Path file = Path.of("config", "optimise_schematic.txt");
		if (!Files.exists(file)) {
			return result;
		}
		boolean first = true;
		try {
			for (String line : Files.readAllLines(file)) {
				String trimmed = line.trim();
				if (trimmed.isEmpty() || trimmed.startsWith("#")) {
					continue;
				}
				String[] parts = trimmed.split("\\s+");
				if (parts.length < 3) {
					continue;
				}
				if (first && parts.length == 1) {
					first = false; // structure name line
					continue;
				}
				first = false;
				try {
					result.add(new BlockPos(
							Integer.parseInt(parts[0]),
							Integer.parseInt(parts[1]),
							Integer.parseInt(parts[2])));
				} catch (NumberFormatException ignored) {
					// name or malformed line - skip it
				}
			}
		} catch (IOException e) {
			OptimiseMod.LOGGER.warn("Could not read schematic", e);
		}
		return result;
	}
}
