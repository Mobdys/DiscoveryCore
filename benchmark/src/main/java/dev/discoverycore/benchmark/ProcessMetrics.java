package dev.discoverycore.benchmark;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

final class ProcessMetrics {
    private static final String OS = System.getProperty("os.name").toLowerCase(Locale.ROOT);

    static long cpuNanos() {
        var bean = ManagementFactory.getOperatingSystemMXBean();
        return bean instanceof com.sun.management.OperatingSystemMXBean os ? os.getProcessCpuTime() : -1;
    }

    static long residentBytes() {
        try {
            if (OS.startsWith("windows")) {
                // PROCESS_MEMORY_COUNTERS begins with two DWORDs, PeakWorkingSetSize, WorkingSetSize.
                int size = 8 + 8 * Native.SIZE_T_SIZE;
                try (Memory counters = new Memory(size)) {
                    counters.setInt(0, size);
                    int ok = Windows.RSS.invokeInt(new Object[]{Pointer.createConstant(-1L), counters, size});
                    if (ok != 0) {
                        return Native.SIZE_T_SIZE == 8 ? counters.getLong(16) : Integer.toUnsignedLong(counters.getInt(12));
                    }
                }
            } else if (OS.startsWith("linux")) {
                for (String line : Files.readAllLines(Path.of("/proc/self/status"))) {
                    if (line.startsWith("VmRSS:")) {
                        return 1024L * Long.parseLong(line.split("\\s+")[1]);
                    }
                }
            }
        } catch (IOException | RuntimeException | LinkageError unavailable) {
            // Optional sample. Keep the other measurements on unsupported hosts.
        }
        return -1;
    }

    private static final class Windows {
        static final Function RSS = NativeLibrary.getInstance("psapi").getFunction("GetProcessMemoryInfo", Function.ALT_CONVENTION);
    }

    private ProcessMetrics() {}
}
