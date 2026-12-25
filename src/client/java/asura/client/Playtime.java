package asura.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class Playtime {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("asura_playtime.txt");
	private static long totalMs;
	private static long lastNs;
	private static long lastSaveNs;
	private static boolean dirty;

	private Playtime() {
	}

	public static void init() {
		try {
			if (Files.exists(FILE)) {
				totalMs = Long.parseLong(Files.readString(FILE).trim());
			}
		} catch (IOException | NumberFormatException ignored) {
		}
		lastNs = System.nanoTime();
		lastSaveNs = lastNs;
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			long now = System.nanoTime();
			long dt = Math.min((now - lastNs) / 1_000_000L, 1000L);
			lastNs = now;
			if (mc.player != null && mc.level != null) {
				totalMs += dt;
				dirty = true;
			}
			if (dirty && now - lastSaveNs > 30_000_000_000L) {
				save();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> save());
	}

	private static void save() {
		lastSaveNs = System.nanoTime();
		dirty = false;
		try {
			Files.writeString(FILE, Long.toString(totalMs));
		} catch (IOException ignored) {
		}
	}

	public static String format() {
		long s = totalMs / 1000L;
		return (s / 3600L) + "h " + String.format("%02d", (s / 60L) % 60L) + "m " + String.format("%02d", s % 60L) + "s";
	}
}
