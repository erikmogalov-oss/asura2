package asura.client.mixin;

import asura.client.alt.AltManager;
import asura.client.alt.AltManagerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
	@Inject(method = "init", at = @At("TAIL"))
	private void asura$addAltManager(CallbackInfo ci) {
		TitleScreen screen = (TitleScreen) (Object) this;
		AltManager.load();

		int center = screen.width / 2;
		Button multiplayer = asura$findButton(screen, Component.translatable("menu.multiplayer"));
		int x;
		int y;
		int width;
		if (multiplayer != null) {
			// Share the Multiplayer row instead of covering the vanilla button.
			y = multiplayer.getY();
			multiplayer.setX(center - 100);
			multiplayer.setWidth(98);
			x = center + 2;
			width = 98;
		} else {
			Button quit = asura$findButton(screen, Component.translatable("menu.quit"));
			int bottom = quit != null ? quit.getBottom() : screen.height / 4 + 152;
			y = Math.min(bottom + 4, screen.height - 20);
			x = center - 100;
			width = 200;
		}

		((ScreenAccessor) screen).asura$addRenderableWidget(Button.builder(
			Component.literal("Alt Manager"),
			button -> Minecraft.getInstance().setScreen(new AltManagerScreen(screen)))
			.bounds(x, y, width, 20).build());
	}

	private static Button asura$findButton(TitleScreen screen, Component message) {
		for (GuiEventListener child : screen.children()) {
			if (child instanceof Button button && button.getMessage().equals(message)) {
				return button;
			}
		}
		return null;
	}
}
