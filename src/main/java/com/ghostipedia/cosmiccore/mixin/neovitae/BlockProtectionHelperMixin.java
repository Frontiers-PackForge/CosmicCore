package com.ghostipedia.cosmiccore.mixin.neovitae;

import com.ghostipedia.cosmiccore.common.compat.neovitae.NeoVitaeProtectionChecks;
import com.ghostipedia.cosmiccore.common.murkbloom.AbyssMachineRestrictions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;

import com.breakinblocks.neovitae.common.block.BlockShapedExplosive;
import com.breakinblocks.neovitae.util.helper.BlockProtectionHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockProtectionHelper.class)
public abstract class BlockProtectionHelperMixin {

    @Inject(method = "tryPlaceBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;I)Z",
            at = @At("HEAD"),
            cancellable = true)
    private static void cosmiccore$preventThrownAbyssCharge(Level level, BlockPos pos, BlockState state, Player player,
                                                            int flags, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof BlockShapedExplosive && AbyssMachineRestrictions.inAbyss(level, pos)) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "fireBreakEvent",
                   at = @At(value = "INVOKE",
                            target = "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"))
    private static Event cosmiccore$markProtectionCheck(IEventBus bus, Event event, Operation<Event> original) {
        return NeoVitaeProtectionChecks.post(event, () -> original.call(bus, event));
    }
}
