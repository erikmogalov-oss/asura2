package asura.client.hud;

import asura.client.config.ConfigManager;
import asura.client.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class HudElement {
	public final String id;
	public final Module module;
	public final float defaultX;
	public final float defaultY;

	protected float x;
	protected float y;
	protected float anim;

	protected HudElement(String id, Module module, float defaultX, float defaultY) {
		this.id = id;
		this.module = module;
		this.defaultX = defaultX;
		this.defaultY = defaultY;
		this.x = defaultX;
		this.y = defaultY;
		this.anim = module.enabled ? 1f : 0f;
	}

	public float x() {
		return x;
	}

	public float y() {
		return y;
	}

	public void setPosition(float x, float y) {
		if (Float.compare(this.x, x) != 0 || Float.compare(this.y, y) != 0) {
			this.x = x;
			this.y = y;
			ConfigManager.markDirty();
		}
	}

	public void resetPosition() {
		setPosition(defaultX, defaultY);
	}

	public void snapAnim() {
		this.anim = module.enabled ? 1f : 0f;
	}

	public boolean isVisible() {
		return module.enabled;
	}

	public float clampedX(int screenWidth) {
		return Math.max(0f, Math.min(Math.max(0f, screenWidth - width()), x));
	}

	public float clampedY(int screenHeight) {
		return Math.max(0f, Math.min(Math.max(0f, screenHeight - height()), y));
	}

	public abstract float width();

	public abstract float height();

	public abstract void render(GuiGraphics graphics, float drawX, float drawY, float alpha);

	protected static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
