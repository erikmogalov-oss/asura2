package asura.client.modules.impl.display;

import asura.client.hud.HudElement;
import asura.client.hud.HudManager;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.render.font.MsdfText;
import asura.client.render.sdf.SdfRenderer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CooldownsModule extends Module {
	private static final String HEADER_TITLE = "Cooldowns";
	private static final String HEADER_ICON = "\uE006";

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
	private static final float ITEM_ICON_SIZE = 9f;
	private static final float ITEM_SCALE = ITEM_ICON_SIZE / 16f;
	private static final float MIN_LEFT_PILL_W = 36f;

	public final HudElement hud;

	public CooldownsModule() {
		super("Cooldowns", "Displays active item cooldowns", Category.DISPLAY);
		this.hud = new CooldownsHud(this);
		HudManager.register(this.hud);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	private record RowEntry(String id, ItemStack stack, String timer, String name, int remainingTicks) {
	}

	private static final class AnimatedRow {
		RowEntry entry;
		float anim;

		AnimatedRow(RowEntry entry, float anim) {
			this.entry = entry;
			this.anim = anim;
		}
	}

	private final class CooldownsHud extends HudElement {
		private final Map<String, AnimatedRow> animatedRows = new LinkedHashMap<>();
		private final Map<Identifier, ItemStack> stackCache = new HashMap<>();
		private long lastNanos = System.nanoTime();

		private CooldownsHud(Module module) {
			super("cooldowns", module, 8f, 150f);
		}

		@Override
		public boolean isVisible() {
			if (!module.enabled) {
				return false;
			}
			if (mc().screen instanceof ChatScreen) {
				return true;
			}
			return hasActiveCooldowns();
		}

		@Override
		public float width() {
			float maxW = headerWidth();
			for (RowEntry entry : collectDisplayEntries()) {
				float rowW = leftPillWidth(entry.timer()) + PILL_GAP + namePillWidth(entry.name());
				if (rowW > maxW) {
					maxW = rowW;
				}
			}
			for (AnimatedRow row : animatedRows.values()) {
				float rowW = leftPillWidth(row.entry.timer()) + PILL_GAP + namePillWidth(row.entry.name());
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

			float guiScale = (float) mc().getWindow().getGuiScale();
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

				float lw = leftPillWidth(row.entry.timer());
				SdfRenderer.glass(g, x, drawY, lw, ROW_H, ROW_R, ROW_GLASS, rowAlpha);
				SdfRenderer.rect(g, x, drawY, lw, ROW_H, ROW_R, withAlpha(ROW_TINT, rowAlpha));

				if (!row.entry.stack().isEmpty() && rowAlpha > 0.35f) {
					float ix = snapPixel(x + 4f, guiScale);
					float iy = snapPixel(midY - ITEM_ICON_SIZE / 2f, guiScale);
					g.pose().pushMatrix();
					g.pose().translate(ix, iy);
					g.pose().scale(ITEM_SCALE, ITEM_SCALE);
					g.renderItem(row.entry.stack(), 0, 0);
					g.pose().popMatrix();
				}

				float cx = x + 4f + ITEM_ICON_SIZE + 3.5f;
				SdfRenderer.rect(g, cx - 0.4f, midY - 3f, 0.8f, 6f, 0.4f, withAlpha(DIVIDER, rowAlpha));
				cx += 3.5f;
				float timerSpace = x + lw - 4.5f - cx;
				float timerW = MsdfText.width(row.entry.timer(), ROW_TEXT_SIZE);
				drawCenteredText(g, row.entry.timer(), cx + Math.max(0f, (timerSpace - timerW) / 2f), midY, ROW_TEXT_SIZE, withAlpha(TEXT, rowAlpha));

				float nx = x + lw + PILL_GAP;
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

		private boolean hasActiveCooldowns() {
			Minecraft mc = mc();
			if (mc.player == null) {
				return false;
			}
			ItemCooldowns cd = mc.player.getCooldowns();
			for (ItemCooldowns.CooldownInstance inst : cd.cooldowns.values()) {
				if (inst.endTime > cd.tickCount) {
					return true;
				}
			}
			return false;
		}

		private List<RowEntry> collectDisplayEntries() {
			List<RowEntry> out = new ArrayList<>();
			Minecraft mc = mc();
			if (mc.player != null) {
				ItemCooldowns cd = mc.player.getCooldowns();
				refreshInventoryCache(mc.player.getInventory(), cd);
				for (Map.Entry<Identifier, ItemCooldowns.CooldownInstance> entry : cd.cooldowns.entrySet()) {
					int rem = entry.getValue().endTime - cd.tickCount;
					if (rem <= 0) {
						continue;
					}
					Identifier group = entry.getKey();
					ItemStack stack = resolveStack(group);
					String name = formatName(stack, group);
					out.add(new RowEntry("cd:" + group, stack, formatCooldown(rem), name, rem));
				}
				out.sort(Comparator.comparingInt(RowEntry::remainingTicks).reversed());
			}
			if (out.isEmpty() && mc.screen instanceof ChatScreen) {
				out.add(new RowEntry("preview:pearl", new ItemStack(Items.ENDER_PEARL), "14.2s", "Ender Pearl", 284));
				out.add(new RowEntry("preview:gapple", new ItemStack(Items.ENCHANTED_GOLDEN_APPLE), "01:00", "Enchanted Golden Apple", 1200));
			}
			return out;
		}

		private void refreshInventoryCache(Inventory inv, ItemCooldowns cd) {
			int size = inv.getContainerSize();
			for (int i = 0; i < size; i++) {
				ItemStack stack = inv.getItem(i);
				if (stack.isEmpty()) {
					continue;
				}
				Identifier group = cd.getCooldownGroup(stack);
				stackCache.put(group, stack.copyWithCount(1));
			}
		}

		private ItemStack resolveStack(Identifier group) {
			ItemStack cached = stackCache.get(group);
			if (cached != null && !cached.isEmpty()) {
				return cached;
			}
			Item item = BuiltInRegistries.ITEM.getOptional(group).orElse(null);
			if (item != null && item != Items.AIR) {
				ItemStack stack = new ItemStack(item);
				stackCache.put(group, stack);
				return stack;
			}
			return new ItemStack(Items.CLOCK);
		}

		private float headerWidth() {
			return 6f + HEADER_ICON_SIZE + 4.5f + 4.5f + MsdfText.width(HEADER_TITLE, HEADER_TEXT_SIZE) + 6.5f;
		}

		private float leftPillWidth(String timer) {
			float w = 4f + ITEM_ICON_SIZE + 3.5f + 3.5f + MsdfText.width(timer, ROW_TEXT_SIZE) + 4.5f;
			return Math.max(MIN_LEFT_PILL_W, w);
		}

		private float namePillWidth(String name) {
			return 5f + MsdfText.width(name, ROW_TEXT_SIZE) + 5f;
		}
	}

	private static String formatCooldown(int remainingTicks) {
		if (remainingTicks >= 20 * 60) {
			int totalSeconds = Math.max(0, remainingTicks / 20);
			int hours = totalSeconds / 3600;
			int mins = (totalSeconds % 3600) / 60;
			int secs = totalSeconds % 60;
			if (hours > 0) {
				return String.format(Locale.ROOT, "%d:%02d:%02d", hours, mins, secs);
			}
			return String.format(Locale.ROOT, "%02d:%02d", mins, secs);
		}
		return String.format(Locale.ROOT, "%.1fs", Math.max(0.1f, remainingTicks / 20.0f));
	}

	private static String formatName(ItemStack stack, Identifier group) {
		if (!stack.isEmpty()) {
			String raw = stack.getHoverName().getString().replaceAll("[^\\x20-\\x7E]", "").trim();
			if (!raw.isEmpty()) {
				return raw;
			}
			Identifier itemKey = BuiltInRegistries.ITEM.getKey(stack.getItem());
			if (itemKey != null && !itemKey.equals(BuiltInRegistries.ITEM.getDefaultKey())) {
				return titleCasePath(itemKey.getPath());
			}
		}
		return titleCasePath(group.getPath());
	}

	private static String titleCasePath(String path) {
		if (path == null || path.isEmpty()) {
			return "Item";
		}
		StringBuilder sb = new StringBuilder();
		for (String part : path.split("_")) {
			if (part.isEmpty()) {
				continue;
			}
			if (!sb.isEmpty()) {
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.isEmpty() ? "Item" : sb.toString();
	}

	private static float snapPixel(float coord, float guiScale) {
		return guiScale > 0f ? Math.round(coord * guiScale) / guiScale : coord;
	}

	private static void drawCenteredText(GuiGraphics g, String text, float x, float centerY, float size, int color) {
		MsdfText.draw(g, text, x, centerY - 0.45f * size, size, color);
	}

	private static int withAlpha(int argb, float mul) {
		int a = Math.round((argb >>> 24) * Math.max(0f, Math.min(1f, mul)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
