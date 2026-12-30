package com.ghostipedia.cosmiccore.mixin.gttweak;

import com.ghostipedia.cosmiccore.api.machine.multiblock.IConfiguredMultiblockMachine;
import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockPreview;
import com.ghostipedia.cosmiccore.common.machine.multiblock.tier.TieredMultiblockPatterns;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.api.multiblock.util.StructureHelper;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import net.minecraft.core.BlockPos;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(value = MultiblockSchemaInfo.class, remap = false)
public abstract class TieredMultiblockSchemaInfoMixin implements ITieredMultiblockPreview {

    @Shadow
    @Final
    private Int2IntMap userSliceRepeats;
    @Shadow
    @Final
    private IntList userDimensions;
    @Shadow
    @Final
    private Object2ObjectMap<BlockPos, BlockInfo> userGlobalBlockPreferences;
    @Shadow
    @Final
    private MultiblockMachineDefinition definition;
    @Shadow
    private @Nullable StructureHelper structureHelper;

    @Unique
    private int cosmiccore$previewTier;

    @Unique
    private @Nullable BlockPos cosmiccore$previewController;

    @Override
    public @Nullable BlockPos cosmiccore$getPreviewController() {
        return cosmiccore$previewController;
    }

    @Override
    public void cosmiccore$bindPreviewController(BlockPos controller, int tier) {
        cosmiccore$previewController = controller.immutable();
        cosmiccore$previewTier = TieredMultiblockPatterns.clampTier(definition, tier);
    }

    @Override
    public int cosmiccore$getPreviewTier() {
        return cosmiccore$previewTier;
    }

    @Override
    public void cosmiccore$setPreviewTier(int tier) {
        int selectedTier = Math.max(0, tier);
        if (selectedTier == cosmiccore$previewTier) return;
        cosmiccore$previewTier = selectedTier;
        userSliceRepeats.clear();
        userDimensions.clear();
        userGlobalBlockPreferences.clear();
        ((MultiblockSchemaInfo) (Object) this).getBlockPreferences().clear();
        structureHelper = null;
    }

    @Redirect(
              method = "refreshSchema",
              at = @At(value = "INVOKE", target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;"),
              require = 1)
    private Object cosmiccore$selectPreviewTierPattern(Supplier<StructurePattern> original) {
        if (TieredMultiblockPatterns.isTiered(definition)) {
            return TieredMultiblockPatterns.pattern(definition, cosmiccore$previewTier);
        }
        return original.get();
    }

    @Inject(method = "refreshSchema", at = @At("RETURN"))
    private void cosmiccore$applyPreviewConfiguration(CallbackInfo ci) {
        var schema = ((MultiblockSchemaInfo) (Object) this).getMapSchema();
        if (schema == null) return;
        MetaMachine machine = MetaMachine.getMachine(schema.getLevel(), schema.getControllerPos());
        if (machine instanceof IConfiguredMultiblockMachine configured) {
            configured.setPreviewStructureTier(cosmiccore$previewTier);
        }
    }
}
