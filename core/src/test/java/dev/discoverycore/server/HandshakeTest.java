package dev.discoverycore.server;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class HandshakeTest {
    private static final Map<String, String> REQUIRED = Map.of("calibration", "1", "dependency", "2");

    @Test void missingClientChannelsSettleIntoViewerWithoutFeatureAccess() {
        var session = new Handshake(12);
        session.viewer();
        assertEquals(Handshake.Phase.VIEWER, session.phase());
        assertTrue(session.matches().isEmpty());
        assertFalse(session.accept(1, 12, REQUIRED, REQUIRED));
    }

    @Test void connectionsKeepIndependentMatches() {
        var installed = new Handshake(7);
        var absent = new Handshake(8);
        installed.challenge();
        absent.challenge();
        assertTrue(installed.accept(1, 7, REQUIRED, REQUIRED));
        assertTrue(absent.accept(1, 8, Map.of("dependency", "1"), REQUIRED));
        assertEquals(Set.of("calibration", "dependency"), installed.matches());
        assertTrue(absent.matches().isEmpty());
        absent.close();
        assertEquals(Handshake.Phase.READY, installed.phase());
    }

    @Test void duplicateOrOutOfOrderManifestClosesSessionAndRevokesFeatures() {
        var session = new Handshake(7);
        assertFalse(session.accept(1, 7, REQUIRED, REQUIRED));
        assertEquals(Handshake.Phase.CLOSED, session.phase());
        var another = new Handshake(7);
        another.challenge();
        assertTrue(another.accept(1, 7, REQUIRED, REQUIRED));
        assertFalse(another.accept(1, 7, REQUIRED, REQUIRED));
        assertTrue(another.matches().isEmpty());
    }

    @Test void oldNonceAndUnsupportedVersionAreRejected() {
        var stale = new Handshake(7);
        stale.challenge();
        assertFalse(stale.accept(1, 8, REQUIRED, REQUIRED));
        var future = new Handshake(7);
        future.challenge();
        assertFalse(future.accept(2, 7, REQUIRED, REQUIRED));
    }

    @Test void unrelatedReportsAreDiscardedAndMissingDependenciesRemainMissing() {
        var session = new Handshake(7);
        session.challenge();
        assertTrue(session.accept(1, 7, Map.of("calibration", "1", "unrelated", "2"), REQUIRED));
        assertEquals(Set.of("calibration"), session.matches());
    }
}
