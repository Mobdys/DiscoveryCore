package dev.discoverycore.protocol;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Wire limits are checked on both peers, before accepting connection state. */
public final class Manifest {
    public static final int VERSION = 1;
    public static final int MAX_MODS = 1024;
    public static final int MAX_ID = 64;
    public static final int MAX_VERSION = 96;
    public static final int MAX_BYTES = 30 * 1024;
    private static final Pattern MOD_ID = Pattern.compile("[a-z][a-z0-9_-]{1,63}");

    private Manifest() {}

    public static boolean validId(String id) {
        return id != null && MOD_ID.matcher(id).matches();
    }

    public static boolean validVersion(String version) {
        return version != null && !version.isEmpty() && version.length() <= MAX_VERSION
                && version.chars().allMatch(c -> c >= 32 && c <= 126);
    }

    public static Map<String, String> checked(Map<String, String> mods) {
        if (mods.size() > MAX_MODS) throw new IllegalArgumentException("Too many mod entries");
        // Revision, nonce and count use at most 15 bytes at the v1 limits.
        int bytes = 15;
        for (var entry : mods.entrySet()) {
            String id = entry.getKey();
            String version = entry.getValue();
            if (!validId(id) || !validVersion(version)) {
                throw new IllegalArgumentException("Invalid mod ID or version");
            }
            // Each allowed string fits a one-byte VarInt length, since it is ASCII.
            bytes += 2 + id.length() + version.length();
            if (bytes > MAX_BYTES) throw new IllegalArgumentException("Manifest exceeds byte budget");
        }
        return Map.copyOf(mods);
    }

    public static Set<String> matching(Map<String, String> reported, Map<String, String> required) {
        Set<String> matches = new HashSet<>();
        required.forEach((id, version) -> {
            if (version.equals(reported.get(id))) matches.add(id);
        });
        return Set.copyOf(matches);
    }
}
