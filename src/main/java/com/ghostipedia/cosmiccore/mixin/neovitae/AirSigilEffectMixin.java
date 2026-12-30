package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.murkbloom.HollowAnticheese;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.breakinblocks.neovitae.api.sigil.effects.AirSigilEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AirSigilEffect.class)
public abstract class AirSigilEffectMixin {

    @Inject(method = "useOnAir", at = @At("RETURN"))
    private void cosmiccore$disturbMurkbloom(Level level, Player player, ItemStack stack,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && player instanceof ServerPlayer serverPlayer) {
            HollowAnticheese.onAirSigilBoost(serverPlayer);
        }
    }
}
