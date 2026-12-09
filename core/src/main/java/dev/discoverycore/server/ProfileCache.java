package dev.discoverycore.server;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Bounded LRU cache of connection-scoped content profiles keyed by manifest revision and
 * canonical sorted matched mod IDs. Connections sharing the exact same capability set reuse
 * one immutable snapshot without mutating authoritative server registries.
 */
public final class ProfileCache {
    public enum AccessMode { VANILLA_PROJECTION, MATCHED_ADAPTED }

    public record ProfileKey(int manifestVersion, List<String> matchedMods) {
        public ProfileKey {
            if (manifestVersion < 0) throw new IllegalArgumentException("Negative manifest version");
            matchedMods = matchedMods.stream().distinct().sorted().toList();
        }

        public static ProfileKey viewer(int manifestVersion) {
            return new ProfileKey(manifestVersion, List.of());
        }

        public static ProfileKey of(int manifestVersion, Collection<String> matched) {
            return new ProfileKey(manifestVersion, List.copyOf(matched));
        }

        public String fingerprint() {
            return "v" + manifestVersion + ":" + (matchedMods.isEmpty() ? "viewer" : String.join(",", matchedMods));
        }
    }

    public record Snapshot(ProfileKey key, long revision, Map<String, AccessMode> namespaces) {
        public Snapshot {
            Objects.requireNonNull(key);
            namespaces = Collections.unmodifiableMap(new TreeMap<>(namespaces));
        }

        public AccessMode modeFor(String namespace) {
            return namespaces.getOrDefault(namespace, AccessMode.VANILLA_PROJECTION);
        }
    }

    private final int maxEntries;
    private final Map<ProfileKey, Snapshot> entries;
    private long revision;
    private long hits;
    private long misses;
    private long evictions;

    public ProfileCache(int maxEntries) {
        if (maxEntries < 1) throw new IllegalArgumentException("Cache bound must be >= 1");
        this.maxEntries = maxEntries;
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<ProfileKey, Snapshot> eldest) {
                if (size() > ProfileCache.this.maxEntries) {
                    evictions++;
                    return true;
                }
                return false;
            }
        };
    }

    public synchronized Snapshot resolve(ProfileKey key, Set<String> adaptedNamespaces) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(adaptedNamespaces);
        Snapshot existing = entries.get(key);
        if (existing != null) {
            hits++;
            return existing;
        }
        misses++;
        var modes = new TreeMap<String, AccessMode>();
        Set<String> matched = Set.copyOf(key.matchedMods());
        for (String ns : adaptedNamespaces) {
            modes.put(ns, matched.contains(ns) ? AccessMode.MATCHED_ADAPTED : AccessMode.VANILLA_PROJECTION);
        }
        Snapshot created = new Snapshot(key, ++revision, modes);
        entries.put(key, created);
        return created;
    }

    public synchronized void clear() {
        entries.clear();
        hits = 0;
        misses = 0;
        evictions = 0;
    }

    public synchronized int size() { return entries.size(); }
    public int capacity() { return maxEntries; }
    public synchronized long hits() { return hits; }
    public synchronized long misses() { return misses; }
    public synchronized long evictions() { return evictions; }
    public synchronized long revision() { return revision; }
}
