package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.compat.neovitae.NeoVitaeProtectionChecks;

import net.neoforged.neoforge.event.level.BlockEvent;

import com.breakinblocks.neovitae.common.event.LexVitaeAoeHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LexVitaeAoeHandler.class)
public abstract class LexVitaeAoeHandlerMixin {

    @Inject(method = "onBlockBreak", at = @At("HEAD"), cancellable = true)
    private static void cosmiccore$ignoreProtectionChecks(BlockEvent.BreakEvent event, CallbackInfo ci) {
        if (NeoVitaeProtectionChecks.isCheck(event)) ci.cancel();
    }
}
