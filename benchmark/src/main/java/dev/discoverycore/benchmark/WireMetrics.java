package dev.discoverycore.benchmark;

import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;

import java.net.SocketAddress;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/** Counts lengths only. No packet body, address or identity is persisted. */
public final class WireMetrics {
    static final LongAdder RECEIVED = new LongAdder();
    static final LongAdder SENT = new LongAdder();
    private static final ConcurrentHashMap<SocketAddress, Long> STARTS = new ConcurrentHashMap<>();

    public static void attach(Channel channel) {
        SocketAddress remote = channel.remoteAddress();
        long opened = System.nanoTime();
        if (remote != null) {
            STARTS.put(remote, opened);
        }
        channel.pipeline().addFirst("discovery-benchmark", new ChannelDuplexHandler() {
            @Override
            public void channelRead(ChannelHandlerContext ctx, Object message) throws Exception {
                if (message instanceof ByteBuf buffer) {
                    RECEIVED.add(buffer.readableBytes());
                }
                super.channelRead(ctx, message);
            }

            @Override
            public void write(ChannelHandlerContext ctx, Object message, ChannelPromise promise) throws Exception {
                if (message instanceof ByteBuf buffer) {
                    SENT.add(buffer.readableBytes());
                }
                super.write(ctx, message, promise);
            }

            @Override
            public void channelInactive(ChannelHandlerContext ctx) throws Exception {
                if (remote != null) {
                    STARTS.remove(remote, opened);
                }
                super.channelInactive(ctx);
            }
        });
    }

    static Long takeStart(SocketAddress address) {
        return address == null ? null : STARTS.remove(address);
    }

    private WireMetrics() {}
}
