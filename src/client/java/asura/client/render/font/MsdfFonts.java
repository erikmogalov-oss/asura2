package asura.client.render.font;

import net.minecraft.resources.Identifier;

public final class MsdfFonts {
	public static final MsdfFont MAIN = MsdfFont.load(Identifier.fromNamespaceAndPath("asura", "textures/font/poppins.png"), "/assets/asura/font/poppins.json");

	public static final MsdfFont ICONS = MsdfFont.load(Identifier.fromNamespaceAndPath("asura", "textures/font/lucide.png"), "/assets/asura/font/lucide.json");

	public static final MsdfFont LOGO = MsdfFont.load(Identifier.fromNamespaceAndPath("asura", "textures/font/logo.png"), "/assets/asura/font/logo.json");

	private MsdfFonts() {
	}
}
