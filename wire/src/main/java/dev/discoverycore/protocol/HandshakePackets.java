package dev.discoverycore.protocol;

import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class HandshakePackets implements net.fabricmc.api.ModInitializer {

    private static boolean registered;

    @Override
    public void onInitialize() { register(); }

    public static synchronized void register() {
        if (registered) return;
        PayloadTypeRegistry.clientboundPlay().register(Hello.ID, Hello.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ModList.ID, ModList.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Ready.ID, Ready.CODEC);
        registered = true;
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("discoverycore", path));
    }

    public record Hello(int version, long nonce) implements CustomPacketPayload {
        public static final Type<Hello> ID = id("hello");
        public static final StreamCodec<FriendlyByteBuf, Hello> CODEC = StreamCodec.ofMember(
                (packet, buf) -> { buf.writeVarInt(packet.version); buf.writeLong(packet.nonce); },
                buf -> new Hello(buf.readVarInt(), buf.readLong()));
        public Type<Hello> type() { return ID; }
    }

    public record ModList(int version, long nonce, Map<String, String> mods) implements CustomPacketPayload {
        public static final Type<ModList> ID = id("manifest");
        public static final StreamCodec<FriendlyByteBuf, ModList> CODEC = StreamCodec.ofMember(ModList::write, ModList::read);

        public ModList {
            mods = Manifest.checked(mods);
        }

        private static ModList read(FriendlyByteBuf buf) {
            if (buf.readableBytes() > Manifest.MAX_BYTES) throw new DecoderException("Manifest exceeds byte budget");
            int revision = buf.readVarInt();
            long token = buf.readLong();
            int count = buf.readVarInt();
            if (count < 0 || count > Manifest.MAX_MODS) throw new DecoderException("Invalid manifest count");
            Map<String, String> mods = new HashMap<>();
            for (int i = 0; i < count; i++) {
                String id = buf.readUtf(Manifest.MAX_ID);
                String version = buf.readUtf(Manifest.MAX_VERSION);
                if (!Manifest.validId(id) || !Manifest.validVersion(version) || mods.put(id, version) != null) {
                    throw new DecoderException("Invalid or duplicate mod entry");
                }
            }
            if (buf.isReadable()) throw new DecoderException("Unexpected manifest data");
            return new ModList(revision, token, mods);
        }

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(version);
            buf.writeLong(nonce);
            buf.writeVarInt(mods.size());
            mods.forEach((id, value) -> {
                buf.writeUtf(id, Manifest.MAX_ID);
                buf.writeUtf(value, Manifest.MAX_VERSION);
            });
        }

        public Type<ModList> type() { return ID; }
    }

    public record Ready(int version) implements CustomPacketPayload {
        public static final Type<Ready> ID = id("ready");
        public static final StreamCodec<FriendlyByteBuf, Ready> CODEC = StreamCodec.ofMember(
                (packet, buf) -> buf.writeVarInt(packet.version), buf -> new Ready(buf.readVarInt()));
        public Type<Ready> type() { return ID; }
    }
}
