package com.ghostipedia.cosmiccore.mixin;

import com.ghostipedia.cosmiccore.api.block.IBlockPattern;
import com.ghostipedia.cosmiccore.api.machine.multiblock.GroupedSlicePreviewSupport;

import com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.PatternState;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import net.minecraft.world.entity.player.Player;

import appeng.api.networking.IGrid;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Adds the {@code cosmiccore$autoBuild} hook (used by the Linked Terminal "build from ME network"
 * feature) onto GTCEu's {@link BlockPattern}.
 * <p>
 * TODO(8.0.0): the original implementation drove GTCEu's old pattern internals
 * (MultiblockState#getController/#update, SimplePredicate#limited/#common, LDLib BlockInfo), all of
 * which were rewritten in 8.0.0 to PatternState / BasePredicate / the new BlockPattern layout. The
 * body is shelved as a no-op for launch; reimplement against the new internals (or fold the feature
 * into the new Terminal behavior) before re-enabling auto-build.
 */
@Mixin(value = BlockPattern.class, remap = false)
public abstract class BlockPatternMixin implements IBlockPattern {

    @ModifyArg(method = "createStructureHelperFromSchemaInfo",
               at = @At(value = "INVOKE",
                        target = "Lcom/gregtechceu/gtceu/api/multiblock/util/StructureHelper;blockPattern(Lit/unimi/dsi/fastutil/ints/Int2IntMap;)Lcom/gregtechceu/gtceu/api/multiblock/util/StructureHelper;"),
               index = 0,
               require = 1)
    private Int2IntMap cosmiccore$preserveGroupedRepeats(Int2IntMap slices,
                                                         @Local(argsOnly = true) MultiblockSchemaInfo info) {
        for (var group : GroupedSlicePreviewSupport.variableGroups((BlockPattern) (Object) this)) {
            int key = GroupedSlicePreviewSupport.repeatKey(group.index());
            slices.put(key, Math.clamp(info.getUserSliceRepeats().getOrDefault(key, group.minRepeats()),
                    group.minRepeats(), group.maxRepeats()));
        }
        return slices;
    }

    @Override
    public void cosmiccore$autoBuild(Player player, PatternState worldState, IGrid grid) {
        // TODO(8.0.0): reimplement multiblock auto-build against the new BlockPattern API. Shelved.
    }
}
