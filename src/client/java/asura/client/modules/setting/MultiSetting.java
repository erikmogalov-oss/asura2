package asura.client.modules.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class MultiSetting extends Setting<Set<String>> {
	public final List<String> options;
	public final List<String> defaults;
	public final float[] anims;

	public MultiSetting(String name, List<String> defaults, String... options) {
		super(name, new LinkedHashSet<>());
		this.options = List.of(options);
		this.defaults = List.copyOf(defaults);
		this.anims = new float[options.length];
		for (int i = 0; i < options.length; i++) {
			if (defaults.contains(options[i])) {
				value.add(options[i]);
				anims[i] = 1f;
			}
		}
	}

	@Override
	public Set<String> get() {
		return Collections.unmodifiableSet(value);
	}

	public boolean isSelected(int index) {
		return value.contains(options.get(index));
	}

	public boolean isSelected(String option) {
		return value.contains(option);
	}

	public void toggle(int index) {
		String option = options.get(index);
		if (!value.remove(option)) {
			value.add(option);
		}
		changed();
	}

	public void setSelected(Collection<String> selected) {
		Set<String> next = new LinkedHashSet<>();
		if (selected != null) {
			for (String option : options) {
				if (selected.contains(option)) {
					next.add(option);
				}
			}
		}
		if (!value.equals(next)) {
			value.clear();
			value.addAll(next);
			changed();
		}
	}

	public int count() {
		return value.size();
	}

	@Override
	public void reset() {
		setSelected(defaults);
	}

	@Override
	public JsonElement serialize() {
		JsonArray array = new JsonArray();
		for (String option : options) {
			if (value.contains(option)) {
				array.add(option);
			}
		}
		return array;
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element != null && element.isJsonArray()) {
			Set<String> next = new LinkedHashSet<>();
			for (JsonElement item : element.getAsJsonArray()) {
				if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString()) {
					next.add(item.getAsString());
				}
			}
			setSelected(next);
		}
	}
}
