package com.ghostipedia.cosmiccore.mixin.gttweak;

import com.ghostipedia.cosmiccore.api.machine.multiblock.IConfiguredMultiblockMachine;
import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockMachine;
import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockPreview;
import com.ghostipedia.cosmiccore.common.machine.multiblock.tier.TieredMultiblockPatterns;
import com.ghostipedia.cosmiccore.common.network.CCoreNetwork;
import com.ghostipedia.cosmiccore.common.network.packet.BuildTieredMultiblockPacket;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.item.behavior.TerminalBehavior;
import com.gregtechceu.gtceu.common.machine.owner.MachineOwner;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(value = TerminalBehavior.class, remap = false)
public class TieredTerminalBehaviorMixin {

    @ModifyVariable(method = "buildUI", at = @At("STORE"), ordinal = 0, require = 1)
    private MultiblockSchemaInfo cosmiccore$initializeTerminalPreviewTier(MultiblockSchemaInfo info,
                                                                          @Local TerminalBehavior.ControllerInfo controller,
                                                                          @Local(argsOnly = true) brachy.modularui.factory.PlayerInventoryGuiData<?> data) {
        if (data.getLevel().isClientSide() && TieredMultiblockPatterns.isTiered(controller.definition()) &&
                data.getLevel().dimension().equals(controller.pos().dimension()) &&
                MetaMachine.getMachine(data.getLevel(),
                        controller.pos().pos()) instanceof ITieredMultiblockMachine tiered) {
            ((ITieredMultiblockPreview) info).cosmiccore$bindPreviewController(controller.pos().pos(),
                    tiered.getStructureTier());
        }
        return info;
    }

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void cosmiccore$buildSelectedTier(UseOnContext context,
                                              CallbackInfoReturnable<InteractionResult> cir) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown() || !player.isCreative()) return;
        if (!(MetaMachine.getMachine(context.getLevel(),
                context.getClickedPos()) instanceof MultiblockControllerMachine controller) ||
                !(controller instanceof ITieredMultiblockMachine tiered) ||
                !TieredMultiblockPatterns.isTiered(controller.getDefinition()) ||
                controller.isFormed() && (!(controller instanceof IConfiguredMultiblockMachine configured) ||
                        configured.isConfigurationSelectionLocked())) {
            return;
        }
        if (!context.getLevel().isClientSide() && !MachineOwner.canOpenOwnerMachine(player, controller)) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (context.getLevel().isClientSide()) {
            int selectedTier = tiered.getStructureTier();
            Map<BlockPos, BlockState> preferences = Map.of();
            boolean flipped = controller.isFlipped();
            var info = context.getItemInHand().get(GTDataComponents.MULTI_SCHEMA_INFO);
            if (info != null && info.getDefinition() == controller.getDefinition()) {
                ((ITieredMultiblockPreview) info).cosmiccore$bindPreviewController(controller.getBlockPos(),
                        selectedTier);
                info.refreshSchema(null);
                flipped = info.isFlipped();
                preferences = new HashMap<>();
                for (var entry : info.getStructureBlocks().entrySet()) {
                    preferences.put(entry.getKey(), entry.getValue().getBlockState());
                }
            }
            CCoreNetwork.sendToServer(new BuildTieredMultiblockPacket(controller.getBlockPos(), selectedTier, flipped,
                    preferences));
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(context.getLevel().isClientSide()));
    }
}
