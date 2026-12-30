package com.ghostipedia.cosmiccore.api.machine.multiblock;

import net.minecraft.core.BlockPos;

import org.jetbrains.annotations.Nullable;

public interface ITieredMultiblockPreview {

    int cosmiccore$getPreviewTier();

    void cosmiccore$setPreviewTier(int tier);

    @Nullable
    BlockPos cosmiccore$getPreviewController();

    void cosmiccore$bindPreviewController(BlockPos controller, int tier);
}
