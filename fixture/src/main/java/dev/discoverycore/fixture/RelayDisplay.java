package dev.discoverycore.fixture;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.BlockAwareAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.util.Brightness;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3f;

/** Client-visible components attached to the real block. No entities are written to the world. */
final class RelayDisplay extends ElementHolder {
    private final BlockDisplayElement coil;

    RelayDisplay(BlockState state) {
        // Dimensions are in sixteenths of a block, measured from its bottom north-west corner.
        part(Blocks.POLISHED_DEEPSLATE, 0, 0, 0, 16, 3, 16);
        part(Blocks.CUT_COPPER.waxed().unaffected(), 1, 3, 1, 14, 2, 14);
        part(Blocks.POLISHED_DEEPSLATE, 3, 5, 3, 10, 6, 10);
        coil = part(Blocks.COPPER_BLOCK.waxed().oxidized(), 2, 6, 2, 12, 4, 12);
        part(Blocks.CUT_COPPER.waxed().unaffected(), 1, 11, 1, 14, 2, 14);
        part(Blocks.POLISHED_DEEPSLATE, 2, 13, 2, 12, 1, 12);
        part(Blocks.GOLD_BLOCK, 3, 14, 5, 3, 2, 6);
        part(Blocks.GOLD_BLOCK, 10, 14, 5, 3, 2, 6);
        updateCoil(state);
    }

    private BlockDisplayElement part(Block material, int x, int y, int z, int width, int height, int depth) {
        var element = new BlockDisplayElement(material.defaultBlockState());
        element.setTranslation(new Vector3f(x / 16f - .5f, y / 16f - .5f, z / 16f - .5f));
        element.setScale(new Vector3f(width / 16f, height / 16f, depth / 16f));
        return addElement(element);
    }

    private void updateCoil(BlockState state) {
        boolean lit = state.getValue(BlockStateProperties.LIT);
        coil.setBlockState((lit ? Blocks.SEA_LANTERN : Blocks.COPPER_BLOCK.waxed().oxidized()).defaultBlockState());
        coil.setBrightness(lit ? Brightness.FULL_BRIGHT : null);
    }

    @Override
    public void notifyUpdate(HolderAttachment.UpdateType update) {
        super.notifyUpdate(update);
        if (update == BlockAwareAttachment.BLOCK_STATE_UPDATE && getAttachment() instanceof BlockAwareAttachment attachment) {
            updateCoil(attachment.getBlockState());
            tick();
        }
    }
}
