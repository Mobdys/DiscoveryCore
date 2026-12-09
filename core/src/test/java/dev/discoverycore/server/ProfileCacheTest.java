package dev.discoverycore.server;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ProfileCacheTest {
    private static final Set<String> ADAPTED = Set.of("plush_teddy", "nether_ores_reborn");

    @Test void identicalModSetsShareCachedSnapshotRegardlessOfOrder() {
        var cache = new ProfileCache(8);
        var keyA = ProfileCache.ProfileKey.of(1, List.of("plush_teddy", "nether_ores_reborn", "plush_teddy"));
        var keyB = ProfileCache.ProfileKey.of(1, List.of("nether_ores_reborn", "plush_teddy"));

        var snapA = cache.resolve(keyA, ADAPTED);
        var snapB = cache.resolve(keyB, ADAPTED);

        assertSame(snapA, snapB);
        assertEquals(1, cache.misses());
        assertEquals(1, cache.hits());
        assertEquals(1, snapA.revision());
        assertEquals(ProfileCache.AccessMode.MATCHED_ADAPTED, snapA.modeFor("plush_teddy"));
        assertEquals(ProfileCache.AccessMode.MATCHED_ADAPTED, snapA.modeFor("nether_ores_reborn"));
        assertEquals(ProfileCache.AccessMode.VANILLA_PROJECTION, snapA.modeFor("unknown_mod"));
    }

    @Test void vanillaPartialAndFullProfilesStayIndependent() {
        var cache = new ProfileCache(8);
        var vanilla = cache.resolve(ProfileCache.ProfileKey.viewer(1), ADAPTED);
        var partial = cache.resolve(ProfileCache.ProfileKey.of(1, List.of("plush_teddy")), ADAPTED);
        var full = cache.resolve(ProfileCache.ProfileKey.of(1, List.of("plush_teddy", "nether_ores_reborn")), ADAPTED);

        assertEquals(ProfileCache.AccessMode.VANILLA_PROJECTION, vanilla.modeFor("plush_teddy"));
        assertEquals(ProfileCache.AccessMode.VANILLA_PROJECTION, vanilla.modeFor("nether_ores_reborn"));
        assertEquals(ProfileCache.AccessMode.MATCHED_ADAPTED, partial.modeFor("plush_teddy"));
        assertEquals(ProfileCache.AccessMode.VANILLA_PROJECTION, partial.modeFor("nether_ores_reborn"));
        assertEquals(ProfileCache.AccessMode.MATCHED_ADAPTED, full.modeFor("plush_teddy"));
        assertEquals(ProfileCache.AccessMode.MATCHED_ADAPTED, full.modeFor("nether_ores_reborn"));
        assertEquals("v1:viewer", vanilla.key().fingerprint());
        assertEquals("v1:plush_teddy", partial.key().fingerprint());
        assertEquals(3, cache.size());
    }

    @Test void cacheEnforcesLruBoundAndCountsEvictions() {
        var cache = new ProfileCache(2);
        var k1 = ProfileCache.ProfileKey.of(1, List.of("mod_a"));
        var k2 = ProfileCache.ProfileKey.of(1, List.of("mod_b"));
        var k3 = ProfileCache.ProfileKey.of(1, List.of("mod_c"));

        cache.resolve(k1, ADAPTED);
        cache.resolve(k2, ADAPTED);
        cache.resolve(k1, ADAPTED); // refresh k1 so k2 is least recently used
        cache.resolve(k3, ADAPTED); // evicts k2

        assertEquals(2, cache.size());
        assertEquals(1, cache.evictions());
        assertEquals(1, cache.hits());
        assertEquals(3, cache.misses());

        // k1 must still hit, while k2 must miss and trigger another eviction
        long hitsBefore = cache.hits();
        cache.resolve(k1, ADAPTED);
        assertEquals(hitsBefore + 1, cache.hits());
        cache.resolve(k2, ADAPTED);
        assertEquals(2, cache.evictions());
    }
}
