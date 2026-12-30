package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.AbyssMachineRestrictions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import com.breakinblocks.neovitae.api.sigil.effects.FrostSigilEffect;
import com.breakinblocks.neovitae.api.sigil.effects.SuppressionSigilEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({ FrostSigilEffect.class, SuppressionSigilEffect.class })
public abstract class AbyssWaterSigilMixin {

    @WrapOperation(method = "activeTick",
                   at = @At(value = "INVOKE",
                            target = "Lcom/breakinblocks/neovitae/util/helper/BlockProtectionHelper;canBreakBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean cosmiccore$preserveWater(Level level, BlockPos pos, Player player, Operation<Boolean> original) {
        return !AbyssMachineRestrictions.isAbyssWater(level, pos) && original.call(level, pos, player);
    }
}
