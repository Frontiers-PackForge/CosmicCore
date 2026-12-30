package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.AbyssMachineRestrictions;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

import com.breakinblocks.neovitae.common.block.BlockShapedExplosive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockShapedExplosive.class)
public abstract class BlockShapedExplosiveMixin {

    @Inject(method = "getStateForPlacement", at = @At("HEAD"), cancellable = true)
    private void cosmiccore$preventAbyssChargePlacement(BlockPlaceContext context,
                                                        CallbackInfoReturnable<BlockState> cir) {
        if (AbyssMachineRestrictions.inAbyss(context.getLevel(), context.getClickedPos())) {
            cir.setReturnValue(null);
        }
    }
}
