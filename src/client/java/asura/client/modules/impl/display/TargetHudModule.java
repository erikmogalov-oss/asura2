package asura.client.modules.impl.display;

import asura.client.hud.HudElement;
import asura.client.hud.HudManager;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.setting.BooleanSetting;
import asura.client.render.font.MsdfText;
import asura.client.render.sdf.SdfRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class TargetHudModule extends Module {
	private static final int PANEL = 0xC60C0D14;
	private static final int TINT = 0x24000000;
	private static final int SHADOW = 0x52000000;
	private static final int SLOT_SHADOW = 0x30000000;
	private static final int TEXT = 0xFFEAEAF2;
	private static final int HP_TEXT = 0xFF8C7CF4;
	private static final int BAR_TRACK = 0x22FFFFFF;
	private static final int BAR_FILL = 0xFF9E88FC;
	private static final int ABS_FILL = 0xFFF5C742;

	private static final float CARD_MIN_W = 130f;
	private static final float CARD_H = 31f;
	private static final float CARD_R = 10f;
	private static final float HEAD_SIZE = 20f;
	private static final float HEAD_R = 4.5f;
	private static final float BAR_H = 4.2f;
	private static final float BAR_R = 2.1f;

	private static final float SLOTS_GAP_Y = 3.5f;
	private static final float SLOT_SIZE = 17f;
	private static final float SLOT_R = 4f;
	private static final float SLOT_GAP = 2.5f;
	private static final float ITEM_SCALE = 0.75f;

	private static final EquipmentSlot[] SLOTS = {
		EquipmentSlot.HEAD,
		EquipmentSlot.CHEST,
		EquipmentSlot.LEGS,
		EquipmentSlot.FEET,
		EquipmentSlot.MAINHAND,
		EquipmentSlot.OFFHAND
	};

	private static LivingEntity externalTarget;

	public final BooleanSetting playersOnly = add(new BooleanSetting("Players Only", false));
	public final HudElement hud;

	public TargetHudModule() {
		super("Target HUD", "Displays current combat target info", Category.DISPLAY);
		this.hud = new TargetHud(this);
		HudManager.register(this.hud);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	public static void setExternalTarget(LivingEntity target) {
		externalTarget = target;
	}

	private final class TargetHud extends HudElement {
		private LivingEntity cachedTarget;
		private long lastSeenNs;
		private float hpAnim = 1f;
		private float absAnim;
		private float hurtAnim;
		private long lastNanos = System.nanoTime();

		private TargetHud(Module module) {
			super("target_hud", module, -1f, -1f);
		}

		@Override
		public float clampedX(int screenWidth) {
			float raw = x < 0f ? (screenWidth - width()) / 2f : x;
			return Math.max(0f, Math.min(Math.max(0f, screenWidth - width()), raw));
		}

		@Override
		public float clampedY(int screenHeight) {
			float raw = y < 0f ? screenHeight * 0.62f : y;
			return Math.max(0f, Math.min(Math.max(0f, screenHeight - height()), raw));
		}

		@Override
		public boolean isVisible() {
			if (!module.enabled) {
				return false;
			}
			return resolveTarget() != null;
		}

		@Override
		public float width() {
			LivingEntity target = currentOrCached();
			float nameW = target != null ? MsdfText.width(cleanName(target), 7.5f) : 48f;
			float hpW = MsdfText.width("20.0", 7.5f);
			return Math.max(CARD_MIN_W, 33f + nameW + 10f + hpW + 8f);
		}

		@Override
		public float height() {
			LivingEntity target = currentOrCached();
			return hasItems(target) ? CARD_H + SLOTS_GAP_Y + SLOT_SIZE : CARD_H;
		}

		@Override
		public void render(GuiGraphics g, float x, float y, float alpha) {
			LivingEntity target = currentOrCached();
			if (target == null) {
				return;
			}

			long now = System.nanoTime();
			float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
			lastNanos = now;
			float k = 1f - (float) Math.exp(-dt * 14f);

			float maxHp = Math.max(1f, target.getMaxHealth());
			float absorption = Math.max(0f, target.getAbsorptionAmount());
			float hp = Math.max(0f, target.getHealth() + absorption);
			float frac = Math.max(0f, Math.min(1f, target.getHealth() / maxHp));
			float absFrac = Math.max(0f, Math.min(1f, absorption / maxHp));
			hpAnim += (frac - hpAnim) * k;
			absAnim += (absFrac - absAnim) * k;
			hurtAnim += ((target.hurtTime > 0 ? 1f : 0f) - hurtAnim) * k;

			float cardW = width();
			SdfRenderer.shadow(g, x, y, cardW, CARD_H, CARD_R, withAlpha(SHADOW, alpha));
			SdfRenderer.glass(g, x, y, cardW, CARD_H, CARD_R, PANEL, alpha);
			SdfRenderer.rect(g, x, y, cardW, CARD_H, CARD_R, withAlpha(TINT, alpha));

			float headX = x + 6f;
			float headY = y + (CARD_H - HEAD_SIZE) / 2f;
			int headTint = lerpColor(withAlpha(0xFFFFFFFF, alpha), withAlpha(0xFFFF9696, alpha), hurtAnim * 0.65f);
			if (target instanceof AbstractClientPlayer player) {
				SdfRenderer.head(g, player.getSkin().body().texturePath(), headX, headY, HEAD_SIZE, HEAD_R, headTint);
			} else {
				SdfRenderer.rect(g, headX, headY, HEAD_SIZE, HEAD_SIZE, HEAD_R, withAlpha(0x28FFFFFF, alpha));
				String initial = cleanName(target).substring(0, 1).toUpperCase(Locale.ROOT);
				float iw = MsdfText.width(initial, 9f);
				MsdfText.draw(g, initial, headX + (HEAD_SIZE - iw) / 2f, headY + HEAD_SIZE / 2f - 0.45f * 9f, 9f, withAlpha(TEXT, alpha));
			}

			float infoX = headX + HEAD_SIZE + 7f;
			float infoRight = x + cardW - 8f;
			String name = cleanName(target);
			String hpStr = String.format(Locale.ROOT, "%.1f", hp);

			MsdfText.draw(g, name, infoX, y + 10.5f - 0.45f * 7.5f, 7.5f, withAlpha(TEXT, alpha));
			float hpWidth = MsdfText.width(hpStr, 7.5f);
			MsdfText.draw(g, hpStr, infoRight - hpWidth, y + 10.5f - 0.45f * 7.5f, 7.5f, withAlpha(HP_TEXT, alpha));

			float barW = Math.max(10f, infoRight - infoX);
			float barY = y + 18.5f;
			SdfRenderer.rect(g, infoX, barY, barW, BAR_H, BAR_R, withAlpha(BAR_TRACK, alpha));
			if (hpAnim > 0.005f) {
				float fillW = Math.max(BAR_H, barW * hpAnim);
				SdfRenderer.rect(g, infoX, barY, Math.min(barW, fillW), BAR_H, BAR_R, withAlpha(BAR_FILL, alpha));
			}
			if (absAnim > 0.005f) {
				float absW = Math.max(BAR_H, barW * absAnim);
				SdfRenderer.rect(g, infoX, barY, Math.min(barW, absW), BAR_H, BAR_R, withAlpha(ABS_FILL, alpha));
			}

			List<ItemStack> items = equippedItems(target);
			if (!items.isEmpty()) {
				float slotsW = items.size() * SLOT_SIZE + (items.size() - 1) * SLOT_GAP;
				float slotsX = x + (cardW - slotsW) / 2f;
				float slotsY = y + CARD_H + SLOTS_GAP_Y;
				for (int i = 0; i < items.size(); i++) {
					float sx = slotsX + i * (SLOT_SIZE + SLOT_GAP);
					SdfRenderer.shadow(g, sx, slotsY, SLOT_SIZE, SLOT_SIZE, SLOT_R, withAlpha(SLOT_SHADOW, alpha));
					SdfRenderer.glass(g, sx, slotsY, SLOT_SIZE, SLOT_SIZE, SLOT_R, PANEL, alpha);
					SdfRenderer.rect(g, sx, slotsY, SLOT_SIZE, SLOT_SIZE, SLOT_R, withAlpha(TINT, alpha));

					if (alpha > 0.35f) {
						float itemOffset = (SLOT_SIZE - 16f * ITEM_SCALE) / 2f;
						g.pose().pushMatrix();
						g.pose().translate(sx + itemOffset, slotsY + itemOffset);
						g.pose().scale(ITEM_SCALE, ITEM_SCALE);
						g.renderItem(items.get(i), 0, 0);
						g.pose().popMatrix();
					}
				}
			}
		}

		private boolean hasItems(LivingEntity target) {
			if (target == null) {
				return false;
			}
			for (EquipmentSlot slot : SLOTS) {
				if (!target.getItemBySlot(slot).isEmpty()) {
					return true;
				}
			}
			return false;
		}

		private List<ItemStack> equippedItems(LivingEntity target) {
			List<ItemStack> out = new ArrayList<>(SLOTS.length);
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = target.getItemBySlot(slot);
				if (!stack.isEmpty()) {
					out.add(stack);
				}
			}
			return out;
		}

		private LivingEntity currentOrCached() {
			LivingEntity resolved = resolveTarget();
			return resolved != null ? resolved : cachedTarget;
		}

		private LivingEntity resolveTarget() {
			Minecraft mc = mc();
			if (mc.player == null) {
				return null;
			}
			LivingEntity found = pickLiveTarget(mc);
			if (found != null) {
				if (cachedTarget != found) {
					float maxHp = Math.max(1f, found.getMaxHealth());
					hpAnim = Math.max(0f, Math.min(1f, found.getHealth() / maxHp));
					absAnim = Math.max(0f, Math.min(1f, found.getAbsorptionAmount() / maxHp));
				}
				cachedTarget = found;
				lastSeenNs = System.nanoTime();
				return found;
			}
			if (cachedTarget != null && cachedTarget.isAlive() && System.nanoTime() - lastSeenNs < 4_000_000_000L) {
				return cachedTarget;
			}
			if (mc.screen instanceof ChatScreen) {
				if (cachedTarget != mc.player) {
					float maxHp = Math.max(1f, mc.player.getMaxHealth());
					hpAnim = Math.max(0f, Math.min(1f, mc.player.getHealth() / maxHp));
					absAnim = Math.max(0f, Math.min(1f, mc.player.getAbsorptionAmount() / maxHp));
				}
				cachedTarget = mc.player;
				return mc.player;
			}
			return null;
		}

		private LivingEntity pickLiveTarget(Minecraft mc) {
			if (isValid(externalTarget, mc)) {
				return externalTarget;
			}
			if (mc.crosshairPickEntity instanceof LivingEntity living && isValid(living, mc)) {
				return living;
			}
			LivingEntity lastHurt = mc.player.getLastHurtMob();
			if (lastHurt != null && mc.player.tickCount - mc.player.getLastHurtMobTimestamp() <= 100 && isValid(lastHurt, mc) && mc.player.distanceToSqr(lastHurt) <= 256.0) {
				return lastHurt;
			}
			return null;
		}

		private boolean isValid(LivingEntity entity, Minecraft mc) {
			if (entity == null || entity == mc.player || !entity.isAlive()) {
				return false;
			}
			return !playersOnly.get() || entity instanceof AbstractClientPlayer;
		}
	}

	private static String cleanName(LivingEntity entity) {
		String raw = entity.getName().getString().replaceAll("[^\\x20-\\x7E]", "").trim();
		return raw.isEmpty() ? "Target" : raw;
	}

	private static int withAlpha(int argb, float mul) {
		int a = Math.round((argb >>> 24) * Math.max(0f, Math.min(1f, mul)));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	private static int lerpColor(int a, int b, float t) {
		int out = 0;
		for (int shift = 24; shift >= 0; shift -= 8) {
			int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
			out |= Math.round(ca + (cb - ca) * t) << shift;
		}
		return out;
	}
}
