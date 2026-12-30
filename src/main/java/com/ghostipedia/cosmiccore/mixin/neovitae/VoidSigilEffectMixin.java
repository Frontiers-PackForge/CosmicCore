package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.AbyssMachineRestrictions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import com.breakinblocks.neovitae.api.sigil.effects.VoidSigilEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VoidSigilEffect.class)
public abstract class VoidSigilEffectMixin {

    @WrapOperation(method = "useOnAir",
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/world/level/Level;mayInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean cosmiccore$preventWaterDrain(Level level, Player player, BlockPos pos,
                                                 Operation<Boolean> original) {
        return !AbyssMachineRestrictions.isAbyssWater(level, pos) && original.call(level, player, pos);
    }
}
