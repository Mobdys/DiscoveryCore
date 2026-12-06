package org.discoverycore.smoke.mixin;

import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.discoverycore.smoke.PackProbe;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class PackResponseProbe {
    @Inject(method = "handleResourcePackResponse", at = @At("RETURN"))
    private void discoverySmoke$recordPackResult(ServerboundResourcePackPacket packet, CallbackInfo ci) {
        if (PackProbe.ID.equals(packet.id())) {
            var listener = (ServerCommonPacketListenerImpl) (Object) this;
            LoggerFactory.getLogger("DiscoverySmoke").info("DC_SMOKE_PACK_REPLY player={} status={}",
                    listener.getOwner().name(), packet.action());
        }
    }
}
