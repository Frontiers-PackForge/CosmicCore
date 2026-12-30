package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.HollowAnticheese;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.breakinblocks.neovitae.api.sigil.effects.TelepositionSigilEffect;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TelepositionSigilEffect.class)
public abstract class TelepositionSigilEffectMixin {

    @Inject(method = "useOnAir",
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"),
            cancellable = true)
    private void cosmiccore$checkLanding(Level level, Player player, ItemStack stack,
                                         CallbackInfoReturnable<Boolean> cir,
                                         @Local ServerLevel destination, @Local BlockPos teleposer) {
        if (HollowAnticheese.blocksTeleport(player, destination, teleposer.above().getY())) {
            cir.setReturnValue(false);
        }
    }
}
