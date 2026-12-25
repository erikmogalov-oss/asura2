package asura.client.render.sdf;

import asura.client.render.GuiBlur;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

public final class SdfRenderer {
	private SdfRenderer() {
	}

	public static void rect(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		rect(graphics, x, y, width, height, CornerRadii.all(radius), color);
	}

	public static void rect(GuiGraphics graphics, float x, float y, float width, float height, CornerRadii radii, int color) {
		submit(graphics, x, y, width, height, radii, color, 1f, SdfRectRenderState.RECT);
	}

	public static void glass(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		float fade = Math.min(1f, ((color >>> 24) & 0xFF) / 64f);
		glass(graphics, x, y, width, height, radius, color, fade);
	}

	public static void glass(GuiGraphics graphics, float x, float y, float width, float height, float radius, int tintColor, float fade) {
		if (width <= 0f || height <= 0f || fade <= 0.002f) {
			return;
		}
		GuiBlur.request();
		submit(graphics, x, y, width, height, CornerRadii.all(radius), tintColor, fade, SdfRectRenderState.GLASS);
	}

	public static void outline(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		submit(graphics, x, y, width, height, CornerRadii.all(radius), color, 1f, SdfRectRenderState.OUTLINE);
	}

	public static void outline(GuiGraphics graphics, float x, float y, float width, float height, CornerRadii radii, int color) {
		submit(graphics, x, y, width, height, radii, color, 1f, SdfRectRenderState.OUTLINE);
	}

	public static void shadow(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		submit(graphics, x, y, width, height, CornerRadii.all(radius), color, 1f, SdfRectRenderState.SHADOW);
	}

	public static void wheel(GuiGraphics graphics, float x, float y, float size, int color) {
		submit(graphics, x, y, size, size, CornerRadii.all(size / 2f), color, 1f, SdfRectRenderState.WHEEL);
	}

	public static void gradient(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
		submit(graphics, x, y, width, height, CornerRadii.all(radius), color, 1f, SdfRectRenderState.GRADIENT);
	}

	public static void head(GuiGraphics graphics, Identifier skinTexture, float x, float y, float size, float radius, int color) {
		if (size <= 0f || color >>> 24 == 0 || skinTexture == null) {
			return;
		}
		GpuTextureView view = Minecraft.getInstance().getTextureManager().getTexture(skinTexture).getTextureView();
		graphics.guiRenderState.submitGuiElement(SdfHeadRenderState.of(new Matrix3x2f(graphics.pose()), x, y, size, radius, color, view, graphics.scissorStack.peek()));
	}

	private static void submit(GuiGraphics graphics, float x, float y, float width, float height, CornerRadii radii, int color, float fade, int kind) {
		if (width <= 0f || height <= 0f) {
			return;
		}
		if (kind == SdfRectRenderState.GLASS) {
			if (fade <= 0.002f) {
				return;
			}
		} else if (color >>> 24 == 0) {
			return;
		}
		graphics.guiRenderState.submitGuiElement(SdfRectRenderState.of(new Matrix3x2f(graphics.pose()), x, y, width, height, radii, color, fade, graphics.scissorStack.peek(), kind));
	}
}
