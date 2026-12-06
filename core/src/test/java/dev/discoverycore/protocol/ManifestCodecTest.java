package dev.discoverycore.protocol;

import dev.discoverycore.protocol.HandshakePackets.ModList;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ManifestCodecTest {
    @Test void roundTripAndRejectTrailingBytes() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var sent = new ModList(1, 21, Map.of("fixture", "0.1.0+dev", "library", "2"));
            ModList.CODEC.encode(buffer, sent);
            buffer.markReaderIndex();
            assertEquals(sent, ModList.CODEC.decode(buffer));
            buffer.resetReaderIndex();
            buffer.writeByte(0);
            assertThrows(DecoderException.class, () -> ModList.CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test void duplicateIdAndMalformedIdFailDecode() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(1);
            buffer.writeLong(0);
            buffer.writeVarInt(2);
            buffer.writeUtf("fixture");
            buffer.writeUtf("1");
            buffer.writeUtf("fixture");
            buffer.writeUtf("2");
            assertThrows(DecoderException.class, () -> ModList.CODEC.decode(buffer));
            buffer.clear();
            buffer.writeVarInt(1);
            buffer.writeLong(0);
            buffer.writeVarInt(1);
            buffer.writeUtf("invalid mod!");
            buffer.writeUtf("1");
            assertThrows(DecoderException.class, () -> ModList.CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test void countAndFrameSizeAreBoundedBeforeReadingEntries() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (int invalid : new int[] { -1, 1025 }) {
                buffer.clear();
                buffer.writeVarInt(1);
                buffer.writeLong(0);
                buffer.writeVarInt(invalid);
                assertThrows(DecoderException.class, () -> ModList.CODEC.decode(buffer));
            }
            buffer.clear();
            buffer.writeZero(Manifest.MAX_BYTES + 1);
            assertThrows(DecoderException.class, () -> ModList.CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test void truncatedManifestAndOversizedStringFailDecode() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(1);
            buffer.writeLong(0);
            buffer.writeVarInt(1);
            buffer.writeUtf("fixture");
            assertThrows(RuntimeException.class, () -> ModList.CODEC.decode(buffer));
            buffer.clear();
            buffer.writeVarInt(1);
            buffer.writeLong(0);
            buffer.writeVarInt(1);
            buffer.writeUtf("x".repeat(65));
            buffer.writeUtf("1");
            assertThrows(DecoderException.class, () -> ModList.CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test void clientEnforcesSameBoundsAndCopiesInput() {
        var mods = new HashMap<>(Map.of("fixture", "1"));
        var manifest = new ModList(1, 4, mods);
        mods.put("fixture", "2");
        assertEquals("1", manifest.mods().get("fixture"));
        assertThrows(IllegalArgumentException.class, () -> new ModList(1, 4, Map.of("fixture", "line\nbreak")));
        for (int i = 0; i < 400; i++) mods.put("fixture" + i, "x".repeat(96));
        assertThrows(IllegalArgumentException.class, () -> new ModList(1, 4, mods));
    }
}
