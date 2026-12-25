package asura.client.mixin;

import asura.client.modules.impl.combat.AimAssistModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class AimClientPacketListenerMixin {
	@Inject(method = "handleDamageEvent", at = @At("HEAD"), require = 0)
	private void asura$aimDamage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		AimAssistModule.onDamage(packet);
	}
}
