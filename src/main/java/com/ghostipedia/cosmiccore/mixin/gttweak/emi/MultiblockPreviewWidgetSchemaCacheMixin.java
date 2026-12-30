package com.ghostipedia.cosmiccore.mixin.gttweak.emi;

import com.ghostipedia.cosmiccore.integration.emi.MultiblockPreviewSchemaCache;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockPreviewWidget;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MultiblockPreviewWidget.class, remap = false)
public class MultiblockPreviewWidgetSchemaCacheMixin {

    @Shadow
    @Final
    private MultiblockMachineDefinition multiblockDefinition;

    @Shadow
    @Final
    private MultiblockSchemaInfo multiblockSchemaInfo;

    @Inject(method = "refreshSchema", at = @At("HEAD"), cancellable = true, remap = false)
    private void cosmiccore$reusePreparedSchema(CallbackInfo ci) {
        var orientation = multiblockSchemaInfo.getOrientation();
        if (MultiblockPreviewSchemaCache.apply(this.multiblockDefinition, this.multiblockSchemaInfo,
                orientation.front(), orientation.upwards(), orientation.flipped())) {
            ci.cancel();
        }
    }
}
