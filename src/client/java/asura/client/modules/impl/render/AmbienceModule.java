package asura.client.modules.impl.render;

import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.ColorSetting;
import asura.client.modules.setting.MultiSetting;
import asura.client.modules.setting.NumberSetting;
import asura.client.render.sky.SkyPreset;
import java.util.List;

public final class AmbienceModule extends Module {
	public final MultiSetting parts = add(new MultiSetting("Parts", List.of("Time", "Fog", "Sky"), "Time", "Fog", "Sky"));
	public final NumberSetting time = add(new NumberSetting("Time", 12.0, 0.0, 24.0, 0.5), () -> parts.isSelected("Time"));
	public final ColorSetting fogColor = add(new ColorSetting("Fog Color", 0x6D70F2), () -> parts.isSelected("Fog"));
	public final NumberSetting fogDistance = add(new NumberSetting("Fog Distance", 80.0, 10.0, 255.0, 5.0), () -> parts.isSelected("Fog"));

	private float skyIntensity;
	private long lastSkyNanos;

	public AmbienceModule() {
		super("Ambience", "Customizes world time, fog, and shader sky", Category.RENDER);
	}

	public static AmbienceModule instance() {
		return ModuleManager.get(AmbienceModule.class);
	}

	public boolean isTimeEnabled() {
		return enabled && parts.isSelected("Time");
	}

	public boolean isFogEnabled() {
		return enabled && parts.isSelected("Fog");
	}

	public boolean isSkyEnabled() {
		return enabled && parts.isSelected("Sky");
	}

	public SkyPreset getSkyPreset() {
		return SkyPreset.STORM;
	}

	public float getSkyTimeHours() {
		if (isTimeEnabled()) {
			return (time.getFloat() % 24.0f + 24.0f) % 24.0f;
		}
		if (mc.level != null) {
			long ticks = mc.level.getDayTime() % 24000L;
			return (ticks / 1000.0f + 6.0f) % 24.0f;
		}
		return 12.0f;
	}

	public float updateSkyIntensity() {
		long now = System.nanoTime();
		float dt = lastSkyNanos == 0L ? 0.016f : Math.clamp((now - lastSkyNanos) * 1.0e-9f, 0.0f, 0.1f);
		lastSkyNanos = now;
		float target = isSkyEnabled() ? 1.0f : 0.0f;
		if (skyIntensity < target) {
			skyIntensity = Math.min(target, skyIntensity + dt * 3.0f);
		} else if (skyIntensity > target) {
			skyIntensity = Math.max(target, skyIntensity - dt * 3.0f);
		}
		return skyIntensity;
	}

	public long dayTimeTicks() {
		float hours = (time.getFloat() % 24.0f + 24.0f) % 24.0f;
		return (long) ((hours + 18.0f) % 24.0f * 1000.0f);
	}

	@Override
	protected void onTick() {
		if (mc.level != null && isTimeEnabled()) {
			mc.level.getLevelData().setDayTime(dayTimeTicks());
		}
	}
}
