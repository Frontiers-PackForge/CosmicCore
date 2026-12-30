package com.ghostipedia.cosmiccore.gtbridge;

import com.ghostipedia.cosmiccore.common.machine.foundry.FoundryPyrofluxPolicy;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.block.ICoilType;
import com.gregtechceu.gtceu.api.recipe.gui.RecipeUIModifier;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import brachy.modularui.api.drawable.IDrawable;
import brachy.modularui.api.drawable.Text;
import brachy.modularui.integration.recipeviewer.RecipeSlotRole;
import brachy.modularui.integration.recipeviewer.RecipeViewerSlotWidget;
import brachy.modularui.integration.recipeviewer.entry.item.ItemStackList;
import brachy.modularui.widgets.TextWidget;

import java.util.List;

public final class AlloyBlastingKilnRecipeUI {

    public static final RecipeUIModifier COIL_INFO = (recipe, widget) -> {
        if (!recipe.data.contains("ebf_temp")) return;

        int temperature = recipe.data.getInt("ebf_temp");
        widget.textComponents.child(new TextWidget<>(
                Text.lang("gui.gtceu.recipe.temperature", FormattingUtil.formatTemperature(temperature))));

        ICoilType requiredCoil = ICoilType.getMinRequiredType(temperature);
        if (requiredCoil != null && requiredCoil.getMaterial() != null) {
            widget.textComponents.child(new TextWidget<>(Text.lang("gui.gtceu.recipe.coil.tier",
                    Component.translatable(requiredCoil.getMaterial().value().getUnlocalizedName()).getString())));
        }

        List<ItemStack> items = GTCEuAPI.HEATING_COILS.entrySet().stream()
                .filter(coil -> coil.getKey().getCoilTemperature() >= temperature)
                .map(coil -> new ItemStack(coil.getValue().get()))
                .toList();
        widget.textComponents.child(RecipeViewerSlotWidget.create(ItemStack.class)
                .recipeSlotRole(RecipeSlotRole.RENDER_ONLY)
                .value(ItemStackList.of(items))
                .background(IDrawable.EMPTY)
                .decoration()
                .right(23)
                .bottom(-3));
    };

    public static final RecipeUIModifier PYROFLUX_INFO = (recipe, widget) -> {
        long pyroflux = FoundryPyrofluxPolicy.demand(recipe);
        widget.textComponents.child(new TextWidget<>(Text.lang(
                "cosmiccore.recipe.alloy_blasting_kiln.pyroflux",
                FormattingUtil.formatNumbers(pyroflux))));
    };

    private AlloyBlastingKilnRecipeUI() {}
}
