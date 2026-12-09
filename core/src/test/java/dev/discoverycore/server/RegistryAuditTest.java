package dev.discoverycore.server;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class RegistryAuditTest {
    @Test void reportIsVanillaReadyWhenNoUnadaptedRegistriesOrRequiredProtocolsExist() {
        var report = new RegistryAudit.Report(
                Map.of("plush_teddy", Map.of("minecraft:block", 1, "minecraft:item", 1)),
                Map.of(),
                List.of());
        assertTrue(report.vanillaAdmissionReady());
        assertTrue(report.summary().contains("vanilla admission ready"));
        assertTrue(report.summary().contains("1 adapted namespaces"));
    }

    @Test void reportFlagsUnadaptedNamespacesAndRequiredModProtocolsClearly() {
        var report = new RegistryAudit.Report(
                Map.of("discovery_fixture", Map.of("minecraft:block", 1)),
                Map.of("create", Map.of("minecraft:block", 643, "minecraft:item", 693)),
                List.of("mod:example(1.0.0)"));
        assertFalse(report.vanillaAdmissionReady());
        assertTrue(report.summary().contains("CONFIGURATION"));
        assertTrue(report.summary().contains("create"));
        assertTrue(report.summary().contains("minecraft:block=643"));
        assertTrue(report.summary().contains("mod:example(1.0.0)"));
    }
}
