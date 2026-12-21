package dev.optimise.waypoints;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import dev.optimise.OptimiseMod;
import net.minecraft.core.BlockPos;

/**
 * Named positions stored in config/optimise_waypoints.txt, one per line:
 * name,x,y,z. The death waypoint is written automatically.
 */
public final class Waypoints {

	public record Waypoint(String name, int x, int y, int z) {

		public double distanceTo(double px, double py, double pz) {
			double dx = x + 0.5 - px;
			double dy = y + 0.5 - py;
			double dz = z + 0.5 - pz;
			return Math.sqrt(dx * dx + dy * dy + dz * dz);
		}
	}

	private static final Path FILE = Path.of("config", "optimise_waypoints.txt");
	private static final List<Waypoint> LIST = new ArrayList<>();

	private Waypoints() {
	}

	public static List<Waypoint> all() {
		return LIST;
	}

	public static void load() {
		LIST.clear();
		if (!Files.exists(FILE)) {
			return;
		}
		try {
			for (String line : Files.readAllLines(FILE)) {
				String trimmed = line.trim();
				if (trimmed.isEmpty() || trimmed.startsWith("#")) {
					continue;
				}
				String[] parts = trimmed.split(",");
				if (parts.length == 4) {
					LIST.add(new Waypoint(parts[0].trim(),
							Integer.parseInt(parts[1].trim()),
							Integer.parseInt(parts[2].trim()),
							Integer.parseInt(parts[3].trim())));
				}
			}
		} catch (IOException | NumberFormatException e) {
			OptimiseMod.LOGGER.warn("Could not read waypoints", e);
		}
	}

	public static void save() {
		StringBuilder out = new StringBuilder("# Optimise waypoints: name,x,y,z\n");
		for (Waypoint waypoint : LIST) {
			out.append(waypoint.name()).append(',').append(waypoint.x()).append(',')
					.append(waypoint.y()).append(',').append(waypoint.z()).append('\n');
		}
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, out.toString());
		} catch (IOException e) {
			OptimiseMod.LOGGER.warn("Could not write waypoints", e);
		}
	}

	public static void add(String name, BlockPos pos) {
		LIST.add(new Waypoint(name, pos.getX(), pos.getY(), pos.getZ()));
		save();
	}

	public static void removeNearest(double px, double py, double pz) {
		Waypoint nearest = nearest(px, py, pz);
		if (nearest != null) {
			LIST.remove(nearest);
			save();
		}
	}

	public static void clear() {
		LIST.clear();
		save();
	}

	public static Waypoint nearest(double px, double py, double pz) {
		Waypoint best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Waypoint waypoint : LIST) {
			double distance = waypoint.distanceTo(px, py, pz);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = waypoint;
			}
		}
		return best;
	}
}
