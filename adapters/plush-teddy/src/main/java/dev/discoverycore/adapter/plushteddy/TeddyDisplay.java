package dev.discoverycore.adapter.plushteddy;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.BlockAwareAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Eight-part vanilla block-display representation of Plush Teddy's teddy_bear_normal block.
 * Lives only at the network boundary; zero entities are persisted in the authoritative world.
 */
final class TeddyDisplay extends ElementHolder {
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    TeddyDisplay(BlockState state) {
        float yaw = facingRadians(state);
        // Torso & head (brown wool)
        part(Blocks.WOOL.brown(), 5, 2, 6, 6, 5, 4, yaw);
        part(Blocks.WOOL.brown(), 5, 7, 5, 6, 5, 6, yaw);
        // Snout (light tan oak planks)
        part(Blocks.OAK_PLANKS, 6, 7, 4, 4, 2, 2, yaw);
        // Left & right ears
        part(Blocks.DYED_TERRACOTTA.brown(), 4, 11, 7, 2, 2, 2, yaw);
        part(Blocks.DYED_TERRACOTTA.brown(), 10, 11, 7, 2, 2, 2, yaw);
        // Arms
        part(Blocks.WOOL.brown(), 3, 4, 6, 2, 3, 3, yaw);
        part(Blocks.WOOL.brown(), 11, 4, 6, 2, 3, 3, yaw);
        // Seated legs
        part(Blocks.DYED_TERRACOTTA.brown(), 4, 0, 4, 8, 2, 5, yaw);
    }

    private void part(Block material, int x, int y, int z, int w, int h, int d, float yaw) {
        var element = new BlockDisplayElement(material.defaultBlockState());
        // Rotate part offset around block center (8, 0, 8) in sixteenths.
        Vector3f local = new Vector3f(x / 16f - 0.5f, y / 16f - 0.5f, z / 16f - 0.5f);
        Quaternionf rot = new Quaternionf().rotationY(yaw);
        rot.transform(local);
        element.setTranslation(local);
        element.setLeftRotation(rot);
        element.setScale(new Vector3f(w / 16f, h / 16f, d / 16f));
        addElement(element);
    }

    private static float facingRadians(BlockState state) {
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return 0f;
        Direction dir = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return switch (dir) {
            case NORTH -> 0f;
            case SOUTH -> 180f * DEG_TO_RAD;
            case WEST -> 90f * DEG_TO_RAD;
            case EAST -> -90f * DEG_TO_RAD;
            default -> 0f;
        };
    }

    @Override
    public void notifyUpdate(HolderAttachment.UpdateType update) {
        super.notifyUpdate(update);
        if (update == BlockAwareAttachment.BLOCK_STATE_UPDATE) {
            tick();
        }
    }
}
