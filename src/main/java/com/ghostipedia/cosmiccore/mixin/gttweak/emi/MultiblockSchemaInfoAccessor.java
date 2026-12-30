package com.ghostipedia.cosmiccore.mixin.gttweak.emi;

import com.gregtechceu.gtceu.api.multiblock.util.StructureHelper;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MultiblockSchemaInfo.class, remap = false)
public interface MultiblockSchemaInfoAccessor {

    @Accessor("structureHelper")
    void cosmiccore$setStructureHelper(StructureHelper structureHelper);
}
