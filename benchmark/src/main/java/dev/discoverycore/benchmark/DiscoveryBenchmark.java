package dev.discoverycore.benchmark;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Writes one comparable measurement window per 200 simulation ticks. */
public final class DiscoveryBenchmark implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("DiscoveryBenchmark");
    private static final int WINDOW = 200;
    private int ticks;
    private long started, tickStart, busy, cpuStart, rxStart, txStart;

    @Override
    public void onInitialize() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            tickStart = System.nanoTime();
            if (ticks == 0) {
                started = tickStart;
                cpuStart = ProcessMetrics.cpuNanos();
                rxStart = WireMetrics.RECEIVED.sum();
                txStart = WireMetrics.SENT.sum();
                busy = 0;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(this::sample);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            Long start = WireMetrics.takeStart(handler.getRemoteAddress());
            if (start != null) LOG.info("DC_JOIN_MS {}", (System.nanoTime() - start) / 1_000_000.0);
        });
    }

    private void sample(MinecraftServer server) {
        long now = System.nanoTime();
        busy += now - tickStart;
        if (++ticks < WINDOW) return;
        // Adjacent windows start one tick apart. Measure TPS over the 199 actual start intervals.
        double tps = (WINDOW - 1) * 1e9 / Math.max(1, tickStart - started);
        long elapsed = Math.max(1, now - started);
        long cpu = ProcessMetrics.cpuNanos();
        double cpuCores = cpuStart < 0 || cpu < cpuStart ? -1 : (double) (cpu - cpuStart) / elapsed;
        long heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
        LOG.info(String.format(Locale.ROOT,
                "DC_WINDOW players=%d tps=%.3f mspt=%.3f cpuCores=%.3f heapBytes=%d rssBytes=%d rxBytes=%d txBytes=%d seconds=%.6f",
                server.getPlayerCount(), tps, busy / (WINDOW * 1e6), cpuCores, heap, ProcessMetrics.residentBytes(),
                WireMetrics.RECEIVED.sum() - rxStart, WireMetrics.SENT.sum() - txStart, elapsed / 1e9));
        ticks = 0;
    }
}
