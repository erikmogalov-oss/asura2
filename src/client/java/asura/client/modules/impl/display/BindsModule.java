package asura.client.modules.impl.display;

import asura.client.hud.HudElement;
import asura.client.hud.HudManager;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.BooleanSetting;
import asura.client.render.font.MsdfText;
import asura.client.render.sdf.SdfRenderer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

public final class BindsModule extends Module {
	private static final String HEADER_TITLE = "Hotkeys";
	private static final String HEADER_ICON = "\uE003";

	private static final int HEADER_GLASS = 0xB808080B;
	private static final int HEADER_TINT = 0x26000000;
	private static final int HEADER_SHADOW = 0x6E000000;

	private static final int ROW_GLASS = 0x68101014;
	private static final int ROW_TINT = 0x12FFFFFF;

	private static final int TEXT = 0xFFF2F2F5;
	private static final int DIVIDER = 0x26FFFFFF;

	private static final float HEADER_H = 17.5f;
	private static final float HEADER_R = 4.5f;
	private static final float ROW_H = 13.5f;
	private static final float ROW_R = 3.5f;
	private static final float HEADER_GAP = 2f;
	private static final float ROW_GAP = 1.5f;
	private static final float PILL_GAP = 1.5f;

	private static final float HEADER_TEXT_SIZE = 7.5f;
	private static final float HEADER_ICON_SIZE = 8f;
	private static final float ROW_TEXT_SIZE = 6.2f;
	private static final float ROW_ICON_SIZE = 6.8f;
	private static final float MIN_BIND_PILL_W = 26f;

	public final BooleanSetting onlyEnabled = add(new BooleanSetting("Only Enabled", true));
	public final HudElement hud;

	public BindsModule() {
		super("Binds", "Displays active module hotkeys", Category.DISPLAY);
		this.hud = new BindsHud(this);
		HudManager.register(this.hud);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	private record RowEntry(String id, String icon, String bindLabel, String name, boolean active) {
	}

	private static final class AnimatedRow {
		RowEntry entry;
		float anim;

		AnimatedRow(RowEntry entry, float anim) {
			this.entry = entry;
			this.anim = anim;
		}
	}

	private final class BindsHud extends HudElement {
		private final Map<String, AnimatedRow> animatedRows = new LinkedHashMap<>();
		private long lastNanos = System.nanoTime();

		private BindsHud(Module module) {
			super("binds", module, 8f, 34f);
		}

		@Override
		public boolean isVisible() {
			if (!module.enabled) {
				return false;
			}
			if (mc().screen instanceof ChatScreen) {
				return true;
			}
			return hasActiveModules();
		}

		@Override
		public float width() {
			float maxW = headerWidth();
			List<RowEntry> entries = collectDisplayEntries();
			for (RowEntry entry : entries) {
				float rowW = bindPillWidth(entry.bindLabel()) + PILL_GAP + namePillWidth(entry.name());
				if (rowW > maxW) {
					maxW = rowW;
				}
			}
			for (AnimatedRow row : animatedRows.values()) {
				float rowW = bindPillWidth(row.entry.bindLabel()) + PILL_GAP + namePillWidth(row.entry.name());
				if (rowW > maxW) {
					maxW = rowW;
				}
			}
			return maxW;
		}

		@Override
		public float height() {
			float h = HEADER_H;
			float extra = 0f;
			if (!animatedRows.isEmpty()) {
				for (AnimatedRow row : animatedRows.values()) {
					if (row.anim > 0.01f) {
						extra += (ROW_H + ROW_GAP) * row.anim;
					}
				}
			} else {
				List<RowEntry> entries = collectDisplayEntries();
				if (!entries.isEmpty()) {
					extra = entries.size() * (ROW_H + ROW_GAP);
				}
			}
			if (extra > 0.01f) {
				h += HEADER_GAP + extra - ROW_GAP;
			}
			return h;
		}

		@Override
		public void render(GuiGraphics g, float x, float y, float alpha) {
			long now = System.nanoTime();
			float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
			lastNanos = now;
			float k = 1f - (float) Math.exp(-dt * 16f);

			syncRows(k);

			float hw = headerWidth();
			SdfRenderer.shadow(g, x, y, hw, HEADER_H, HEADER_R, withAlpha(HEADER_SHADOW, alpha));
			SdfRenderer.glass(g, x, y, hw, HEADER_H, HEADER_R, HEADER_GLASS, alpha);
			SdfRenderer.rect(g, x, y, hw, HEADER_H, HEADER_R, withAlpha(HEADER_TINT, alpha));

			float hMidY = y + HEADER_H / 2f;
			float hx = x + 6f;
			MsdfText.icon(g, HEADER_ICON, hx, hMidY - HEADER_ICON_SIZE / 2f, HEADER_ICON_SIZE, withAlpha(TEXT, alpha));
			hx += HEADER_ICON_SIZE + 4.5f;
			SdfRenderer.rect(g, hx - 0.4f, hMidY - 3.75f, 0.8f, 7.5f, 0.4f, withAlpha(DIVIDER, alpha));
			hx += 4.5f;
			drawCenteredText(g, HEADER_TITLE, hx, hMidY, HEADER_TEXT_SIZE, withAlpha(TEXT, alpha));

			float ry = y + HEADER_H + HEADER_GAP;
			for (AnimatedRow row : animatedRows.values()) {
				float a = row.anim;
				if (a <= 0.01f) {
					continue;
				}
				float e = 1f - (float) Math.pow(1f - a, 3);
				float rowAlpha = alpha * e;
				float drawY = ry + (e - 1f) * 4f;
				float midY = drawY + ROW_H / 2f;

				float bw = bindPillWidth(row.entry.bindLabel());
				SdfRenderer.glass(g, x, drawY, bw, ROW_H, ROW_R, ROW_GLASS, rowAlpha);
				SdfRenderer.rect(g, x, drawY, bw, ROW_H, ROW_R, withAlpha(ROW_TINT, rowAlpha));

				float cx = x + 4.5f;
				MsdfText.icon(g, row.entry.icon(), cx, midY - ROW_ICON_SIZE / 2f, ROW_ICON_SIZE, withAlpha(TEXT, rowAlpha));
				cx += ROW_ICON_SIZE + 3.5f;
				SdfRenderer.rect(g, cx - 0.4f, midY - 3f, 0.8f, 6f, 0.4f, withAlpha(DIVIDER, rowAlpha));
				cx += 3.5f;
				float keySpace = x + bw - 4.5f - cx;
				float keyW = MsdfText.width(row.entry.bindLabel(), ROW_TEXT_SIZE);
				drawCenteredText(g, row.entry.bindLabel(), cx + Math.max(0f, (keySpace - keyW) / 2f), midY, ROW_TEXT_SIZE, withAlpha(TEXT, rowAlpha));

				float nx = x + bw + PILL_GAP;
				float nw = namePillWidth(row.entry.name());
				SdfRenderer.glass(g, nx, drawY, nw, ROW_H, ROW_R, ROW_GLASS, rowAlpha);
				SdfRenderer.rect(g, nx, drawY, nw, ROW_H, ROW_R, withAlpha(ROW_TINT, rowAlpha));
				drawCenteredText(g, row.entry.name(), nx + 5f, midY, ROW_TEXT_SIZE, withAlpha(TEXT, rowAlpha));

				ry += (ROW_H + ROW_GAP) * e;
			}
		}

		private void syncRows(float k) {
			List<RowEntry> entries = collectDisplayEntries();
			Map<String, RowEntry> activeMap = new LinkedHashMap<>();
			for (RowEntry entry : entries) {
				activeMap.put(entry.id(), entry);
				AnimatedRow existing = animatedRows.get(entry.id());
				if (existing == null) {
					animatedRows.put(entry.id(), new AnimatedRow(entry, 0f));
				} else {
					existing.entry = entry;
				}
			}

			Iterator<Map.Entry<String, AnimatedRow>> it = animatedRows.entrySet().iterator();
			while (it.hasNext()) {
				Map.Entry<String, AnimatedRow> mapEntry = it.next();
				AnimatedRow row = mapEntry.getValue();
				boolean active = activeMap.containsKey(mapEntry.getKey());
				row.anim += ((active ? 1f : 0f) - row.anim) * k;
				if (!active && row.anim <= 0.01f) {
					it.remove();
				}
			}
		}

		private boolean hasActiveModules() {
			for (Module m : ModuleManager.all()) {
				if (!m.bind.isUnbound() && (!onlyEnabled.get() || m.enabled)) {
					return true;
				}
			}
			return false;
		}

		private List<RowEntry> collectDisplayEntries() {
			List<RowEntry> out = new ArrayList<>();
			for (Module m : ModuleManager.all()) {
				if (!m.bind.isUnbound() && (!onlyEnabled.get() || m.enabled)) {
					out.add(new RowEntry("mod:" + m.name, m.category.icon, m.bind.label(), m.name, true));
				}
			}
			if (out.isEmpty() && mc().screen instanceof ChatScreen) {
				out.add(new RowEntry("preview:1", Category.COMBAT.icon, "R", "Attack Aura", true));
				out.add(new RowEntry("preview:2", Category.RENDER.icon, "Z", "Tags", true));
			}
			return out;
		}

		private float headerWidth() {
			return 6f + HEADER_ICON_SIZE + 4.5f + 4.5f + MsdfText.width(HEADER_TITLE, HEADER_TEXT_SIZE) + 6.5f;
		}

		private float bindPillWidth(String bindLabel) {
			float w = 4.5f + ROW_ICON_SIZE + 3.5f + 3.5f + MsdfText.width(bindLabel, ROW_TEXT_SIZE) + 4.5f;
			return Math.max(MIN_BIND_PILL_W, w);
		}

		private float namePillWidth(String name) {
			return 5f + MsdfText.width(name, ROW_TEXT_SIZE) + 5f;
		}
	}

	private static void drawCenteredText(GuiGraphics g, String text, float x, float centerY, float size, int color) {
		MsdfText.draw(g, text, x, centerY - 0.45f * size, size, color);
	}

	private static int withAlpha(int argb, float mul) {
		int a = Math.round((argb >>> 24) * Math.max(0f, Math.min(1f, mul)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
