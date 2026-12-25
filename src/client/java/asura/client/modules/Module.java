package asura.client.modules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import asura.client.bind.Bind;
import asura.client.config.ConfigManager;
import asura.client.modules.setting.Setting;
import net.minecraft.client.Minecraft;

public abstract class Module {
	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting<?>> settings = new ArrayList<>();
	public final Bind bind = new Bind();
	public boolean enabled;
	public boolean expanded;
	public float toggleAnim;
	public float expandAnim;
	public float hoverAnim;
	public boolean shown;
	public float appear;
	public float delay;

	protected final Minecraft mc = Minecraft.getInstance();

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultEnabled();
		this.toggleAnim = this.enabled ? 1f : 0f;
	}

	protected boolean defaultEnabled() {
		return false;
	}

	protected final <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	protected final <S extends Setting<?>> S add(S setting, BooleanSupplier visibility) {
		setting.setVisibility(visibility);
		settings.add(setting);
		return setting;
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	public final void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}
		enabled = value;
		if (value) {
			onEnable();
		} else {
			onDisable();
		}
		ConfigManager.markDirty();
	}

	public final void setExpanded(boolean value) {
		if (expanded == value) {
			return;
		}
		expanded = value;
		ConfigManager.markDirty();
	}

	public void resetToDefaults() {
		setEnabled(defaultEnabled());
		setExpanded(false);
		bind.clear();
		bind.setMode(Bind.Mode.TOGGLE);
		for (Setting<?> setting : settings) {
			setting.reset();
		}
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	protected void onTick() {
	}

	final void tick() {
		if (enabled) {
			onTick();
		}
	}
}
