package asura.client.mixin;

import asura.client.hud.HudManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	@Inject(method = "render", at = @At("TAIL"))
	private void asura$renderHudEditor(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		HudManager.renderChatEditor(graphics, mouseX, mouseY);
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void asura$endHudDrag(CallbackInfo ci) {
		HudManager.endDrag();
	}
}
