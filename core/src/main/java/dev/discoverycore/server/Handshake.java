package dev.discoverycore.server;

import dev.discoverycore.protocol.Manifest;
import java.util.Map;
import java.util.Set;

/** Owned by exactly one server play network handler on the game thread. */
final class Handshake {
    enum Phase { WAIT_CHANNELS, WAIT_MANIFEST, READY, VIEWER, CLOSED }

    private final long nonce;
    private Phase phase = Phase.WAIT_CHANNELS;
    private Set<String> matches = Set.of();

    Handshake(long nonce) {
        this.nonce = nonce;
    }

    Phase phase() { return phase; }
    long nonce() { return nonce; }
    Set<String> matches() { return matches; }

    void challenge() {
        if (phase != Phase.WAIT_CHANNELS) throw new IllegalStateException("Challenge already issued");
        phase = Phase.WAIT_MANIFEST;
    }

    boolean accept(int version, long response, Map<String, String> mods, Map<String, String> required) {
        if (phase != Phase.WAIT_MANIFEST || version != Manifest.VERSION || response != nonce) {
            close();
            return false;
        }
        matches = Manifest.matching(mods, required);
        phase = Phase.READY;
        return true;
    }

    void viewer() {
        if (phase != Phase.WAIT_CHANNELS) throw new IllegalStateException("Challenge already issued");
        phase = Phase.VIEWER;
    }

    void close() {
        phase = Phase.CLOSED;
        matches = Set.of();
    }
}
