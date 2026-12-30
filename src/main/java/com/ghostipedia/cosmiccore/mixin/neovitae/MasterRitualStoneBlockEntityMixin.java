package com.ghostipedia.cosmiccore.mixin.neovitae;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.ritual.Ritual;
import com.breakinblocks.neovitae.ritual.RitualRegistry;
import com.breakinblocks.neovitae.ritual.types.RitualMagnetism;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MasterRitualStoneBlockEntity.class)
public abstract class MasterRitualStoneBlockEntityMixin {

    @Inject(method = "forceActivateRitual", at = @At("HEAD"), cancellable = true)
    private void cosmiccore$checkForcedQuarry(Ritual ritual, Player player, CallbackInfo ci) {
        if (cosmiccore$disabledQuarry(ritual)) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void cosmiccore$stopDisabledQuarry(Level level, BlockPos pos, BlockState state,
                                                      MasterRitualStoneBlockEntity stone, CallbackInfo ci) {
        if (level.isClientSide || !stone.isActive() || !cosmiccore$disabledQuarry(stone.getCurrentRitual())) return;
        stone.stopRitual(Ritual.BreakType.DEACTIVATE);
        ci.cancel();
    }

    @Unique
    private static boolean cosmiccore$disabledQuarry(Ritual ritual) {
        if (!(ritual instanceof RitualMagnetism)) return false;
        var stats = RitualRegistry.getStats(ritual);
        return stats != null && !stats.enabled();
    }
}
