package asura.client.hud;

import asura.Asura;
import asura.client.config.ConfigManager;
import asura.client.render.font.MsdfText;
import asura.client.render.sdf.SdfRenderer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

public final class HudManager {
	private static final int ACCENT = 0xFF6D70F2;
	private static final float GRID_STEP = 24f;
	private static final float MARGIN = 8f;
	private static final float SNAP_DIST = 4f;

	private static final List<HudElement> ELEMENTS = new ArrayList<>();
	private static final List<HudElement> VIEW = Collections.unmodifiableList(ELEMENTS);

	private static HudElement dragging;
	private static float dragOffsetX;
	private static float dragOffsetY;
	private static Float snapLineX;
	private static Float snapLineY;
	private static float gridAnim;
	private static long lastNanos = System.nanoTime();
	private static boolean registered;

	private HudManager() {
	}

	public static void init() {
		if (registered) {
			return;
		}
		registered = true;
		HudElementRegistry.addLast(Asura.id("hud"), (graphics, deltaTracker) -> renderHud(graphics));
	}

	public static void register(HudElement element) {
		ELEMENTS.add(element);
	}

	public static void clear() {
		ELEMENTS.clear();
		dragging = null;
		snapLineX = null;
		snapLineY = null;
	}

	public static List<HudElement> all() {
		return VIEW;
	}

	public static HudElement get(String id) {
		for (HudElement element : ELEMENTS) {
			if (element.id.equalsIgnoreCase(id)) {
				return element;
			}
		}
		return null;
	}

	public static boolean isDragging() {
		return dragging != null;
	}

	public static void endDrag() {
		if (dragging != null) {
			dragging = null;
			snapLineX = null;
			snapLineY = null;
			ConfigManager.markDirty();
		}
	}

	public static void renderHud(GuiGraphics graphics) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		if (mc.screen instanceof ChatScreen) {
			return;
		}
		gridAnim = 0f;
		float dt = stepDt();
		float k = 1f - (float) Math.exp(-dt * 14f);
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		for (HudElement element : ELEMENTS) {
			element.anim += ((element.isVisible() ? 1f : 0f) - element.anim) * k;
			if (element.anim <= 0.01f) {
				continue;
			}
			element.render(graphics, element.clampedX(sw), element.clampedY(sh), element.anim);
		}
	}

	public static void renderChatEditor(GuiGraphics graphics, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		float dt = stepDt();
		float k = 1f - (float) Math.exp(-dt * 14f);
		gridAnim += (1f - gridAnim) * k;

		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		if (dragging != null) {
			updateDragPosition(mouseX, mouseY, sw, sh);
		}

		drawGrid(graphics, sw, sh, gridAnim);

		for (HudElement element : ELEMENTS) {
			element.anim += ((element.isVisible() ? 1f : 0f) - element.anim) * k;
			if (element.anim <= 0.01f) {
				continue;
			}
			element.render(graphics, element.clampedX(sw), element.clampedY(sh), element.anim);
		}

		drawHint(graphics, sw, gridAnim);
	}

	public static boolean mouseClicked(double mx, double my, int button) {
		if (button != 0) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();

		for (int i = ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement element = ELEMENTS.get(i);
			if (!element.isVisible()) {
				continue;
			}
			float ex = element.clampedX(sw);
			float ey = element.clampedY(sh);
			float ew = element.width();
			float eh = element.height();
			if (mx >= ex && mx <= ex + ew && my >= ey && my <= ey + eh) {
				dragging = element;
				dragOffsetX = (float) mx - ex;
				dragOffsetY = (float) my - ey;
				updateDragPosition(mx, my, sw, sh);
				return true;
			}
		}
		return false;
	}

	public static void mouseMoved(double mx, double my) {
		if (dragging == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth();
		int sh = mc.getWindow().getGuiScaledHeight();
		updateDragPosition(mx, my, sw, sh);
	}

	public static boolean mouseReleased(double mx, double my, int button) {
		if (dragging == null || button != 0) {
			return false;
		}
		mouseMoved(mx, my);
		endDrag();
		return true;
	}

	private static void updateDragPosition(double mx, double my, int sw, int sh) {
		if (dragging == null) {
			return;
		}
		float w = dragging.width();
		float h = dragging.height();
		float rawX = clamp((float) mx - dragOffsetX, 0f, Math.max(0f, sw - w));
		float rawY = clamp((float) my - dragOffsetY, 0f, Math.max(0f, sh - h));

		snapLineX = null;
		snapLineY = null;

		float bestDx = SNAP_DIST;
		float snappedX = rawX;
		float centerTargetX = (sw - w) / 2f;
		if (Math.abs(rawX - centerTargetX) < bestDx) {
			bestDx = Math.abs(rawX - centerTargetX);
			snappedX = centerTargetX;
			snapLineX = sw / 2f;
		}
		if (Math.abs(rawX - MARGIN) < bestDx) {
			bestDx = Math.abs(rawX - MARGIN);
			snappedX = MARGIN;
			snapLineX = MARGIN;
		}
		float rightMarginX = sw - MARGIN - w;
		if (Math.abs(rawX - rightMarginX) < bestDx) {
			bestDx = Math.abs(rawX - rightMarginX);
			snappedX = rightMarginX;
			snapLineX = sw - MARGIN;
		}
		float gridStartX = (sw / 2f) % GRID_STEP;
		for (float gx = gridStartX; gx < sw; gx += GRID_STEP) {
			if (Math.abs(rawX - gx) < bestDx) {
				bestDx = Math.abs(rawX - gx);
				snappedX = gx;
				snapLineX = gx;
			}
			float gxRight = gx - w;
			if (Math.abs(rawX - gxRight) < bestDx) {
				bestDx = Math.abs(rawX - gxRight);
				snappedX = gxRight;
				snapLineX = gx;
			}
		}

		float bestDy = SNAP_DIST;
		float snappedY = rawY;
		float centerTargetY = (sh - h) / 2f;
		if (Math.abs(rawY - centerTargetY) < bestDy) {
			bestDy = Math.abs(rawY - centerTargetY);
			snappedY = centerTargetY;
			snapLineY = sh / 2f;
		}
		if (Math.abs(rawY - MARGIN) < bestDy) {
			bestDy = Math.abs(rawY - MARGIN);
			snappedY = MARGIN;
			snapLineY = MARGIN;
		}
		float bottomMarginY = sh - MARGIN - h;
		if (Math.abs(rawY - bottomMarginY) < bestDy) {
			bestDy = Math.abs(rawY - bottomMarginY);
			snappedY = bottomMarginY;
			snapLineY = sh - MARGIN;
		}
		float gridStartY = (sh / 2f) % GRID_STEP;
		for (float gy = gridStartY; gy < sh; gy += GRID_STEP) {
			if (Math.abs(rawY - gy) < bestDy) {
				bestDy = Math.abs(rawY - gy);
				snappedY = gy;
				snapLineY = gy;
			}
			float gyBottom = gy - h;
			if (Math.abs(rawY - gyBottom) < bestDy) {
				bestDy = Math.abs(rawY - gyBottom);
				snappedY = gyBottom;
				snapLineY = gy;
			}
		}

		dragging.setPosition(clamp(snappedX, 0f, Math.max(0f, sw - w)), clamp(snappedY, 0f, Math.max(0f, sh - h)));
	}

	private static void drawGrid(GuiGraphics g, int sw, int sh, float a) {
		if (a <= 0.01f) {
			return;
		}
		float cx = sw / 2f;
		float cy = sh / 2f;
		int minor = withAlpha(0x10FFFFFF, a);
		int marginColor = withAlpha(0x18FFFFFF, a);
		int centerColor = withAlpha(0x24FFFFFF, a);

		for (float x = cx % GRID_STEP; x < sw; x += GRID_STEP) {
			boolean isCenter = Math.abs(x - cx) < 0.5f;
			SdfRenderer.rect(g, x - 0.25f, 0f, 0.5f, sh, 0f, isCenter ? centerColor : minor);
		}
		for (float y = cy % GRID_STEP; y < sh; y += GRID_STEP) {
			boolean isCenter = Math.abs(y - cy) < 0.5f;
			SdfRenderer.rect(g, 0f, y - 0.25f, sw, 0.5f, 0f, isCenter ? centerColor : minor);
		}

		SdfRenderer.rect(g, MARGIN - 0.25f, 0f, 0.5f, sh, 0f, marginColor);
		SdfRenderer.rect(g, sw - MARGIN - 0.25f, 0f, 0.5f, sh, 0f, marginColor);
		SdfRenderer.rect(g, 0f, MARGIN - 0.25f, sw, 0.5f, 0f, marginColor);
		SdfRenderer.rect(g, 0f, sh - MARGIN - 0.25f, sw, 0.5f, 0f, marginColor);

		if (snapLineX != null) {
			SdfRenderer.rect(g, snapLineX - 0.4f, 0f, 0.8f, sh, 0f, withAlpha(ACCENT, 0.72f * a));
		}
		if (snapLineY != null) {
			SdfRenderer.rect(g, 0f, snapLineY - 0.4f, sw, 0.8f, 0f, withAlpha(ACCENT, 0.72f * a));
		}
	}

	private static void drawHint(GuiGraphics g, int sw, float a) {
		if (a <= 0.01f) {
			return;
		}
		String label = "Drag elements to move";
		float size = 7f;
		float tw = MsdfText.width(label, size);
		float pw = tw + 16f;
		float ph = 16f;
		float hx = (sw - pw) / 2f;
		float hy = 8f - (1f - a) * 6f;

		float dim = 1f;
		if (dragging != null) {
			float ex = dragging.clampedX(sw);
			float ey = dragging.clampedY(Minecraft.getInstance().getWindow().getGuiScaledHeight());
			if (ex + dragging.width() >= hx - 8f && ex <= hx + pw + 8f && ey <= hy + ph + 8f) {
				dim = 0.28f;
			}
		}

		float alpha = a * dim;
		SdfRenderer.shadow(g, hx, hy, pw, ph, 5f, withAlpha(0x38000000, alpha));
		SdfRenderer.glass(g, hx, hy, pw, ph, 5f, 0xD0080809, alpha);
		SdfRenderer.rect(g, hx, hy, pw, ph, 5f, withAlpha(0x2E000000, alpha));
		MsdfText.draw(g, label, hx + (pw - tw) / 2f, hy + ph / 2f - 0.45f * size, size, withAlpha(0xFFD6D6DE, alpha));
	}

	private static float stepDt() {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		return dt;
	}

	private static float clamp(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private static int withAlpha(int argb, float mul) {
		int a = Math.round((argb >>> 24) * clamp(mul, 0f, 1f));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
