package dev.discoverycore.fixture;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;

public record PulsePayload(BlockPos position, boolean lit) implements CustomPacketPayload {
    public static final Type<PulsePayload> ID = new Type<>(Identifier.fromNamespaceAndPath(DiscoveryFixture.MOD_ID, "pulse"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PulsePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PulsePayload::position, ByteBufCodecs.BOOL, PulsePayload::lit, PulsePayload::new);

    @Override
    public Type<PulsePayload> type() {
        return ID;
    }
}
