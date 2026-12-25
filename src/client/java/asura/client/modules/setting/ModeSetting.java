package asura.client.modules.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;

public final class ModeSetting extends Setting<String> {
	public final List<String> modes;
	public final String defaultValue;
	private int index;

	public ModeSetting(String name, String value, String... modes) {
		super(name, value);
		this.modes = List.of(modes);
		this.index = Math.max(0, this.modes.indexOf(value));
		this.value = this.modes.get(index);
		this.defaultValue = this.value;
		anim = index;
	}

	public int index() {
		return index;
	}

	public void setIndex(int i) {
		int next = Math.floorMod(i, modes.size());
		if (index != next) {
			index = next;
			value = modes.get(index);
			changed();
		}
	}

	public void setMode(String mode) {
		if (mode == null) {
			return;
		}
		for (int i = 0; i < modes.size(); i++) {
			if (modes.get(i).equalsIgnoreCase(mode)) {
				setIndex(i);
				return;
			}
		}
	}

	public void next() {
		setIndex(index + 1);
	}

	public void prev() {
		setIndex(index - 1);
	}

	public boolean is(String mode) {
		return value.equalsIgnoreCase(mode);
	}

	@Override
	public void reset() {
		setMode(defaultValue);
	}

	@Override
	public JsonElement serialize() {
		return new JsonPrimitive(value);
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			setMode(element.getAsString());
		}
	}
}
