package dev.discoverycore.server;

import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import eu.pb4.polymer.rsm.api.RegistrySyncUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.event.registry.RegistryAttributeHolder;
import net.fabricmc.fabric.api.modprotocol.v1.ModProtocol;
import net.fabricmc.fabric.api.modprotocol.v1.ModProtocolRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * Audits Fabric-synchronized registries and ModProtocol requirements without disabling or bypassing
 * Fabric Registry Sync. Produces exact diagnostics when unadapted content blocks vanilla admission.
 */
public final class RegistryAudit {
    private static final Set<String> BUILTIN_NAMESPACES = Set.of("minecraft", "brigadier");

    public record Report(
            Map<String, Map<String, Integer>> adapted,
            Map<String, Map<String, Integer>> unadapted,
            List<String> requiredClientProtocols) {

        public Report {
            adapted = freezeNested(adapted);
            unadapted = freezeNested(unadapted);
            requiredClientProtocols = List.copyOf(requiredClientProtocols);
        }

        public boolean vanillaAdmissionReady() {
            return unadapted.isEmpty() && requiredClientProtocols.isEmpty();
        }

        public String summary() {
            if (vanillaAdmissionReady()) {
                return "vanilla admission ready (" + adapted.size() + " adapted namespaces, 0 unadapted synced namespaces)";
            }
            var parts = new ArrayList<String>();
            if (!unadapted.isEmpty()) {
                parts.add("unadapted synced namespaces=" + formatNamespaceCounts(unadapted));
            }
            if (!requiredClientProtocols.isEmpty()) {
                parts.add("required client mod protocols=" + requiredClientProtocols);
            }
            return "vanilla clients rejected in CONFIGURATION (" + String.join("; ", parts) + ")";
        }

        private static String formatNamespaceCounts(Map<String, Map<String, Integer>> data) {
            var list = new ArrayList<String>();
            for (var entry : data.entrySet()) {
                int total = entry.getValue().values().stream().mapToInt(Integer::intValue).sum();
                list.add(entry.getKey() + "[" + total + " entries across " + entry.getValue().size() + " registries: "
                        + entry.getValue() + "]");
            }
            return String.join(", ", list);
        }

        private static Map<String, Map<String, Integer>> freezeNested(Map<String, Map<String, Integer>> input) {
            var outer = new TreeMap<String, Map<String, Integer>>();
            for (var entry : input.entrySet()) {
                outer.put(entry.getKey(), Collections.unmodifiableMap(new TreeMap<>(entry.getValue())));
            }
            return Collections.unmodifiableMap(outer);
        }
    }

    private RegistryAudit() {}

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Report inspect() {
        var adapted = new TreeMap<String, Map<String, Integer>>();
        var unadapted = new TreeMap<String, Map<String, Integer>>();

        for (Identifier registryId : BuiltInRegistries.REGISTRY.keySet()) {
            Registry registry = BuiltInRegistries.REGISTRY.getValue(registryId);
            if (registry == null) continue;
            var holder = RegistryAttributeHolder.get(registry);
            if (!holder.hasAttribute(RegistryAttribute.SYNCED)) continue;
            if (holder.hasAttribute(RegistryAttribute.OPTIONAL)) continue;

            String regName = registryId.toString();
            for (Object entry : registry) {
                if (entry == null) continue;
                Identifier key = registry.getKey(entry);
                if (key == null || BUILTIN_NAMESPACES.contains(key.getNamespace())) continue;
                boolean isAdapted = RegistrySyncUtils.isServerEntry(registry, entry)
                        || PolymerSyncedObject.getSyncedObject(registry, entry) != null;
                var target = isAdapted ? adapted : unadapted;
                target.computeIfAbsent(key.getNamespace(), k -> new TreeMap<>())
                        .merge(regName, 1, Integer::sum);
            }
        }

        var requiredProtocols = new ArrayList<String>();
        for (ModProtocol protocol : ModProtocolRegistry.getAll()) {
            if (protocol.requireOnClient() != null && !protocol.requireOnClient().isEmpty()) {
                requiredProtocols.add(protocol.id() + "(" + protocol.requireOnClient() + ")");
            }
        }
        Collections.sort(requiredProtocols);
        return new Report(adapted, unadapted, requiredProtocols);
    }
}
