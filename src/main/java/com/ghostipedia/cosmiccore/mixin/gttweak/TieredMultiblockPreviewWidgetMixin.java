package com.ghostipedia.cosmiccore.mixin.gttweak;

import com.ghostipedia.cosmiccore.api.machine.multiblock.IConfiguredMultiblockMachine;
import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockPreview;
import com.ghostipedia.cosmiccore.common.machine.multiblock.tier.TieredMultiblockPatterns;
import com.ghostipedia.cosmiccore.common.machine.multiblock.tier.TieredMultiblockUi;
import com.ghostipedia.cosmiccore.common.network.CCoreNetwork;
import com.ghostipedia.cosmiccore.common.network.packet.SetMultiblockStructureTierPacket;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockPreviewWidget;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaWidget;
import com.gregtechceu.gtceu.common.mui.multipreview.TerminalPreviewWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import brachy.modularui.api.widget.IWidget;
import brachy.modularui.value.IntValue;
import brachy.modularui.widgets.ListWidget;
import brachy.modularui.widgets.dynamic.DynamicHandler;
import brachy.modularui.widgets.dynamic.DynamicWidget;
import brachy.modularui.widgets.layout.Flow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Mixin(value = { MultiblockPreviewWidget.class, TerminalPreviewWidget.class }, remap = false)
public abstract class TieredMultiblockPreviewWidgetMixin {

    @Mixin(value = MultiblockSchemaWidget.class, remap = false)
    public abstract static class Schema {

        @Shadow
        @Final
        private MultiblockSchemaInfo schemaInfo;

        @ModifyVariable(method = { "lambda$new$0", "lambda$drawAdditional$1" },
                        at = @At("HEAD"),
                        argsOnly = true,
                        require = 2)
        private StructurePattern cosmiccore$selectPredicatePattern(StructurePattern original) {
            var definition = schemaInfo.getDefinition();
            if (!TieredMultiblockPatterns.isTiered(definition)) return original;
            return TieredMultiblockPatterns.pattern(definition,
                    ((ITieredMultiblockPreview) schemaInfo).cosmiccore$getPreviewTier());
        }
    }

    @Shadow(remap = false)
    @Final
    private MultiblockMachineDefinition multiblockDefinition;
    @Shadow(remap = false)
    private MultiblockSchemaInfo multiblockSchemaInfo;
    @Shadow(remap = false)
    @Final
    private MultiblockSchemaWidget schema;
    @Unique
    private BlockPos cosmiccore$controllerPos;
    @Shadow(remap = false)
    @Final
    private DynamicHandler selectedBlockHandler;

    @Shadow(remap = false)
    public abstract void refreshSchema();

    @Invoker(value = "notifyWidgetHandlers", remap = false)
    abstract void cosmiccore$invokeRefreshViewWidget();

    @Unique
    private final DynamicHandler cosmiccore$tierControlsHandler = new DynamicHandler();
    @Unique
    private boolean cosmiccore$selectionSuppressed;
    @Unique
    private int cosmiccore$pendingPreviewTier = -1;
    @Unique
    private boolean cosmiccore$tierUpdateListenerRegistered;

    @Unique
    private boolean cosmiccore$buildingTierControls;

    @Invoker(value = "createPatternConfigurationWidgets", remap = false)
    abstract Flow cosmiccore$createPatternConfigurationWidgets(StructurePattern pattern);

    @Inject(method = "createPatternConfigurationWidgets", at = @At("HEAD"), cancellable = true)
    private void cosmiccore$makeTierControlsDynamic(StructurePattern pattern, CallbackInfoReturnable<Flow> cir) {
        if (cosmiccore$buildingTierControls || !TieredMultiblockPatterns.isTiered(multiblockDefinition)) return;
        if ((Object) this instanceof TerminalPreviewWidget) {
            cosmiccore$controllerPos = ((ITieredMultiblockPreview) multiblockSchemaInfo)
                    .cosmiccore$getPreviewController();
        }
        cosmiccore$tierControlsHandler.widgetProvider(this::cosmiccore$buildTierControls);
        cir.setReturnValue(Flow.col().coverChildren().child(
                new DynamicWidget<>().coverChildren().clientOnlyHandler(cosmiccore$tierControlsHandler)));
    }

    @Unique
    private IWidget cosmiccore$buildTierControls() {
        ITieredMultiblockPreview preview = (ITieredMultiblockPreview) multiblockSchemaInfo;
        StructurePattern pattern = TieredMultiblockPatterns.pattern(multiblockDefinition,
                preview.cosmiccore$getPreviewTier());
        cosmiccore$buildingTierControls = true;
        try {
            Flow patternColumn = cosmiccore$createPatternConfigurationWidgets(pattern);
            List<IWidget> children = patternColumn.getChildren();
            if (!children.isEmpty() && children.getLast() instanceof Flow predicatesRow) {
                var button = TieredMultiblockUi.createTierButton(multiblockDefinition,
                        new IntValue.Dynamic(preview::cosmiccore$getPreviewTier, this::cosmiccore$setPreviewTier),
                        () -> 0, 20);
                if (TieredMultiblockPatterns.hasConfigurationLabels(multiblockDefinition)) {
                    button.setEnabledIf(ignored -> !cosmiccore$isControllerLocked());
                }
                predicatesRow.addChild(button, 0);
            }
            return patternColumn;
        } finally {
            cosmiccore$buildingTierControls = false;
        }
    }

    @Unique
    private void cosmiccore$setPreviewTier(int tier) {
        ITieredMultiblockPreview preview = (ITieredMultiblockPreview) multiblockSchemaInfo;
        int selectedTier = TieredMultiblockPatterns.clampTier(multiblockDefinition, tier);
        if (selectedTier == preview.cosmiccore$getPreviewTier()) return;
        if (cosmiccore$isControllerLocked()) return;
        cosmiccore$pendingPreviewTier = selectedTier;
        if (!cosmiccore$tierUpdateListenerRegistered) {
            IWidget widget = (IWidget) (Object) this;
            widget.getScreen().registerFrameUpdateListener(widget, this::cosmiccore$applyPendingPreviewTier);
            cosmiccore$tierUpdateListenerRegistered = true;
        }
    }

    @Unique
    private void cosmiccore$applyPendingPreviewTier() {
        int selectedTier = cosmiccore$pendingPreviewTier;
        if (selectedTier < 0) return;
        cosmiccore$pendingPreviewTier = -1;
        ITieredMultiblockPreview preview = (ITieredMultiblockPreview) multiblockSchemaInfo;
        if (selectedTier == preview.cosmiccore$getPreviewTier() || cosmiccore$isControllerLocked()) return;
        preview.cosmiccore$setPreviewTier(selectedTier);
        cosmiccore$selectionSuppressed = true;
        selectedBlockHandler.notifyUpdate();
        refreshSchema();
        cosmiccore$invokeRefreshViewWidget();
        if (schema.getSchemaRenderer() != null && multiblockSchemaInfo.getMapSchema() != null) {
            var camera = schema.getSchemaRenderer().camera();
            camera.setLookAtAndAngle(multiblockSchemaInfo.getMapSchema().getCenter(), camera.dist(), camera.yaw(),
                    camera.pitch());
        }
        cosmiccore$tierControlsHandler.notifyUpdate();
        if (cosmiccore$controllerPos != null) {
            CCoreNetwork.sendToServer(new SetMultiblockStructureTierPacket(cosmiccore$controllerPos, selectedTier));
        }
    }

    @Unique
    private boolean cosmiccore$isControllerLocked() {
        if (cosmiccore$controllerPos == null || Minecraft.getInstance().level == null) return false;
        MetaMachine machine = MetaMachine.getMachine(Minecraft.getInstance().level, cosmiccore$controllerPos);
        if (machine instanceof IConfiguredMultiblockMachine configured) {
            return configured.isConfigurationSelectionLocked();
        }
        return machine instanceof IRecipeLogicMachine recipeMachine && recipeMachine.getRecipeLogic().isActive();
    }

    @Redirect(
              method = "createSelectedBlockList",
              at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"),
              require = 1)
    private Object cosmiccore$selectClickedBlockTierPattern(Map<?, ?> patterns, Object key) {
        if ("main".equals(key) && TieredMultiblockPatterns.isTiered(multiblockDefinition)) {
            ITieredMultiblockPreview preview = (ITieredMultiblockPreview) multiblockSchemaInfo;
            return (Supplier<StructurePattern>) () -> TieredMultiblockPatterns.pattern(multiblockDefinition,
                    preview.cosmiccore$getPreviewTier());
        }
        return patterns.get(key);
    }

    @Inject(method = "createSelectedBlockList", at = @At("HEAD"), cancellable = true, require = 1)
    private void cosmiccore$hideStaleSelection(CallbackInfoReturnable<ListWidget<IWidget, ?>> cir) {
        if (cosmiccore$selectionSuppressed) cir.setReturnValue(null);
    }

    @ModifyArg(method = "<init>",
               at = @At(value = "INVOKE",
                        target = "Lcom/gregtechceu/gtceu/common/mui/multipreview/MultiblockSchemaWidget;setOnSelectionChanged(Ljava/lang/Runnable;)V"),
               index = 0)
    private Runnable cosmiccore$enableFreshSelection(Runnable original) {
        return () -> {
            cosmiccore$selectionSuppressed = false;
            original.run();
            if ((Object) this instanceof com.ghostipedia.cosmiccore.client.renderer.deployment.LeylineEncoderPreviewAccess receiver) {
                receiver.cosmiccore$selectFacingTarget(schema.getSelectionInfo().pos());
            }
        };
    }
}
