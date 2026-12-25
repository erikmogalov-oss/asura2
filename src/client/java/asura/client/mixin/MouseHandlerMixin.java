package asura.client.mixin;

import asura.client.bind.BindManager;
import asura.client.hud.HudManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void asura$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
		if (window != minecraft.getWindow().handle()) {
			return;
		}
		BindManager.onMouse(buttonInfo.button(), action);
		if (minecraft.screen instanceof ChatScreen) {
			MouseHandler self = (MouseHandler) (Object) this;
			double mx = self.getScaledXPos(minecraft.getWindow());
			double my = self.getScaledYPos(minecraft.getWindow());
			if (action == GLFW.GLFW_PRESS && HudManager.mouseClicked(mx, my, buttonInfo.button())) {
				ci.cancel();
			} else if (action == GLFW.GLFW_RELEASE && HudManager.mouseReleased(mx, my, buttonInfo.button())) {
				ci.cancel();
			}
		}
	}

	@Inject(method = "onMove", at = @At("TAIL"))
	private void asura$onMouseMove(long window, double xpos, double ypos, CallbackInfo ci) {
		if (window == minecraft.getWindow().handle() && minecraft.screen instanceof ChatScreen && HudManager.isDragging()) {
			MouseHandler self = (MouseHandler) (Object) this;
			HudManager.mouseMoved(self.getScaledXPos(minecraft.getWindow()), self.getScaledYPos(minecraft.getWindow()));
		}
	}
}
