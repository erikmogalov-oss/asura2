package asura.client.gui;

import asura.client.bind.Bind;
import asura.client.config.ConfigManager;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.BindSetting;
import asura.client.modules.setting.BooleanSetting;
import asura.client.modules.setting.ColorSetting;
import asura.client.modules.setting.ModeSetting;
import asura.client.modules.setting.MultiSetting;
import asura.client.modules.setting.NumberSetting;
import asura.client.modules.setting.Setting;
import asura.client.render.font.MsdfText;
import asura.client.render.sdf.CornerRadii;
import asura.client.render.sdf.SdfRenderer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiScreen extends Screen {
	private static final net.minecraft.resources.Identifier AVATAR = net.minecraft.resources.Identifier.fromNamespaceAndPath("asura", "textures/gui/avatar.png");

	private static final int ACCENT = 0xFF6D70F2;
	private static final int DANGER = 0xFFF25C7A;
	private static final int TEXT = 0xFFF2F2F5;
	private static final int TEXT_DIM = 0xFF8C8C94;
	private static final int TEXT_MUTED = 0xFFA9A9B1;
	private static final int PANEL = 0xD0080809;
	private static final int SIDEBAR = 0x2E000000;
	private static final int CARD = 0x0AFFFFFF;
	private static final int CARD_HOVER = 0x12FFFFFF;
	private static final int DIVIDER = 0x14FFFFFF;
	private static final int CARD_LINE = 0x12FFFFFF;
	private static final int CARD_LINE_HOVER = 0x1FFFFFFF;
	private static final int TRACK_OFF = 0x38FFFFFF;
	private static final int KNOB_OFF = 0xFFC2C2CA;

	private static final float PAD = 8f;
	private static final float GAP = 3f;
	private static final float EXTRA_BASE = 20f;
	private static final String CONFIGS_ICON = "\uE002";

	private static Category selected = Category.COMBAT;
	private static boolean configsOpen;
	private static float savedScroll;

	private final List<Card> cards = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private final List<ConfigCard> configCards = new ArrayList<>();
	private final Map<String, ConfigAnim> configAnims = new HashMap<>();
	private Row configsRow;

	private String query = "";
	private boolean searchFocused;
	private String configInput = "";
	private boolean configInputFocused;
	private Module bindingModule;
	private BindSetting bindingSetting;
	private BindSetting prevBindingSetting;

	private float scroll;
	private float scrollTarget = savedScroll;
	private float contentHeight;
	private float fade;
	private long lastNanos = System.nanoTime();
	private long lastTypeNanos;
	private long lastConfigTypeNanos;
	private float searchAnim;
	private float configInputAnim;
	private float configsBarAppear;
	private float createHover;
	private float topSaveHover;
	private float resetHover;
	private float caretX = -1f;
	private float configCaretX = -1f;
	private float selY = -1f;
	private float selAlpha = 1f;
	private float configsAnim;
	private float configsHover;
	private float alphaMul = 1f;
	private final float[] catAnim = new float[Category.values().length];
	private final float[] catHover = new float[Category.values().length];

	private NumberSetting dragging;
	private float dragX, dragW;
	private ColorSetting draggingColor;
	private int colorMode;
	private float dragRowX, dragRowAbsY, dragRowW;
	private float innerW = 160f;

	private float px, py, pw, ph, sw;
	private float cx, cy, cw, ch;

	private record Card(Module module, float x, float y, float w, float h, float toggleX, float toggleY, float chevX, float chevY) {
	}

	private record Row(Category category, float x, float y, float w, float h) {
	}

	private record ConfigCard(ConfigManager.ConfigInfo info, float x, float y, float w, float h) {
	}

	private static final class ConfigAnim {
		boolean shown;
		float appear;
		float delay;
		float hover;
		float active;
		float loadHover;
		float saveHover;
		float delHover;
	}

	public ClickGuiScreen() {
		super(Component.literal("Asura"));
		scroll = scrollTarget;
		if (!configsOpen) {
			catAnim[selected.ordinal()] = 1f;
		} else {
			configsAnim = 1f;
			ConfigManager.refreshList();
		}
		for (Module m : ModuleManager.all()) {
			m.shown = false;
			m.bind.snapAnims();
			for (Setting<?> st : m.settings) {
				st.visAnim = st.isVisible() ? 1f : 0f;
			}
		}
	}

	private void setConfigsOpen(boolean open) {
		configsOpen = open;
		configInputFocused = false;
		query = "";
		scrollTarget = 0f;
		for (Module m : ModuleManager.all()) {
			m.shown = false;
		}
		for (ConfigAnim anim : configAnims.values()) {
			anim.shown = false;
		}
		if (open) {
			configsBarAppear = 0f;
			ConfigManager.refreshList();
		}
	}

	public static Category selectedCategory() {
		return selected;
	}

	public static void setSelectedCategory(Category category) {
		if (category != null) {
			selected = category;
		}
	}

	public static float savedScroll() {
		return savedScroll;
	}

	public static void setSavedScroll(float scrollValue) {
		savedScroll = Math.max(0f, scrollValue);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
	}

	@Override
	public void onClose() {
		bindingModule = null;
		bindingSetting = null;
		savedScroll = scrollTarget;
		ConfigManager.markStateDirty();
		ConfigManager.saveIfDirty();
		super.onClose();
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		float k = 1f - (float) Math.exp(-dt * 16f);
		fade += (1f - fade) * (1f - (float) Math.exp(-dt * 12f));

		updateSettingVisibility(k);
		layout();
		if (configsOpen && query.isEmpty()) {
			updateConfigAppear(dt);
		} else {
			updateAppear(dt);
		}
		float viewH = configsOpen && query.isEmpty() ? Math.max(0f, ch - 24f) : ch;
		scrollTarget = clamp(scrollTarget, 0f, Math.max(0f, contentHeight - viewH));
		scroll += (scrollTarget - scroll) * k;

		SdfRenderer.shadow(g, px, py, pw, ph, 12f, c(0x66000000));
		SdfRenderer.glass(g, px, py, pw, ph, 12f, PANEL, fade * alphaMul);
		SdfRenderer.rect(g, px, py, sw, ph, new CornerRadii(12f, 0f, 0f, 12f), c(SIDEBAR));
		SdfRenderer.rect(g, px + sw - 0.4f, py, 0.8f, ph, 0f, c(DIVIDER));

		drawSidebar(g, mouseX, mouseY, k);
		if (configsOpen && query.isEmpty()) {
			drawConfigs(g, mouseX, mouseY, k);
		} else {
			drawContent(g, mouseX, mouseY, k);
		}
	}

	private void updateAppear(float dt) {
		java.util.Set<Module> visible = new java.util.HashSet<>();
		float delay = 0f;
		for (Card card : cards) {
			Module m = card.module();
			visible.add(m);
			if (!m.shown) {
				m.shown = true;
				m.appear = 0f;
				m.delay = delay;
				delay = Math.min(delay + 0.04f, 0.4f);
			}
			if (m.delay > 0f) {
				m.delay -= dt;
			} else {
				m.appear = Math.min(1f, m.appear + dt / 0.45f);
			}
		}
		for (Module m : ModuleManager.all()) {
			if (!visible.contains(m)) {
				m.shown = false;
			}
		}
	}

	private void updateSettingVisibility(float k) {
		float vk = Math.min(1f, k * 1.4f);
		for (Module m : ModuleManager.all()) {
			for (Setting<?> st : m.settings) {
				float target = st.isVisible() ? 1f : 0f;
				st.visAnim += (target - st.visAnim) * vk;
				if (Math.abs(target - st.visAnim) < 0.002f) {
					st.visAnim = target;
				}
			}
		}
	}

	private void updateConfigAppear(float dt) {
		configsBarAppear = Math.min(1f, configsBarAppear + dt / 0.35f);
		java.util.Set<String> visible = new java.util.HashSet<>();
		float delay = 0f;
		String active = ConfigManager.activeName();
		for (ConfigCard card : configCards) {
			String key = card.info().name().toLowerCase(Locale.ROOT);
			visible.add(key);
			ConfigAnim anim = configAnims.computeIfAbsent(key, k -> {
				ConfigAnim ca = new ConfigAnim();
				ca.active = card.info().name().equalsIgnoreCase(active) ? 1f : 0f;
				return ca;
			});
			if (!anim.shown) {
				anim.shown = true;
				anim.appear = 0f;
				anim.delay = delay;
				delay = Math.min(delay + 0.04f, 0.4f);
			}
			if (anim.delay > 0f) {
				anim.delay -= dt;
			} else {
				anim.appear = Math.min(1f, anim.appear + dt / 0.45f);
			}
		}
		configAnims.entrySet().removeIf(e -> !visible.contains(e.getKey()));
	}

	private void drawSidebar(GuiGraphics g, int mx, int my, float k) {
		MsdfText.logo(g, px + sw / 2f - 10f, py + 9f, 20f, c(ACCENT));

		float sx = px + 8f, sy = py + 38f, sbw = sw - 16f, sbh = 16f;
		boolean hover = inside(mx, my, sx, sy, sbw, sbh);
		searchAnim += ((searchFocused ? 1f : 0f) - searchAnim) * k;
		float hv = Math.max(searchAnim, hover ? 0.5f : 0f);
		SdfRenderer.rect(g, sx, sy, sbw, sbh, 5f, c(lerp(0x18FFFFFF, 0x2CFFFFFF, hv)));
		SdfRenderer.outline(g, sx, sy, sbw, sbh, 5f, c(lerp(CARD_LINE, withAlpha(ACCENT, 0.85f), searchAnim)));
		String clipped = query;
		while (clipped.length() > 1 && MsdfText.width(clipped, 7f) > sbw - 26f) {
			clipped = clipped.substring(1);
		}
		float tx = sx + 7f;
		if (query.isEmpty()) {
			text(g, "Search", tx + 3f * searchAnim, sy + 8f, 7f, c(withAlpha(TEXT_MUTED, 1f - 0.6f * searchAnim)));
		} else {
			text(g, clipped, tx, sy + 8f, 7f, c(TEXT));
		}
		float caretTarget = tx + 0.5f + (query.isEmpty() ? 0f : MsdfText.width(clipped, 7f));
		caretX = caretX < 0f ? caretTarget : caretX + (caretTarget - caretX) * Math.min(1f, k * 1.6f);
		float since = (System.nanoTime() - lastTypeNanos) / 1e9f;
		float blink = since < 0.6f ? 1f : 0.5f + 0.5f * (float) Math.cos((since - 0.6f) * 6.2832f * 1.1f);
		if (searchAnim > 0.02f) {
			SdfRenderer.rect(g, caretX, sy + 4f, 0.8f, 8f, 0.4f, c(withAlpha(TEXT, blink * searchAnim)));
		}
		MsdfText.icon(g, "\uE004", sx + sbw - 13f, sy + sbh / 2f - 4f, 8f, c(lerp(TEXT_MUTED, ACCENT, searchAnim)));

		float y = py + 62f;
		String group = "";
		rows.clear();
		for (Category cat : Category.values()) {
			if (!cat.group.equals(group)) {
				group = cat.group;
				text(g, group, px + 11f, y + 6f, 6.5f, c(0xFF5F5F66));
				y += 12f;
			}
			rows.add(new Row(cat, px + 6f, y, sw - 12f, 16f));
			y += 18f;
		}
		configsRow = new Row(null, px + 6f, y, sw - 12f, 16f);

		Row target = null;
		if (configsOpen) {
			target = configsRow;
		} else {
			for (Row r : rows) {
				if (r.category() == selected) {
					target = r;
				}
			}
		}
		selAlpha += ((query.isEmpty() ? 1f : 0f) - selAlpha) * k;
		if (target != null) {
			selY = selY < 0f ? target.y() : selY + (target.y() - selY) * k;
			if (selAlpha > 0.01f) {
				SdfRenderer.rect(g, target.x(), selY, target.w(), target.h(), 4.5f, c(withAlpha(0x1CFFFFFF, selAlpha)));
				SdfRenderer.outline(g, target.x(), selY, target.w(), target.h(), 4.5f, c(withAlpha(CARD_LINE_HOVER, selAlpha)));
			}
		}
		for (Row r : rows) {
			Category cat = r.category();
			int i = cat.ordinal();
			boolean activeRow = !configsOpen && cat == selected && query.isEmpty();
			boolean hovRow = inside(mx, my, r.x(), r.y(), r.w(), r.h());
			catAnim[i] += ((activeRow ? 1f : 0f) - catAnim[i]) * k;
			catHover[i] += ((hovRow && !activeRow ? 1f : 0f) - catHover[i]) * k;
			float a = catAnim[i];
			float h = catHover[i];
			MsdfText.icon(g, cat.icon, r.x() + 7f, r.y() + r.h() / 2f - 4f, 8f, c(lerp(lerp(TEXT_DIM, TEXT_MUTED, h), ACCENT, a)));
			text(g, cat.title, r.x() + 21f + a * 1.5f + h * 0.7f, r.y() + r.h() / 2f, 7f, c(lerp(lerp(TEXT_MUTED, TEXT, h * 0.6f), TEXT, a)));
		}

		boolean activeCfg = configsOpen && query.isEmpty();
		boolean hovCfg = inside(mx, my, configsRow.x(), configsRow.y(), configsRow.w(), configsRow.h());
		configsAnim += ((activeCfg ? 1f : 0f) - configsAnim) * k;
		configsHover += ((hovCfg && !activeCfg ? 1f : 0f) - configsHover) * k;
		MsdfText.icon(g, CONFIGS_ICON, configsRow.x() + 7f, configsRow.y() + configsRow.h() / 2f - 4f, 8f, c(lerp(lerp(TEXT_DIM, TEXT_MUTED, configsHover), ACCENT, configsAnim)));
		text(g, "Configs", configsRow.x() + 21f + configsAnim * 1.5f + configsHover * 0.7f, configsRow.y() + configsRow.h() / 2f, 7f, c(lerp(lerp(TEXT_MUTED, TEXT, configsHover * 0.6f), TEXT, configsAnim)));

		float fy = py + ph - 34f;
		g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, AVATAR, Math.round(px + 9f), Math.round(fy + 8f), 0f, 0f, 18, 18, 96, 96, 96, 96);
		String user = mc().getUser().getName();
		text(g, user, px + 32f, fy + 13.5f, 7f, c(TEXT));
		text(g, "Total: " + asura.client.Playtime.format(), px + 32f, fy + 21f, 6f, c(TEXT_DIM));
	}

	private void drawConfigs(GuiGraphics g, int mx, int my, float k) {
		float topE = 1f - (float) Math.pow(1f - configsBarAppear, 3);
		alphaMul = topE;
		float ix = cx, iy = cy + (topE - 1f) * 10f, iw = cw - 126f, ih = 18f;
		boolean hoverIn = inside(mx, my, ix, cy, iw, ih);
		configInputAnim += ((configInputFocused ? 1f : 0f) - configInputAnim) * k;
		float hv = Math.max(configInputAnim, hoverIn ? 0.5f : 0f);
		SdfRenderer.rect(g, ix, iy, iw, ih, 5f, c(lerp(0x18FFFFFF, 0x2CFFFFFF, hv)));
		SdfRenderer.outline(g, ix, iy, iw, ih, 5f, c(lerp(CARD_LINE, withAlpha(ACCENT, 0.85f), configInputAnim)));
		String clipped = configInput;
		while (clipped.length() > 1 && MsdfText.width(clipped, 7f) > iw - 14f) {
			clipped = clipped.substring(1);
		}
		float tx = ix + 7f;
		if (configInput.isEmpty()) {
			text(g, "New config name...", tx + 2f * configInputAnim, iy + 9f, 7f, c(withAlpha(TEXT_MUTED, 1f - 0.55f * configInputAnim)));
		} else {
			text(g, clipped, tx, iy + 9f, 7f, c(TEXT));
		}
		float caretTarget = tx + 0.5f + (configInput.isEmpty() ? 0f : MsdfText.width(clipped, 7f));
		configCaretX = configCaretX < 0f ? caretTarget : configCaretX + (caretTarget - configCaretX) * Math.min(1f, k * 1.6f);
		float since = (System.nanoTime() - lastConfigTypeNanos) / 1e9f;
		float blink = since < 0.6f ? 1f : 0.5f + 0.5f * (float) Math.cos((since - 0.6f) * 6.2832f * 1.1f);
		if (configInputAnim > 0.02f) {
			SdfRenderer.rect(g, configCaretX, iy + 5f, 0.8f, 8f, 0.4f, c(withAlpha(TEXT, blink * configInputAnim)));
		}

		float createX = ix + iw + 4f, createW = 46f;
		createHover += ((inside(mx, my, createX, cy, createW, ih) ? 1f : 0f) - createHover) * k;
		SdfRenderer.rect(g, createX, iy, createW, ih, 5f, c(withAlpha(ACCENT, 0.78f + 0.20f * createHover)));
		textMid(g, "Create", createX + createW / 2f, iy + 9f, 6.5f, c(0xFFFFFFFF));

		float saveX = createX + createW + 4f, saveW = 34f;
		topSaveHover += ((inside(mx, my, saveX, cy, saveW, ih) ? 1f : 0f) - topSaveHover) * k;
		SdfRenderer.rect(g, saveX, iy, saveW, ih, 5f, c(lerp(CARD, CARD_HOVER, topSaveHover)));
		SdfRenderer.outline(g, saveX, iy, saveW, ih, 5f, c(lerp(CARD_LINE, CARD_LINE_HOVER, topSaveHover)));
		textMid(g, "Save", saveX + saveW / 2f, iy + 9f, 6.5f, c(lerp(TEXT, 0xFFFFFFFF, topSaveHover)));

		float resetX = saveX + saveW + 4f, resetW = 34f;
		resetHover += ((inside(mx, my, resetX, cy, resetW, ih) ? 1f : 0f) - resetHover) * k;
		SdfRenderer.rect(g, resetX, iy, resetW, ih, 5f, c(lerp(CARD, CARD_HOVER, resetHover)));
		SdfRenderer.outline(g, resetX, iy, resetW, ih, 5f, c(lerp(CARD_LINE, CARD_LINE_HOVER, resetHover)));
		textMid(g, "Reset", resetX + resetW / 2f, iy + 9f, 6.5f, c(lerp(TEXT_MUTED, TEXT, resetHover)));
		alphaMul = 1f;

		float listY = cy + 24f;
		float listH = Math.max(0f, ch - 24f);
		g.enableScissor((int) Math.floor(cx), (int) Math.floor(listY), (int) Math.ceil(cx + cw), (int) Math.ceil(listY + listH));
		boolean inView = inside(mx, my, cx, listY, cw, listH);
		String active = ConfigManager.activeName();

		for (ConfigCard card : configCards) {
			ConfigManager.ConfigInfo info = card.info();
			ConfigAnim anim = configAnims.get(info.name().toLowerCase(Locale.ROOT));
			float e = anim == null ? 1f : 1f - (float) Math.pow(1f - anim.appear, 3);
			if (e <= 0.001f) {
				continue;
			}
			alphaMul = e;
			float y = card.y() - scroll + (e - 1f) * 18f;
			if (y + card.h() < listY - 2f || y > listY + listH + 2f) {
				continue;
			}
			boolean isActive = info.name().equalsIgnoreCase(active);
			boolean hover = inView && inside(mx, my, card.x(), y, card.w(), card.h());
			if (anim != null) {
				anim.hover += ((hover ? 1f : 0f) - anim.hover) * k;
				anim.active += ((isActive ? 1f : 0f) - anim.active) * k;
			}
			float hov = anim == null ? (hover ? 1f : 0f) : anim.hover;
			float act = anim == null ? (isActive ? 1f : 0f) : anim.active;

			SdfRenderer.rect(g, card.x(), y, card.w(), card.h(), 6f, c(lerp(CARD, CARD_HOVER, hov)));
			SdfRenderer.outline(g, card.x(), y, card.w(), card.h(), 6f, c(lerp(lerp(CARD_LINE, CARD_LINE_HOVER, hov), withAlpha(ACCENT, 0.72f), act)));

			float tx2 = card.x() + 8f;
			text(g, info.name(), tx2, y + 10.5f, 7.5f, c(lerp(TEXT, 0xFFFFFFFF, act)));
			if (act > 0.02f) {
				float bw = MsdfText.width("Active", 5.5f) + 8f;
				float bxBadge = card.x() + card.w() - 8f - bw + (1f - act) * 4f;
				SdfRenderer.rect(g, bxBadge, y + 5.5f, bw, 10f, 3.5f, c(withAlpha(ACCENT, 0.28f * act)));
				SdfRenderer.outline(g, bxBadge, y + 5.5f, bw, 10f, 3.5f, c(withAlpha(ACCENT, 0.7f * act)));
				textMid(g, "Active", bxBadge + bw / 2f, y + 10.5f, 5.5f, c(withAlpha(0xFFFFFFFF, act)));
			}

			String summary = info.enabledCount() + " enabled, " + info.bindCount() + " binds";
			text(g, summary, tx2, y + 20.5f, 6f, c(TEXT_DIM));

			float btnY = y + 27f;
			float btnH = 11.5f;
			float btnW = (card.w() - 16f - 6f) / 3f;

			boolean hLoad = inView && inside(mx, my, tx2, btnY, btnW, btnH);
			float lh = anim == null ? (hLoad ? 1f : 0f) : (anim.loadHover += ((hLoad ? 1f : 0f) - anim.loadHover) * k);
			float loadBase = 0.45f - 0.25f * act;
			SdfRenderer.rect(g, tx2, btnY, btnW, btnH, 3.5f, c(withAlpha(ACCENT, loadBase + (0.85f - loadBase) * lh)));
			textMid(g, isActive ? "Reload" : "Load", tx2 + btnW / 2f, btnY + btnH / 2f, 6f, c(0xFFFFFFFF));

			float bx2 = tx2 + btnW + 3f;
			boolean hSave = inView && inside(mx, my, bx2, btnY, btnW, btnH);
			float sh = anim == null ? (hSave ? 1f : 0f) : (anim.saveHover += ((hSave ? 1f : 0f) - anim.saveHover) * k);
			SdfRenderer.rect(g, bx2, btnY, btnW, btnH, 3.5f, c(withAlpha(0xFFFFFFFF, 0.09f + 0.08f * sh)));
			textMid(g, "Save", bx2 + btnW / 2f, btnY + btnH / 2f, 6f, c(lerp(TEXT, 0xFFFFFFFF, sh)));

			float bx3 = bx2 + btnW + 3f;
			boolean hDel = inView && inside(mx, my, bx3, btnY, btnW, btnH);
			float dh = anim == null ? (hDel ? 1f : 0f) : (anim.delHover += ((hDel ? 1f : 0f) - anim.delHover) * k);
			SdfRenderer.rect(g, bx3, btnY, btnW, btnH, 3.5f, c(withAlpha(DANGER, 0.14f + 0.24f * dh)));
			textMid(g, "Del", bx3 + btnW / 2f, btnY + btnH / 2f, 6f, c(lerp(DANGER, 0xFFFFFFFF, dh)));
		}
		alphaMul = 1f;
		g.disableScissor();

		if (contentHeight > listH + 0.5f) {
			float th = Math.max(16f, listH * listH / contentHeight);
			float ty = listY + (listH - th) * (scroll / (contentHeight - listH));
			SdfRenderer.rect(g, cx + cw + 1.5f, ty, 1.5f, th, 0.75f, c(0x30FFFFFF));
		}
	}

	private void drawContent(GuiGraphics g, int mx, int my, float k) {
		g.enableScissor((int) Math.floor(cx), (int) Math.floor(cy), (int) Math.ceil(cx + cw), (int) Math.ceil(cy + ch));
		boolean inView = inside(mx, my, cx, cy, cw, ch);
		for (Card card : cards) {
			Module m = card.module();
			float e = 1f - (float) Math.pow(1f - m.appear, 3);
			if (e <= 0.001f) {
				continue;
			}
			alphaMul = e;
			float y = card.y() - scroll + (e - 1f) * 18f;
			if (y + card.h() < cy - 2f || y > cy + ch + 2f) {
				continue;
			}
			boolean hover = inView && inside(mx, my, card.x(), y, card.w(), card.h());
			m.hoverAnim += ((hover ? 1f : 0f) - m.hoverAnim) * k;
			m.toggleAnim += ((m.enabled ? 1f : 0f) - m.toggleAnim) * k;

			SdfRenderer.rect(g, card.x(), y, card.w(), card.h(), 6f, c(lerp(CARD, CARD_HOVER, m.hoverAnim)));
			SdfRenderer.outline(g, card.x(), y, card.w(), card.h(), 6f, c(lerp(CARD_LINE, CARD_LINE_HOVER, m.hoverAnim)));

			float tx = card.x() + 8f;
			text(g, m.name, tx, y + 11f, 7.5f, c(lerp(TEXT, 0xFFFFFFFF, m.toggleAnim)));

			List<String> lines = wrap(m.description, 6f, card.w() - 16f);
			for (int i = 0; i < lines.size(); i++) {
				text(g, lines.get(i), tx, y + 21.2f + i * 8f, 6f, c(TEXT_DIM));
			}

			drawToggle(g, card.toggleX(), y + 6f, m.toggleAnim);

			if (m.expandAnim > 0.02f) {
				float a = m.expandAnim;
				float baseH = card.h() - extraH(m) * a;
				float top = Math.max(y, cy);
				float bottom = Math.min(y + card.h(), cy + ch);
				if (bottom > top) {
					g.enableScissor((int) Math.floor(card.x()), (int) Math.floor(top), (int) Math.ceil(card.x() + card.w()), (int) Math.ceil(bottom));
					SdfRenderer.rect(g, card.x() + 8f, y + baseH + 0.5f, card.w() - 16f, 0.6f, 0f, c(withAlpha(DIVIDER, a)));
					float sy = y + baseH + 4f;
					for (Setting<?> st : m.settings) {
						float rh = rowH(st);
						if (st.visAnim > 0.02f && rh > 0.5f) {
							float va = a * st.visAnim;
							if (st.visAnim < 0.99f) {
								float stTop = Math.max(top, sy);
								float stBot = Math.min(bottom, sy + rh);
								if (stBot > stTop) {
									g.enableScissor((int) Math.floor(card.x()), (int) Math.floor(stTop), (int) Math.ceil(card.x() + card.w()), (int) Math.ceil(stBot));
									drawSetting(g, st, card.x() + 8f, sy, card.w() - 16f, va, k);
									g.disableScissor();
								}
							} else {
								drawSetting(g, st, card.x() + 8f, sy, card.w() - 16f, va, k);
							}
						}
						sy += rh;
					}
					boolean listening = bindingModule == m;
					m.bind.listenAnim += ((listening ? 1f : 0f) - m.bind.listenAnim) * Math.min(1f, k * 1.4f);
					m.bind.modeAnim += ((m.bind.mode() == Bind.Mode.HOLD ? 1f : 0f) - m.bind.modeAnim) * Math.min(1f, k * 1.4f);

					String keyText = m.bind.label();
					String bindLabel = listening ? "..." : keyText;
					String modeLabel = m.bind.mode().label;
					text(g, "Bind", card.x() + 8f, sy + 6.5f, 6.5f, c(withAlpha(TEXT_MUTED, a)));

					float keyW = Math.max(22f, MsdfText.width(keyText, 6.5f) + 10f);
					float waitW = Math.max(22f, MsdfText.width("...", 6.5f) + 10f);
					float bw = keyW + (waitW - keyW) * m.bind.listenAnim;
					float bx = card.x() + card.w() - 8f - bw;
					boolean hBind = hover && inside(mx, my, bx, sy + 1f, bw, 11f);
					m.bind.bindHover += ((hBind ? 1f : 0f) - m.bind.bindHover) * k;

					int bindBg = lerp(withAlpha(0xFFFFFFFF, (m.bind.isUnbound() ? 0.10f : 0.15f) + 0.06f * m.bind.bindHover), withAlpha(ACCENT, 0.35f), m.bind.listenAnim);
					SdfRenderer.rect(g, bx, sy + 1f, bw, 11f, 3.5f, c(withAlpha(bindBg, a)));
					float outlineAlpha = Math.max(m.bind.isUnbound() ? m.bind.bindHover * 0.5f : 1f, m.bind.listenAnim);
					if (outlineAlpha > 0.02f) {
						int bindOut = lerp(CARD_LINE_HOVER, withAlpha(ACCENT, 0.9f), m.bind.listenAnim);
						SdfRenderer.outline(g, bx, sy + 1f, bw, 11f, 3.5f, c(withAlpha(bindOut, a * outlineAlpha)));
					}
					textMid(g, bindLabel, bx + bw / 2f, sy + 6.5f, 6.5f, c(withAlpha(lerp(TEXT, 0xFFFFFFFF, Math.max(m.bind.listenAnim, m.bind.bindHover)), a)));

					float mw = MsdfText.width(modeLabel, 6f) + 8f;
					float mx2 = bx - 4f - mw;
					boolean hMode = hover && inside(mx, my, mx2, sy + 1f, mw, 11f);
					m.bind.modeHover += ((hMode ? 1f : 0f) - m.bind.modeHover) * k;
					int modeBg = lerp(withAlpha(0xFFFFFFFF, 0.08f + 0.06f * m.bind.modeHover), withAlpha(ACCENT, 0.24f + 0.10f * m.bind.modeHover), m.bind.modeAnim);
					SdfRenderer.rect(g, mx2, sy + 1f, mw, 11f, 3.5f, c(withAlpha(modeBg, a)));
					textMid(g, modeLabel, mx2 + mw / 2f, sy + 6.5f, 6f, c(withAlpha(lerp(lerp(TEXT_MUTED, TEXT, m.bind.modeHover), 0xFFFFFFFF, m.bind.modeAnim), a)));
					g.disableScissor();
				}
			}
			m.expandAnim += ((m.expanded ? 1f : 0f) - m.expandAnim) * k;
		}
		alphaMul = 1f;
		g.disableScissor();

		if (contentHeight > ch + 0.5f) {
			float th = Math.max(16f, ch * ch / contentHeight);
			float ty = cy + (ch - th) * (scroll / (contentHeight - ch));
			SdfRenderer.rect(g, cx + cw + 1.5f, ty, 1.5f, th, 0.75f, c(0x30FFFFFF));
		}
	}

	private static final float WHEEL = 58f;
	private static final float WHEEL_TOP = 14f;
	private static final float BAR_W = 8f;
	private static final float PRESET_STEP = 15f;
	private static final int[] PRESETS = {0x6D70F2, 0xF25C7A, 0xF2A65C, 0xF2E05C, 0x5CF28B, 0x5CD3F2, 0xB05CF2, 0xFFFFFF};

	private float[][] chips(MultiSetting ms, float w) {
		float[][] out = new float[ms.options.size()][];
		float pos = 0f;
		int row = 0;
		for (int i = 0; i < out.length; i++) {
			float cw2 = MsdfText.width(ms.options.get(i), 6f) + 10f;
			if (pos > 0f && pos + cw2 > w) {
				pos = 0f;
				row++;
			}
			out[i] = new float[] {pos, row, cw2};
			pos += cw2 + 3f;
		}
		return out;
	}

	private static int chipRows(float[][] chips) {
		return chips.length == 0 ? 0 : (int) chips[chips.length - 1][1] + 1;
	}

	private static float barX(float x) {
		return x + 3f + WHEEL + 9f;
	}

	private static float panelX(float x) {
		return barX(x) + BAR_W + 9f;
	}

	private static float panelW(float x, float w) {
		return x + w - 3f - panelX(x);
	}

	private void drawColor(GuiGraphics g, ColorSetting cs, float x, float y, float w, float a, float k) {
		cs.anim += ((cs.open ? 1f : 0f) - cs.anim) * Math.min(1f, k * 1.4f);
		float o = clamp(cs.anim, 0f, 1f);
		int rgb = cs.getRgb();
		String hex = String.format(java.util.Locale.ROOT, "#%06X", rgb);
		text(g, cs.name, x, y + 6.5f, 6.5f, c(withAlpha(TEXT_MUTED, a)));
		float pw = MsdfText.width(hex, 6f) + 20f;
		SdfRenderer.rect(g, x + w - pw, y + 1f, pw, 11f, 4f, c(withAlpha(0xFFFFFFFF, (0.08f + 0.05f * o) * a)));
		SdfRenderer.rect(g, x + w - pw + 3f, y + 2.5f, 8f, 8f, 4f, c(withAlpha(0xFF000000 | rgb, a)));
		SdfRenderer.outline(g, x + w - pw + 3f, y + 2.5f, 8f, 8f, 4f, c(withAlpha(0x55FFFFFF, a)));
		text(g, hex, x + w - pw + 14f, y + 6.5f, 6f, c(withAlpha(TEXT, a)));
		if (o <= 0.02f) {
			return;
		}
		float ao = a * o;
		float wx = x + 3f, wy = y + WHEEL_TOP, r = WHEEL / 2f;
		SdfRenderer.wheel(g, wx, wy, WHEEL, c(withAlpha(0xFFFFFFFF, ao)));
		SdfRenderer.outline(g, wx, wy, WHEEL, WHEEL, r, c(withAlpha(CARD_LINE_HOVER, ao)));
		float ang = cs.hue() * 6.2831855f;
		float mx = wx + r + (float) Math.cos(ang) * cs.sat() * r;
		float my = wy + r + (float) Math.sin(ang) * cs.sat() * r;
		SdfRenderer.rect(g, mx - 4f, my - 4f, 8f, 8f, 4f, c(withAlpha(0xFFFFFFFF, ao)));
		SdfRenderer.rect(g, mx - 3f, my - 3f, 6f, 6f, 3f, c(withAlpha(0xFF000000 | rgb, ao)));

		float bx = barX(x);
		SdfRenderer.gradient(g, bx, wy, BAR_W, WHEEL, BAR_W / 2f, c(withAlpha(0xFF000000 | ColorSetting.hsvToRgb(cs.hue(), cs.sat(), 1f), ao)));
		SdfRenderer.outline(g, bx, wy, BAR_W, WHEEL, BAR_W / 2f, c(withAlpha(CARD_LINE_HOVER, ao)));
		float ky = wy + (1f - cs.val()) * WHEEL;
		SdfRenderer.rect(g, bx - 2.5f, ky - 2.5f, BAR_W + 5f, 5f, 2.5f, c(withAlpha(0xFFFFFFFF, ao)));

		float px2 = panelX(x), pw2 = panelW(x, w);
		SdfRenderer.rect(g, px2, wy, pw2, 20f, 5f, c(withAlpha(0xFF000000 | rgb, ao)));
		SdfRenderer.outline(g, px2, wy, pw2, 20f, 5f, c(withAlpha(CARD_LINE_HOVER, ao)));
		textMid(g, hex, px2 + pw2 / 2f, wy + 28f, 6.5f, c(withAlpha(TEXT, ao)));
		int perRow = Math.max(1, (int) ((pw2 + 4f) / PRESET_STEP));
		for (int i = 0; i < PRESETS.length; i++) {
			float qx = px2 + (i % perRow) * PRESET_STEP, qy = wy + 36f + (i / perRow) * 14f;
			SdfRenderer.rect(g, qx, qy, 11f, 11f, 5.5f, c(withAlpha(0xFF000000 | PRESETS[i], ao)));
			boolean on = PRESETS[i] == rgb;
			SdfRenderer.outline(g, qx - (on ? 1.5f : 0f), qy - (on ? 1.5f : 0f), on ? 14f : 11f, on ? 14f : 11f, on ? 7f : 5.5f, c(withAlpha(on ? 0xFFFFFFFF : CARD_LINE_HOVER, ao)));
		}
	}

	private boolean pickColor(ColorSetting cs, float x, float absY, float w, double mx, double my, boolean press) {
		float y = absY - scroll;
		float wx = x + 3f, wy = y + WHEEL_TOP, r = WHEEL / 2f;
		if (press) {
			float px2 = panelX(x), pw2 = panelW(x, w);
			int perRow = Math.max(1, (int) ((pw2 + 4f) / PRESET_STEP));
			for (int i = 0; i < PRESETS.length; i++) {
				float qx = px2 + (i % perRow) * PRESET_STEP, qy = wy + 36f + (i / perRow) * 14f;
				if (inside(mx, my, qx, qy, 11f, 11f)) {
					cs.setRgb(PRESETS[i]);
					return true;
				}
			}
			double dist = Math.hypot(mx - (wx + r), my - (wy + r));
			float bx = barX(x);
			if (dist <= r + 2f) {
				colorMode = 1;
			} else if (inside(mx, my, bx - 4f, wy - 4f, BAR_W + 8f, WHEEL + 8f)) {
				colorMode = 2;
			} else {
				return false;
			}
			draggingColor = cs;
			dragRowX = x;
			dragRowAbsY = absY;
			dragRowW = w;
		}
		if (colorMode == 1) {
			double dx = mx - (wx + r), dy = my - (wy + r);
			float h = (float) (Math.atan2(dy, dx) / (Math.PI * 2.0));
			if (h < 0f) {
				h += 1f;
			}
			cs.setHsb(h, (float) Math.min(1.0, Math.hypot(dx, dy) / r), cs.val());
		} else {
			cs.setHsb(cs.hue(), cs.sat(), 1f - clamp((float) ((my - wy) / WHEEL), 0f, 1f));
		}
		return true;
	}

	private float extraH(Module m) {
		float h = EXTRA_BASE;
		for (Setting<?> st : m.settings) {
			h += rowH(st);
		}
		return h;
	}

	private float rowH(Setting<?> st) {
		return baseRowH(st) * clamp(st.visAnim, 0f, 1f);
	}

	private float baseRowH(Setting<?> st) {
		if (st instanceof MultiSetting ms) {
			return 14f + chipRows(chips(ms, innerW)) * 14f;
		}
		if (st instanceof ColorSetting cs) {
			return 13f + 63f * clamp(cs.anim, 0f, 1f);
		}
		if (st instanceof NumberSetting) {
			return 21f;
		}
		if (st instanceof ModeSetting) {
			return 15f;
		}
		return 13f;
	}

	private static float segW(ModeSetting ms) {
		float w = 0f;
		for (String mode : ms.modes) {
			w = Math.max(w, MsdfText.width(mode, 6f));
		}
		return w + 10f;
	}

	private void drawSetting(GuiGraphics g, Setting<?> st, float x, float y, float w, float a, float k) {
		if (st instanceof BooleanSetting bs) {
			bs.anim += ((bs.get() ? 1f : 0f) - bs.anim) * k;
			text(g, bs.name, x, y + 6.5f, 6.5f, c(withAlpha(lerp(TEXT_MUTED, TEXT, bs.anim), a)));
			float tw = 17f, th = 8f, tx = x + w - tw, ty = y + 2.5f;
			SdfRenderer.rect(g, tx, ty, tw, th, th / 2f, c(withAlpha(lerp(TRACK_OFF, ACCENT, bs.anim), a)));
			float kd = 5.5f;
			SdfRenderer.rect(g, tx + 1.25f + (tw - 2.5f - kd) * bs.anim, ty + (th - kd) / 2f, kd, kd, kd / 2f, c(withAlpha(lerp(KNOB_OFF, 0xFFFFFFFF, bs.anim), a)));
		} else if (st instanceof NumberSetting ns) {
			ns.anim += (ns.fraction() - ns.anim) * Math.min(1f, k * 1.6f);
			text(g, ns.name, x, y + 6f, 6.5f, c(withAlpha(TEXT_MUTED, a)));
			String val = String.format(java.util.Locale.ROOT, "%." + ns.decimals() + "f", ns.get());
			float vw = MsdfText.width(val, 6.5f) + 7f;
			SdfRenderer.rect(g, x + w - vw, y + 1f, vw, 10f, 3f, c(withAlpha(0xFFFFFFFF, 0.08f * a)));
			textMid(g, val, x + w - vw / 2f, y + 6f, 6.5f, c(withAlpha(TEXT, a)));
			float tx = x + 3.5f, tw = w - 7f, ty = y + 14.5f, th = 3f;
			float f = clamp(ns.anim, 0f, 1f);
			SdfRenderer.rect(g, tx, ty, tw, th, th / 2f, c(withAlpha(TRACK_OFF, a)));
			SdfRenderer.rect(g, tx, ty, Math.max(th, tw * f), th, th / 2f, c(withAlpha(ACCENT, a)));
			boolean active = dragging == ns;
			float kd = active ? 8f : 7f;
			SdfRenderer.rect(g, tx + tw * f - kd / 2f, ty + th / 2f - kd / 2f, kd, kd, kd / 2f, c(withAlpha(0xFFFFFFFF, a)));
		} else if (st instanceof MultiSetting mu) {
			text(g, mu.name, x, y + 6.5f, 6.5f, c(withAlpha(TEXT_MUTED, a)));
			String cnt = mu.count() + "/" + mu.options.size();
			float cwid = MsdfText.width(cnt, 6f) + 7f;
			SdfRenderer.rect(g, x + w - cwid, y + 1f, cwid, 10f, 3f, c(withAlpha(0xFFFFFFFF, 0.08f * a)));
			textMid(g, cnt, x + w - cwid / 2f, y + 6f, 6f, c(withAlpha(TEXT, a)));
			float[][] ch = chips(mu, w);
			for (int i = 0; i < ch.length; i++) {
				mu.anims[i] += ((mu.isSelected(i) ? 1f : 0f) - mu.anims[i]) * Math.min(1f, k * 1.6f);
				float t = mu.anims[i];
				float qx = x + ch[i][0], qy = y + 14f + ch[i][1] * 14f, qw = ch[i][2];
				SdfRenderer.rect(g, qx, qy, qw, 11f, 4f, c(withAlpha(lerp(0x14FFFFFF, ACCENT, t), a)));
				SdfRenderer.outline(g, qx, qy, qw, 11f, 4f, c(withAlpha(lerp(CARD_LINE, 0xFF9496F7, t), a)));
				textMid(g, mu.options.get(i), qx + qw / 2f, qy + 5.5f, 6f, c(withAlpha(lerp(TEXT_MUTED, 0xFFFFFFFF, t), a)));
			}
		} else if (st instanceof BindSetting bs) {
			boolean listening = bindingSetting == bs;
			bs.anim += ((listening ? 1f : 0f) - bs.anim) * Math.min(1f, k * 1.4f);
			Bind b = bs.bind();
			b.listenAnim = bs.anim;
			String keyText = b.label();
			text(g, bs.name, x, y + 6.5f, 6.5f, c(withAlpha(TEXT_MUTED, a)));
			float keyW = Math.max(22f, MsdfText.width(keyText, 6.5f) + 10f);
			float waitW = Math.max(22f, MsdfText.width("...", 6.5f) + 10f);
			float bw = keyW + (waitW - keyW) * bs.anim;
			float bx = x + w - bw;
			int bg = lerp(withAlpha(0xFFFFFFFF, b.isUnbound() ? 0.10f : 0.15f), withAlpha(ACCENT, 0.35f), bs.anim);
			SdfRenderer.rect(g, bx, y + 1f, bw, 11f, 3.5f, c(withAlpha(bg, a)));
			float outlineAlpha = b.isUnbound() ? bs.anim : 1f;
			if (outlineAlpha > 0.02f) {
				SdfRenderer.outline(g, bx, y + 1f, bw, 11f, 3.5f, c(withAlpha(lerp(CARD_LINE_HOVER, withAlpha(ACCENT, 0.9f), bs.anim), a * outlineAlpha)));
			}
			textMid(g, listening ? "..." : keyText, bx + bw / 2f, y + 6.5f, 6.5f, c(withAlpha(lerp(TEXT, 0xFFFFFFFF, bs.anim), a)));
		} else if (st instanceof ColorSetting cs) {
			drawColor(g, cs, x, y, w, a, k);
		} else if (st instanceof ModeSetting ms) {
			ms.anim += (ms.index() - ms.anim) * Math.min(1f, k * 1.4f);
			text(g, ms.name, x, y + 7.5f, 6.5f, c(withAlpha(TEXT_MUTED, a)));
			float sw2 = segW(ms), total = sw2 * ms.modes.size(), sx = x + w - total;
			SdfRenderer.rect(g, sx, y + 1.5f, total, 12f, 4f, c(withAlpha(0xFFFFFFFF, 0.08f * a)));
			SdfRenderer.rect(g, sx + 0.75f + ms.anim * sw2, y + 2.25f, sw2 - 1.5f, 10.5f, 3.3f, c(withAlpha(ACCENT, a)));
			for (int i = 0; i < ms.modes.size(); i++) {
				float near = clamp(1f - Math.abs(ms.anim - i), 0f, 1f);
				textMid(g, ms.modes.get(i), sx + sw2 * i + sw2 / 2f, y + 7.5f, 6f, c(withAlpha(lerp(TEXT_MUTED, 0xFFFFFFFF, near), a)));
			}
		}
	}

	private void clickSettings(Module m, Card card, float y, double mx, double my, int button, Module prevBinding) {
		float sy = y + card.h() - extraH(m) * m.expandAnim + 4f;
		float x = card.x() + 8f, w = card.w() - 16f;
		for (Setting<?> st : m.settings) {
			float h = rowH(st);
			if (st.isVisible() && st.visAnim > 0.5f && my >= sy && my < sy + h) {
				if (st instanceof BindSetting bs) {
					if (button == 1) {
						bs.bind().clear();
					} else if (button == 0) {
						bindingSetting = (prevBindingSetting == bs) ? null : bs;
					}
				} else if (st instanceof BooleanSetting bs && button == 0) {
					bs.toggle();
				} else if (st instanceof NumberSetting ns && button == 0) {
					dragging = ns;
					dragX = x + 3.5f;
					dragW = w - 7f;
					drag(mx);
				} else if (st instanceof MultiSetting mu && button == 0) {
					float[][] ch = chips(mu, w);
					for (int i = 0; i < ch.length; i++) {
						if (inside(mx, my, x + ch[i][0], sy + 14f + ch[i][1] * 14f, ch[i][2], 11f)) {
							mu.toggle(i);
							break;
						}
					}
				} else if (st instanceof ColorSetting cs) {
					if (my < sy + 13f) {
						cs.open = !cs.open;
					} else if (cs.open && button == 0) {
						pickColor(cs, x, sy + scroll, w, mx, my, true);
					}
				} else if (st instanceof ModeSetting ms) {
					float sw2 = segW(ms), sx = x + w - sw2 * ms.modes.size();
					if (button == 1) {
						ms.prev();
					} else if (mx >= sx) {
						ms.setIndex((int) ((mx - sx) / sw2));
					} else {
						ms.next();
					}
				}
				return;
			}
			sy += h;
		}

		if (my >= sy && my < sy + 13f) {
			String bindLabel = prevBinding == m ? "..." : m.bind.label();
			float bw = Math.max(22f, MsdfText.width(bindLabel, 6.5f) + 10f);
			float bx = x + w - bw;
			String modeLabel = m.bind.mode().label;
			float mw = MsdfText.width(modeLabel, 6f) + 8f;
			float mx2 = bx - 4f - mw;
			if (inside(mx, my, mx2, sy, mw, 13f) && button == 0) {
				m.bind.cycleMode();
			} else if (button == 1) {
				m.bind.clear();
			} else if (button == 0) {
				bindingModule = (prevBinding == m) ? null : m;
			}
		}
	}

	private void drag(double mx) {
		if (dragging != null) {
			float f = clamp((float) ((mx - dragX) / dragW), 0f, 1f);
			dragging.set(dragging.min + f * (dragging.max - dragging.min));
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragXd, double dragYd) {
		if (dragging != null) {
			drag(event.x());
			return true;
		}
		if (draggingColor != null) {
			pickColor(draggingColor, dragRowX, dragRowAbsY, dragRowW, event.x(), event.y(), false);
			return true;
		}
		return super.mouseDragged(event, dragXd, dragYd);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		draggingColor = null;
		return super.mouseReleased(event);
	}

	private void drawToggle(GuiGraphics g, float x, float y, float t) {
		float w = 20f, h = 8f;
		y += 1f;
		SdfRenderer.rect(g, x, y, w, h, h / 2f, c(lerp(TRACK_OFF, ACCENT, t)));
		float kw = 11f, kh = 5.5f;
		float kx = x + 1.5f + (w - 3f - kw) * t;
		SdfRenderer.rect(g, kx, y + (h - kh) / 2f, kw, kh, kh / 2f, c(lerp(KNOB_OFF, 0xFFFFFFFF, t)));
	}

	private void layout() {
		pw = Math.min(510f, width - 16f);
		ph = Math.min(320f, height - 16f);
		px = (width - pw) / 2f;
		py = (height - ph) / 2f;
		sw = Math.min(118f, pw * 0.26f);
		cx = px + sw + PAD;
		cy = py + PAD;
		cw = pw - sw - PAD * 2f - 3f;
		ch = ph - PAD * 2f;

		cards.clear();
		configCards.clear();
		float colW = (cw - GAP) / 2f;
		innerW = colW - 16f;
		String q = query.trim().toLowerCase();

		if (configsOpen && q.isEmpty()) {
			List<ConfigManager.ConfigInfo> infos = ConfigManager.list();
			float cardH = 44f;
			float listTop = cy + 24f;
			float[] colY = {0f, 0f};
			for (int i = 0; i < infos.size(); i++) {
				int col = i % 2;
				float x = cx + col * (colW + GAP);
				float y = listTop + colY[col];
				configCards.add(new ConfigCard(infos.get(i), x, y, colW, cardH));
				colY[col] += cardH + GAP;
			}
			contentHeight = Math.max(0f, Math.max(colY[0], colY[1]) - GAP);
			return;
		}

		float[] colY = {0f, 0f};
		float[] colBase = {0f, 0f};
		for (Module m : ModuleManager.all()) {
			if (q.isEmpty() ? m.category != selected : !m.name.toLowerCase().contains(q)) {
				continue;
			}
			int col = colBase[0] <= colBase[1] ? 0 : 1;
			float x = cx + col * (colW + GAP);
			float lines = wrap(m.description, 6f, colW - 16f).size();
			float baseH = 17f + lines * 8f + 7f;
			float h = baseH + extraH(m) * m.expandAnim;
			float y = cy + colY[col];
			cards.add(new Card(m, x, y, colW, h, x + colW - 8f - 20f, y + 6f, x + colW - 8f - 20f - 12f, y + 6f));
			colY[col] += h + GAP;
			colBase[col] += baseH + GAP;
		}
		contentHeight = Math.max(0f, Math.max(colY[0], colY[1]) - GAP);
	}

	private List<String> wrap(String text, float size, float maxW) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String test = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && MsdfText.width(test, size) > maxW) {
				out.add(line.toString());
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(test);
			}
		}
		if (!line.isEmpty()) {
			out.add(line.toString());
		}
		return out;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		int button = event.button();

		if (bindingSetting != null && button >= 2) {
			bindingSetting.bind().setMouse(button);
			bindingSetting = null;
			return true;
		}
		if (bindingModule != null && button >= 2) {
			bindingModule.bind.setMouse(button);
			bindingModule = null;
			return true;
		}
		Module prevBinding = bindingModule;
		bindingModule = null;
		prevBindingSetting = bindingSetting;
		bindingSetting = null;

		float sx = px + 8f, sy = py + 38f, sbw = sw - 16f;
		searchFocused = inside(mx, my, sx, sy, sbw, 16f);
		if (searchFocused) {
			configInputFocused = false;
			return true;
		}

		for (Row r : rows) {
			if (inside(mx, my, r.x(), r.y(), r.w(), r.h())) {
				selected = r.category();
				setConfigsOpen(false);
				ConfigManager.markStateDirty();
				return true;
			}
		}

		if (configsRow != null && inside(mx, my, configsRow.x(), configsRow.y(), configsRow.w(), configsRow.h())) {
			setConfigsOpen(true);
			return true;
		}

		if (configsOpen && query.isEmpty()) {
			return clickConfigs(mx, my, button);
		}

		configInputFocused = false;
		if (inside(mx, my, cx, cy, cw, ch)) {
			for (Card card : cards) {
				float y = card.y() - scroll;
				Module m = card.module();
				if (inside(mx, my, card.x(), y, card.w(), card.h())) {
					if (my - y >= card.h() - extraH(m) * m.expandAnim) {
						clickSettings(m, card, y, mx, my, button, prevBinding);
						return true;
					}
					if (button == 0) {
						m.toggle();
					} else if (button == 1) {
						m.setExpanded(!m.expanded);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private boolean clickConfigs(double mx, double my, int button) {
		if (button != 0) {
			return false;
		}
		float ix = cx, iy = cy, iw = cw - 126f, ih = 18f;
		configInputFocused = inside(mx, my, ix, iy, iw, ih);
		if (configInputFocused) {
			return true;
		}

		float createX = ix + iw + 4f, createW = 46f;
		if (inside(mx, my, createX, iy, createW, ih)) {
			String name = ConfigManager.sanitizeName(configInput);
			if (name.isEmpty()) {
				configInputFocused = true;
			} else if (ConfigManager.create(name)) {
				configInput = "";
				lastConfigTypeNanos = System.nanoTime();
			}
			return true;
		}

		float saveX = createX + createW + 4f, saveW = 34f;
		if (inside(mx, my, saveX, iy, saveW, ih)) {
			ConfigManager.save();
			return true;
		}

		float resetX = saveX + saveW + 4f, resetW = 34f;
		if (inside(mx, my, resetX, iy, resetW, ih)) {
			ConfigManager.resetAll();
			return true;
		}

		float listY = cy + 24f;
		float listH = Math.max(0f, ch - 24f);
		if (inside(mx, my, cx, listY, cw, listH)) {
			for (ConfigCard card : configCards) {
				float y = card.y() - scroll;
				if (!inside(mx, my, card.x(), y, card.w(), card.h())) {
					continue;
				}
				String name = card.info().name();
				float tx2 = card.x() + 8f;
				float btnY = y + 27f;
				float btnH = 11.5f;
				float btnW = (card.w() - 16f - 6f) / 3f;
				if (inside(mx, my, tx2, btnY, btnW, btnH)) {
					ConfigManager.load(name);
					return true;
				}
				float bx2 = tx2 + btnW + 3f;
				if (inside(mx, my, bx2, btnY, btnW, btnH)) {
					ConfigManager.save(name);
					return true;
				}
				float bx3 = bx2 + btnW + 3f;
				if (inside(mx, my, bx3, btnY, btnW, btnH)) {
					ConfigManager.delete(name);
					return true;
				}
				ConfigManager.load(name);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		float top = configsOpen && query.isEmpty() ? cy + 24f : cy;
		float viewH = configsOpen && query.isEmpty() ? Math.max(0f, ch - 24f) : ch;
		if (inside(mx, my, cx, top, cw, viewH)) {
			scrollTarget = clamp(scrollTarget - (float) scrollY * 28f, 0f, Math.max(0f, contentHeight - viewH));
			ConfigManager.markStateDirty();
			return true;
		}
		return super.mouseScrolled(mx, my, scrollX, scrollY);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (bindingModule != null || bindingSetting != null || searchFocused || configInputFocused) {
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (bindingSetting != null) {
			if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
				bindingSetting.bind().clear();
			} else if (key != GLFW.GLFW_KEY_ESCAPE) {
				bindingSetting.bind().setKeyboard(key);
			}
			bindingSetting = null;
			return true;
		}
		if (bindingModule != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				bindingModule = null;
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
				bindingModule.bind.clear();
				bindingModule = null;
				return true;
			}
			bindingModule.bind.setKeyboard(key);
			bindingModule = null;
			return true;
		}

		if (configInputFocused) {
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (!configInput.isEmpty()) {
					configInput = configInput.substring(0, configInput.length() - 1);
					lastConfigTypeNanos = System.nanoTime();
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				configInputFocused = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				String name = ConfigManager.sanitizeName(configInput);
				if (!name.isEmpty() && ConfigManager.create(name)) {
					configInput = "";
					lastConfigTypeNanos = System.nanoTime();
				}
				configInputFocused = false;
				return true;
			}
			int mods = event.modifiers();
			if ((mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) == 0) {
				char ch = latin(key, (mods & GLFW.GLFW_MOD_SHIFT) != 0);
				if (ch != 0 && configInput.length() < 24) {
					configInput += ch;
					lastConfigTypeNanos = System.nanoTime();
				}
			}
			return true;
		}

		if (searchFocused) {
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (!query.isEmpty()) {
					query = query.substring(0, query.length() - 1);
					lastTypeNanos = System.nanoTime();
					if (query.isEmpty() && configsOpen) {
						setConfigsOpen(true);
					}
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				searchFocused = false;
				if (!query.isEmpty() && configsOpen) {
					setConfigsOpen(true);
				} else {
					query = "";
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				searchFocused = false;
				return true;
			}
			int mods = event.modifiers();
			if ((mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) == 0) {
				char ch = latin(key, (mods & GLFW.GLFW_MOD_SHIFT) != 0);
				if (ch != 0 && query.length() < 24) {
					query += ch;
					lastTypeNanos = System.nanoTime();
					scrollTarget = 0f;
				}
			}
			return true;
		}
		return super.keyPressed(event);
	}

	private static char latin(int key, boolean shift) {
		if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
			char base = (char) ('a' + key - GLFW.GLFW_KEY_A);
			return shift ? Character.toUpperCase(base) : base;
		}
		if (!shift && key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
			return (char) ('0' + key - GLFW.GLFW_KEY_0);
		}
		if (!shift && key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
			return (char) ('0' + key - GLFW.GLFW_KEY_KP_0);
		}
		if (key == GLFW.GLFW_KEY_SPACE) {
			return ' ';
		}
		if (key == GLFW.GLFW_KEY_MINUS) {
			return shift ? '_' : '-';
		}
		if (!shift && key == GLFW.GLFW_KEY_PERIOD) {
			return '.';
		}
		return 0;
	}

	private static void text(GuiGraphics g, String t, float x, float centerY, float size, int color) {
		MsdfText.draw(g, t, x, centerY - 0.45f * size, size, color);
	}

	private static void textMid(GuiGraphics g, String t, float centerX, float centerY, float size, int color) {
		text(g, t, centerX - MsdfText.width(t, size) / 2f, centerY, size, color);
	}

	private net.minecraft.client.Minecraft mc() {
		return net.minecraft.client.Minecraft.getInstance();
	}

	private static boolean inside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	private static float clamp(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private int c(int argb) {
		return withAlpha(argb, fade * alphaMul);
	}

	private static int withAlpha(int argb, float mul) {
		int a = Math.round((argb >>> 24) * clamp(mul, 0f, 1f));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	private static int lerp(int a, int b, float t) {
		int out = 0;
		for (int shift = 24; shift >= 0; shift -= 8) {
			int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
			out |= Math.round(ca + (cb - ca) * t) << shift;
		}
		return out;
	}
}
