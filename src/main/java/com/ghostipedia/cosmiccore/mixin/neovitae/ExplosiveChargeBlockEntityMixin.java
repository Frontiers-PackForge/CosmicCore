package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.AbyssMachineRestrictions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.breakinblocks.neovitae.common.blockentity.ExplosiveChargeBlockEntity;
import com.breakinblocks.neovitae.common.blockentity.ShapedExplosiveBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.UUID;

@Mixin({ ExplosiveChargeBlockEntity.class, ShapedExplosiveBlockEntity.class })
public abstract class ExplosiveChargeBlockEntityMixin {

    @WrapOperation(method = { "explodeAndBreakBlocks", "onUpdate" },
                   at = @At(value = "INVOKE",
                            target = "Lcom/breakinblocks/neovitae/util/helper/BlockProtectionHelper;canBreakBlockStrict(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/util/UUID;)Z"))
    private boolean cosmiccore$protectAbyss(Level level, BlockPos target, UUID owner, Operation<Boolean> original) {
        BlockEntity charge = (BlockEntity) (Object) this;
        if (AbyssMachineRestrictions.inAbyss(level, charge.getBlockPos()) ||
                AbyssMachineRestrictions.inAbyss(level, target))
            return false;
        return original.call(level, target, owner);
    }
}
