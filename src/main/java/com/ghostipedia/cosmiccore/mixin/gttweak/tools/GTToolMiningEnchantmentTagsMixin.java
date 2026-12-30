package com.ghostipedia.cosmiccore.mixin.gttweak.tools;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;
import com.gregtechceu.gtceu.data.dynamic.DynamicTagHandler;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(value = DynamicTagHandler.class, remap = false)
public abstract class GTToolMiningEnchantmentTagsMixin {

    @Inject(method = "generateDynamicTags", at = @At("TAIL"))
    private static <T> void cosmiccore$addMiningEnchantmentTags(
                                                                Map<ResourceLocation, List<TagLoader.EntryWithSource>> tagMap,
                                                                Registry<T> registry, CallbackInfo ci) {
        if (registry != BuiltInRegistries.ITEM) {
            return;
        }

        GTMaterialItems.TOOL_ITEMS.values().forEach(item -> {
            if (item == null) {
                return;
            }

            var tool = item.get();
            if (tool.getToolStats().isSuitableForBlockBreak(tool.getDefaultInstance())) {
                TagLoader.EntryWithSource entry = new TagLoader.EntryWithSource(
                        TagEntry.element(tool.builtInRegistryHolder().key().location()), GTValues.CUSTOM_TAG_SOURCE);
                tagMap.computeIfAbsent(ItemTags.MINING_ENCHANTABLE.location(), key -> new ArrayList<>()).add(entry);
                tagMap.computeIfAbsent(ItemTags.MINING_LOOT_ENCHANTABLE.location(), key -> new ArrayList<>())
                        .add(entry);
            }
        });
    }
}
