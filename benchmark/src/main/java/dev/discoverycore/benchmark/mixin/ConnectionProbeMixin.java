package dev.discoverycore.benchmark.mixin;

import dev.discoverycore.benchmark.WireMetrics;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class ConnectionProbeMixin {
    @Inject(method = "channelActive", at = @At("HEAD"))
    private void discoveryBenchmark$observeConnection(ChannelHandlerContext ctx, CallbackInfo ci) {
        if (((Connection) (Object) this).getReceiving() == PacketFlow.SERVERBOUND) {
            WireMetrics.attach(ctx.channel());
        }
    }
}
