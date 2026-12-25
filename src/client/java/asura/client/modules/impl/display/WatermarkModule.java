package asura.client.modules.impl.display;

import asura.client.hud.HudElement;
import asura.client.hud.HudManager;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.setting.MultiSetting;
import asura.client.render.font.MsdfText;
import asura.client.render.sdf.SdfRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

public final class WatermarkModule extends Module {
	private static final int ACCENT = 0xFF6D70F2;
	private static final int PANEL = 0xB808080B;
	private static final int SIDEBAR = 0x26000000;
	private static final int SHADOW = 0x6E000000;
	private static final int TEXT = 0xFFF2F2F5;
	private static final int TEXT_DIM = 0xFF8C8C94;
	private static final int DIVIDER = 0x24FFFFFF;

	private static final float HEIGHT = 18f;
	private static final float RADIUS = 4.5f;
	private static final float PILL_GAP = 3.5f;
	private static final float TEXT_SIZE = 7f;
	private static final float NAME_SIZE = 7.5f;
	private static final float LOGO_SIZE = 10.5f;
	private static final float PAD_X = 6.5f;
	private static final float SEP_GAP = 5f;

	public final MultiSetting info = add(new MultiSetting("Info", List.of("FPS", "Ping", "Server"), "FPS", "Ping", "Server"));
	public final HudElement hud;

	public WatermarkModule() {
		super("Watermark", "Client watermark with session info", Category.DISPLAY);
		this.hud = new WatermarkHud(this);
		HudManager.register(this.hud);
	}

	@Override
	protected boolean defaultEnabled() {
		return true;
	}

	private record InfoPart(String primary, String secondary) {
		float width() {
			float w = MsdfText.width(primary, TEXT_SIZE);
			if (!secondary.isEmpty()) {
				w += MsdfText.width(secondary, TEXT_SIZE);
			}
			return w;
		}
	}

	private final class WatermarkHud extends HudElement {
		private WatermarkHud(Module module) {
			super("watermark", module, 8f, 8f);
		}

		@Override
		public float width() {
			float logoW = HEIGHT;
			float nameW = MsdfText.width("Asura", NAME_SIZE) + PAD_X * 2f;
			List<InfoPart> parts = collectParts();
			if (parts.isEmpty()) {
				return logoW + PILL_GAP + nameW;
			}
			return logoW + PILL_GAP + nameW + PILL_GAP + infoPillWidth(parts);
		}

		@Override
		public float height() {
			return HEIGHT;
		}

		@Override
		public void render(GuiGraphics g, float x, float y, float alpha) {
			float logoW = HEIGHT;
			drawPill(g, x, y, logoW, HEIGHT, alpha);
			float logoOffset = (HEIGHT - LOGO_SIZE) / 2f;
			MsdfText.logo(g, x + logoOffset, y + logoOffset, LOGO_SIZE, withAlpha(ACCENT, alpha));

			float nameX = x + logoW + PILL_GAP;
			float nameW = MsdfText.width("Asura", NAME_SIZE) + PAD_X * 2f;
			drawPill(g, nameX, y, nameW, HEIGHT, alpha);
			drawCenteredText(g, "Asura", nameX + PAD_X, y + HEIGHT / 2f, NAME_SIZE, withAlpha(TEXT, alpha));

			List<InfoPart> parts = collectParts();
			if (parts.isEmpty()) {
				return;
			}

			float infoX = nameX + nameW + PILL_GAP;
			float infoW = infoPillWidth(parts);
			drawPill(g, infoX, y, infoW, HEIGHT, alpha);

			float cursor = infoX + PAD_X;
			float midY = y + HEIGHT / 2f;
			for (int i = 0; i < parts.size(); i++) {
				InfoPart part = parts.get(i);
				drawCenteredText(g, part.primary(), cursor, midY, TEXT_SIZE, withAlpha(TEXT, alpha));
				cursor += MsdfText.width(part.primary(), TEXT_SIZE);
				if (!part.secondary().isEmpty()) {
					drawCenteredText(g, part.secondary(), cursor, midY, TEXT_SIZE, withAlpha(TEXT_DIM, alpha));
					cursor += MsdfText.width(part.secondary(), TEXT_SIZE);
				}
				if (i + 1 < parts.size()) {
					cursor += SEP_GAP;
					SdfRenderer.rect(g, cursor - 0.4f, midY - 3.5f, 0.8f, 7f, 0.4f, withAlpha(DIVIDER, alpha));
					cursor += SEP_GAP;
				}
			}
		}

		private List<InfoPart> collectParts() {
			List<InfoPart> parts = new ArrayList<>(3);
			Minecraft mc = mc();
			if (info.isSelected("FPS")) {
				parts.add(new InfoPart(Integer.toString(mc.getFps()), " fps"));
			}
			if (info.isSelected("Ping")) {
				parts.add(new InfoPart(Integer.toString(resolvePing(mc)), " ms"));
			}
			if (info.isSelected("Server")) {
				parts.add(new InfoPart(resolveServer(mc), ""));
			}
			return parts;
		}

		private float infoPillWidth(List<InfoPart> parts) {
			float w = PAD_X * 2f;
			for (int i = 0; i < parts.size(); i++) {
				w += parts.get(i).width();
				if (i + 1 < parts.size()) {
					w += SEP_GAP * 2f;
				}
			}
			return w;
		}
	}

	private static void drawPill(GuiGraphics g, float x, float y, float w, float h, float alpha) {
		SdfRenderer.shadow(g, x, y, w, h, RADIUS, withAlpha(SHADOW, alpha));
		SdfRenderer.glass(g, x, y, w, h, RADIUS, PANEL, alpha);
		SdfRenderer.rect(g, x, y, w, h, RADIUS, withAlpha(SIDEBAR, alpha));
	}

	private static void drawCenteredText(GuiGraphics g, String text, float x, float centerY, float size, int color) {
		MsdfText.draw(g, text, x, centerY - 0.45f * size, size, color);
	}

	private static int resolvePing(Minecraft mc) {
		if (mc.isLocalServer() || mc.hasSingleplayerServer()) {
			return 0;
		}
		ClientPacketListener connection = mc.getConnection();
		if (connection != null && mc.player != null) {
			PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
			if (info != null) {
				return Math.max(0, info.getLatency());
			}
		}
		ServerData server = mc.getCurrentServer();
		return server != null && server.ping > 0 ? (int) server.ping : 0;
	}

	private static String resolveServer(Minecraft mc) {
		if (mc.isLocalServer() || mc.hasSingleplayerServer()) {
			return "local";
		}
		ServerData server = mc.getCurrentServer();
		if (server == null || server.ip == null || server.ip.isBlank()) {
			return "local";
		}
		String clean = server.ip.replaceAll("[^\\x20-\\x7E]", "").trim();
		return clean.isEmpty() ? "local" : clean;
	}

	private static int withAlpha(int argb, float mul) {
		int a = Math.round((argb >>> 24) * Math.max(0f, Math.min(1f, mul)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
