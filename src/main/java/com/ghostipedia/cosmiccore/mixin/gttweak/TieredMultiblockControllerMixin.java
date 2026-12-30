package com.ghostipedia.cosmiccore.mixin.gttweak;

import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockMachine;
import com.ghostipedia.cosmiccore.common.machine.multiblock.tier.TieredMultiblockPatterns;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.LinkedHashMap;
import java.util.Map;

@Mixin(value = MultiblockControllerMachine.class, remap = false)
public abstract class TieredMultiblockControllerMixin {

    @Shadow
    public abstract MultiblockMachineDefinition getDefinition();

    @ModifyReturnValue(method = "getDefaultStructurePattern", at = @At("RETURN"))
    private StructurePattern cosmiccore$selectDefaultTierPattern(StructurePattern original) {
        if ((Object) this instanceof ITieredMultiblockMachine tiered &&
                TieredMultiblockPatterns.isTiered(getDefinition())) {
            return TieredMultiblockPatterns.pattern(getDefinition(), tiered.getStructureTier());
        }
        return original;
    }

    @ModifyReturnValue(method = "getSubstructurePattern", at = @At("RETURN"))
    private StructurePattern cosmiccore$selectCheckedTierPattern(StructurePattern original, String name) {
        if (MultiblockControllerMachine.DEFAULT_STRUCTURE.equals(name) &&
                (Object) this instanceof ITieredMultiblockMachine tiered &&
                TieredMultiblockPatterns.isTiered(getDefinition())) {
            return TieredMultiblockPatterns.pattern(getDefinition(), tiered.getStructureTier());
        }
        return original;
    }

    @ModifyReturnValue(method = "getStructurePatterns", at = @At("RETURN"))
    private Map<String, StructurePattern> cosmiccore$selectAutobuildTierPattern(Map<String, StructurePattern> original) {
        if (!((Object) this instanceof ITieredMultiblockMachine tiered) ||
                !TieredMultiblockPatterns.isTiered(getDefinition()))
            return original;
        var patterns = new LinkedHashMap<>(original);
        patterns.put(MultiblockControllerMachine.DEFAULT_STRUCTURE,
                TieredMultiblockPatterns.pattern(getDefinition(), tiered.getStructureTier()));
        return patterns;
    }
}
