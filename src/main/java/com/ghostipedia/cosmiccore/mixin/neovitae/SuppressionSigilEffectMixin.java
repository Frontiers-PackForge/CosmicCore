package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.AbyssMachineRestrictions;

import net.minecraft.tags.FluidTags;

import com.breakinblocks.neovitae.api.sigil.effects.SuppressionSigilEffect;
import com.breakinblocks.neovitae.common.blockentity.SpectralBlockEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SuppressionSigilEffect.class)
public abstract class SuppressionSigilEffectMixin {

    @WrapWithCondition(method = "activeTick",
                       at = @At(value = "INVOKE",
                                target = "Lcom/breakinblocks/neovitae/common/blockentity/SpectralBlockEntity;resetDuration()V"))
    private boolean cosmiccore$allowSuppressionRefresh(SpectralBlockEntity spectral) {
        if (!AbyssMachineRestrictions.inAbyss(spectral.getLevel(), spectral.getBlockPos())) return true;
        var stored = spectral.getContainedBlockState();
        return stored == null || !stored.getFluidState().is(FluidTags.WATER);
    }
}
