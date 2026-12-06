package dev.discoverycore.fixture;

import dev.discoverycore.api.DiscoveryCoreApi;
import eu.pb4.polymer.core.api.block.PolymerBlock;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

final class PulseRelayBlock extends Block implements PolymerBlock, eu.pb4.polymer.virtualentity.api.BlockWithElementHolder {
    PulseRelayBlock(BlockBehaviour.Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.LIT);
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState();
    }

    @Override
    public eu.pb4.polymer.virtualentity.api.ElementHolder createElementHolder(net.minecraft.server.level.ServerLevel world,
                                                                              BlockPos pos, BlockState state) {
        return new RelayDisplay(state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player actor, BlockHitResult hit) {
        if (!actor.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!(actor instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        // Vanilla validates the interaction packet before invoking this method. Read the live
        // world and recheck the actor here so other callers cannot activate a stale target.
        BlockState live = world.getBlockState(pos);
        if (player.level() != world || !live.is(this) || player.isSpectator()
                || !player.isWithinBlockInteractionRange(pos, 0) || !player.mayInteract(player.level(), pos)) {
            return InteractionResult.FAIL;
        }
        if (!DiscoveryCoreApi.canUse(player, DiscoveryFixture.ACTIVATE)) {
            player.sendSystemMessage(Component.literal("The relay requires a compatible Discovery Fixture client."), true);
            DiscoveryFixture.LOGGER.info("DC_FIXTURE_DENIED player={} position={}", player.getGameProfile().name(), pos);
            return InteractionResult.FAIL;
        }
        BlockState next = live.cycle(BlockStateProperties.LIT);
        if (!world.setBlock(pos, next, Block.UPDATE_ALL)) {
            return InteractionResult.FAIL;
        }
        boolean lit = next.getValue(BlockStateProperties.LIT);
        ServerPlayNetworking.send(player, new PulsePayload(pos.immutable(), lit));
        DiscoveryFixture.LOGGER.info("DC_FIXTURE_ACTIVATED player={} position={} lit={}",
                player.getGameProfile().name(), pos, lit);
        return InteractionResult.CONSUME;
    }
}
