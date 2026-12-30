package com.ghostipedia.cosmiccore.mixin.gttweak.emi;

import com.ghostipedia.cosmiccore.integration.emi.MultiblockPreviewSchemaCache;

import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import net.minecraft.core.BlockPos;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = MultiblockSchemaInfo.class, remap = false)
public class MultiblockInfoEmiWrapperSchemaCacheMixin {

    @Inject(method = "refreshSchema",
            at = @At(value = "NEW", target = "it/unimi/dsi/fastutil/longs/Long2ReferenceOpenHashMap"),
            cancellable = true,
            require = 1)
    private void cosmiccore$capturePreparedSchema(Runnable onSchemaRefresh, CallbackInfo ci,
                                                  @Local Map<BlockPos, BlockInfo> resultStructure,
                                                  @Local StructurePattern pattern) {
        var info = (MultiblockSchemaInfo) (Object) this;
        if (MultiblockPreviewSchemaCache.capturePreview(info, pattern, resultStructure)) {
            if (onSchemaRefresh != null) onSchemaRefresh.run();
            ci.cancel();
        }
    }
}
