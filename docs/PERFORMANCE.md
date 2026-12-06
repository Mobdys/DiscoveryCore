# Measuring performance

Install the optional benchmark JAR and Fabric API in both dedicated-server profiles. It observes tick events and counts transport bytes on Netty connections. It records no packet contents. Record the JVM, heap limits, CPU, game version, mod versions and world seed beside each result.

Create two disposable copies of the same closed test world. First run an all-native compatible baseline. Then enable DiscoveryCore with the same content and workload. A workload should specify client loadouts, login schedule, travel path, view distance, loaded chunks, interactions and observation period. Start with two players, then repeat at 10, 25, 50 and 100 content mods with fixed player counts. Increase players independently up to the 100-player target. Repeat each combination in alternating order. Preserve disconnect and crash counts alongside timings.

Every 200 ticks the mod logs observed TPS from tick-start intervals, mean milliseconds between Fabric's start/end tick events, JVM process CPU in core equivalents, heap used, optional process RSS and socket payload bytes in each direction. Bytes include Minecraft compression/framing at the pipeline boundary and exclude TCP/IP overhead. Negative resource samples denote unavailable counters. Join latency covers TCP channel activation to Fabric play JOIN. Connection failures must be counted separately. A Windows/Linux RSS sample can differ from committed heap because it also measures native memory.

```sh
python scripts/compare_runs.py baseline/logs/latest.log candidate/logs/latest.log
```

The comparator discards the first three tick windows by default, then reports median window metrics. It reports join samples separately across all completed connections. For tail latency and regression diagnosis retain the original logs and use JFR or a profiler during separate runs. The optional benchmark JAR has been compiled. Dedicated-server execution and comparative workload measurements remain open. The two-client smoke experiment measures correctness.
