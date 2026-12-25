package asura.client.modules.setting;

import asura.client.config.ConfigManager;
import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
	public final String name;
	public float anim;
	public float visAnim = 1f;
	protected T value;
	private BooleanSupplier visibility = () -> true;

	protected Setting(String name, T value) {
		this.name = name;
		this.value = value;
	}

	public T get() {
		return value;
	}

	public void setVisibility(BooleanSupplier visibility) {
		this.visibility = visibility != null ? visibility : () -> true;
		this.visAnim = isVisible() ? 1f : 0f;
	}

	public boolean isVisible() {
		return visibility.getAsBoolean();
	}

	protected final void changed() {
		ConfigManager.markDirty();
	}

	public abstract void reset();

	public abstract JsonElement serialize();

	public abstract void deserialize(JsonElement element);
}
