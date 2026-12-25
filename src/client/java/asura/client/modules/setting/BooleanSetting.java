package asura.client.modules.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BooleanSetting extends Setting<Boolean> {
	public final boolean defaultValue;

	public BooleanSetting(String name, boolean value) {
		super(name, value);
		this.defaultValue = value;
		anim = value ? 1f : 0f;
	}

	public void set(boolean v) {
		if (value != v) {
			value = v;
			changed();
		}
	}

	public void toggle() {
		value = !value;
		changed();
	}

	@Override
	public void reset() {
		set(defaultValue);
	}

	@Override
	public JsonElement serialize() {
		return new JsonPrimitive(value);
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
			set(element.getAsBoolean());
		}
	}
}
