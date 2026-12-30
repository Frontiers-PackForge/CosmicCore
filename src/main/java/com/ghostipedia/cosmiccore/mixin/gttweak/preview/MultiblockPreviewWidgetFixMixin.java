package com.ghostipedia.cosmiccore.mixin.gttweak.preview;

import com.ghostipedia.cosmiccore.api.machine.multiblock.GroupedSlicePreviewSupport;
import com.ghostipedia.cosmiccore.client.renderer.deployment.LeylineEncoderPreviewAccess;

import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.multiblock.predicates.BasePredicate;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.common.mui.GTGuiTextures;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockPreviewWidget;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;
import com.gregtechceu.gtceu.common.mui.multipreview.TerminalPreviewWidget;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import brachy.modularui.api.drawable.IDrawable;
import brachy.modularui.api.drawable.Text;
import brachy.modularui.api.widget.IWidget;
import brachy.modularui.drawable.DynamicDrawable;
import brachy.modularui.drawable.Icon;
import brachy.modularui.drawable.ItemDrawable;
import brachy.modularui.value.IntValue;
import brachy.modularui.widgets.ButtonWidget;
import brachy.modularui.widgets.SliderWidget;
import brachy.modularui.widgets.layout.Flow;
import brachy.modularui.widgets.menu.ContextMenuButton;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = { MultiblockPreviewWidget.class, TerminalPreviewWidget.class }, remap = false)
public abstract class MultiblockPreviewWidgetFixMixin {

    @Shadow(remap = false)
    private MultiblockSchemaInfo multiblockSchemaInfo;

    @Shadow(remap = false)
    public abstract void refreshSchema();

    @Invoker(value = "notifyWidgetHandlers", remap = false)
    abstract void cosmiccore$refreshViewWidget();

    @Inject(method = "createPatternConfigurationWidgets", at = @At("RETURN"), require = 1)
    private void cosmiccore$addGroupedSliceSliders(StructurePattern structure, CallbackInfoReturnable<Flow> cir) {
        if (!(structure instanceof BlockPattern pattern)) return;
        var groups = GroupedSlicePreviewSupport.variableGroups(pattern);
        if (groups.isEmpty()) return;
        Flow column = Flow.col().coverChildren();
        for (GroupedSlicePreviewSupport.Group group : groups) {
            int key = GroupedSlicePreviewSupport.repeatKey(group.index());
            if (!multiblockSchemaInfo.getUserSliceRepeats().containsKey(key)) {
                multiblockSchemaInfo.getUserSliceRepeats().put(key, group.minRepeats());
            }
            if (!((Object) this instanceof LeylineEncoderPreviewAccess)) {
                column.child(Text.dynamic(() -> Component.translatable("cosmiccore.multiblock.preview.group_repeats",
                        multiblockSchemaInfo.getUserSliceRepeats().getOrDefault(key, group.minRepeats()))).asWidget());
            }
            column.child(new SliderWidget()
                    .background(GTGuiTextures.FLUID_SLOT)
                    .height(16)
                    .width(group.maxRepeats() * 12)
                    .stopper(1.0f)
                    .bounds(group.minRepeats(), group.maxRepeats())
                    .value(new IntValue.Dynamic(
                            () -> multiblockSchemaInfo.getUserSliceRepeats().getOrDefault(key, group.minRepeats()),
                            value -> cosmiccore$setGroupedSliceRepeats(key, value))));
        }
        cosmiccore$compactEncoderSliders(column);
        cir.getReturnValue().addChild(column, 0);
    }

    @Unique
    private void cosmiccore$compactEncoderSliders(Flow column) {
        if (!((Object) this instanceof LeylineEncoderPreviewAccess receiver) ||
                !receiver.cosmiccore$usesCompactControls())
            return;
        List<SliderWidget> sliders = column.getChildren().stream()
                .filter(SliderWidget.class::isInstance)
                .map(SliderWidget.class::cast)
                .toList();
        if (sliders.isEmpty()) return;
        sliders.forEach(column::remove);
        var row = Flow.row().height(18).coverChildrenWidth();
        for (int index = 0; index < sliders.size(); index++) {
            SliderWidget slider = sliders.get(index);
            int number = index + 1;
            row.child(new ButtonWidget<>().size(38, 18)
                    .overlay(Text.dynamic(() -> Component.literal(Integer.toString((int) slider.getSliderValue()))))
                    .tooltip(t -> {
                        t.addLine(Component.translatable("cosmiccore.multiblock.preview.adjustment", number,
                                (int) slider.getSliderValue()));
                        t.addLine(Component.translatable("cosmiccore.multiblock.preview.adjustment_hint"));
                    }).tooltipAutoUpdate(true)
                    .onMousePressed((context, button) -> {
                        if (button != 0 && button != 1) return false;
                        cosmiccore$stepSlider(slider, button == 0 ? 1 : -1);
                        return true;
                    })
                    .onMouseScrolled((context, scrollX, scrollY) -> {
                        if (scrollY == 0) return false;
                        cosmiccore$stepSlider(slider, scrollY > 0 ? 1 : -1);
                        return true;
                    }));
        }
        column.child(row);
    }

    @Unique
    private static void cosmiccore$stepSlider(SliderWidget slider, int step) {
        slider.setValue(slider.getSliderValue() + step, true);
    }

    @Unique
    private void cosmiccore$setGroupedSliceRepeats(int key, int repeats) {
        int previous = multiblockSchemaInfo.getUserSliceRepeats().getOrDefault(key, 0);
        if (previous == repeats) return;
        multiblockSchemaInfo.getUserSliceRepeats().put(key, repeats);
        multiblockSchemaInfo.getUserGlobalBlockPreferences().clear();
        refreshSchema();
        cosmiccore$refreshViewWidget();
    }

    @ModifyExpressionValue(
                           method = "createPredicateMenus",
                           at = @At(value = "NEW", target = "brachy/modularui/widgets/menu/ContextMenuButton"),
                           require = 1)
    private ContextMenuButton<?> cosmiccore$openPredicateMenuBelow(ContextMenuButton<?> menu) {
        return menu.openDown();
    }

    @ModifyArg(method = "createPredicateMenus",
               at = @At(value = "INVOKE",
                        target = "Lbrachy/modularui/widgets/menu/ContextMenuButton;overlay([Lbrachy/modularui/api/drawable/IDrawable;)Lbrachy/modularui/widget/Widget;"),
               index = 0,
               require = 1)
    private IDrawable[] cosmiccore$showPredicateCandidates(IDrawable[] original,
                                                           @Local MultiPredicate predicate, @Local char key) {
        List<ItemStack> candidates = cosmiccore$displayCandidates(predicate);
        if (candidates.isEmpty()) return original;
        var cycling = new ItemDrawable(candidates.toArray(ItemStack[]::new)).cycleTime(900).asIcon().size(14);
        return new IDrawable[] { new DynamicDrawable(
                () -> multiblockSchemaInfo.getBlockPreferences().containsKey(key) ? original[0] : cycling) };
    }

    @Inject(method = "createInnerPredicateMenu", at = @At("RETURN"), require = 1)
    private void cosmiccore$centerNestedPredicateMenu(char key, BasePredicate basePredicate,
                                                      List<BlockInfo> candidates,
                                                      CallbackInfoReturnable<ContextMenuButton<?>> cir) {
        if (candidates.isEmpty()) return;
        ContextMenuButton<?> button = cir.getReturnValue();
        button.size(20);
        button.overlay(cosmiccore$centeredItem(candidates.getFirst().getItemStackForm()));
    }

    @Inject(method = { "lambda$createPredicateMenus$23", "lambda$createPredicateMenus$37" },
            at = @At("RETURN"),
            require = 1)
    private void cosmiccore$centerPredicateMenuEntry(char key, BasePredicate basePredicate,
                                                     CallbackInfoReturnable<IWidget> cir) {
        if (!(cir.getReturnValue() instanceof ButtonWidget<?> toggle) || basePredicate.getCandidates().isEmpty())
            return;
        toggle.size(20);
        toggle.overlay(cosmiccore$centeredItem(basePredicate.getCandidates().getFirst().getItemStackForm()));
    }

    @Inject(method = { "lambda$createInnerPredicateMenu$28", "lambda$createInnerPredicateMenu$42",
            "lambda$createPredicateMenus$34" },
            at = @At("RETURN"),
            require = 1)
    private void cosmiccore$centerNestedPredicateMenuEntry(char key,
                                                           BlockInfo candidate,
                                                           CallbackInfoReturnable<IWidget> cir) {
        if (!(cir.getReturnValue() instanceof ButtonWidget<?> toggle)) return;
        toggle.size(20);
        toggle.overlay(cosmiccore$centeredItem(candidate.getItemStackForm()));
    }

    @Unique
    private static Icon cosmiccore$centeredItem(ItemStack stack) {
        return new ItemDrawable(stack).asIcon().size(16).center();
    }

    @Unique
    private static List<ItemStack> cosmiccore$displayCandidates(MultiPredicate predicate) {
        List<ItemStack> result = new ArrayList<>();
        for (BasePredicate basePredicate : predicate.expand()) {
            List<BlockInfo> candidates = basePredicate.getCandidates();
            if (candidates.isEmpty()) continue;
            for (int index = 0; index < candidates.size(); index++) {
                ItemStack stack = candidates.get(index).getItemStackForm();
                if (stack.isEmpty() || cosmiccore$contains(result, stack)) continue;
                result.add(stack.copyWithCount(1));
            }
        }
        return result;
    }

    @Unique
    private static boolean cosmiccore$contains(List<ItemStack> stacks, ItemStack candidate) {
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItemSameComponents(stack, candidate)) return true;
        }
        return false;
    }
}
