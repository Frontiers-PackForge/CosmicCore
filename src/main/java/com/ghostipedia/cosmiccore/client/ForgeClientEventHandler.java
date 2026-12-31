package com.ghostipedia.cosmiccore.client;

import com.ghostipedia.cosmiccore.CosmicCore;
import com.ghostipedia.cosmiccore.CosmicUtils;
import com.ghostipedia.cosmiccore.client.foundry.FoundryCampusClientState;
import com.ghostipedia.cosmiccore.client.map.RevealedFieldStorage;
import com.ghostipedia.cosmiccore.client.map.RevealedFields;
import com.ghostipedia.cosmiccore.client.mirror.ClientDeedCache;
import com.ghostipedia.cosmiccore.client.renderer.RingUpgradePreviewRenderer;
import com.ghostipedia.cosmiccore.client.renderer.StructureBoundingBox;
import com.ghostipedia.cosmiccore.common.block.AeroponicsCropHolderBlock.SeedlingPlants;
import com.ghostipedia.cosmiccore.common.compat.effortlessbuilding.EffortlessBuildingAE2Bridge;
import com.ghostipedia.cosmiccore.common.machine.multiblock.multi.AeroponicsCrops;
import com.ghostipedia.cosmiccore.common.machine.multiblock.multi.AeroponicsTower;
import com.ghostipedia.cosmiccore.common.vitae.SpawnerMobControl;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.item.armor.ArmorUtils;
import com.gregtechceu.gtceu.api.item.module.ModuleContext;
import com.gregtechceu.gtceu.api.item.module.TieredAttributeItemModule;
import com.gregtechceu.gtceu.common.data.GTItems;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddAttributeTooltipsEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.GatherSkippedAttributeTooltipsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import brachy.modularui.utils.RegistryAccessContainer;
import com.mojang.blaze3d.shaders.FogShape;

import java.util.function.Consumer;

@SuppressWarnings("unused")
@EventBusSubscriber(modid = CosmicCore.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ForgeClientEventHandler {

    @SubscribeEvent
    public static void onGatherSkippedAttributeTooltips(GatherSkippedAttributeTooltipsEvent event) {
        forEachUnpoweredAttributeModule(event.getStack(), context -> event.skipId(context.getModule().getId()));
    }

    @SubscribeEvent
    public static void onAddAttributeTooltips(AddAttributeTooltipsEvent event) {
        if (!event.shouldShow()) return;
        forEachUnpoweredAttributeModule(event.getStack(), context -> event.addTooltipLines(
                Component
                        .translatable("cosmiccore.armor.module_requires_power",
                                context.getModule().getDisplayName(context))
                        .withStyle(ChatFormatting.GRAY)));
    }

    private static void forEachUnpoweredAttributeModule(ItemStack stack, Consumer<ModuleContext> action) {
        var modular = GTCapabilityHelper.getModularItem(stack);
        if (modular == null) return;
        for (var context : modular.getAllModuleInstances()) {
            if (!(context.getModule() instanceof TieredAttributeItemModule module) || !module.isEnabled(context))
                continue;
            long cost = ArmorUtils.toModuleEnergyCredits(module.getEnergyCost(context));
            if (!ArmorUtils.useModuleEnergy(stack, cost, true)) action.accept(context);
        }
    }

    @SubscribeEvent
    public static void onSpawnerTooltip(ItemTooltipEvent event) {
        if (SpawnerMobControl.showsDropCurse(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.cosmiccore.drop_curse")
                    .withStyle(ChatFormatting.DARK_PURPLE));
            event.getToolTip().add(Component.translatable("tooltip.cosmiccore.drop_curse.description")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void onAeroponicsPlantTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(GTItems.COVER_ENDER_ITEM_LINK.get()) ||
                event.getItemStack().is(GTItems.COVER_ENDER_FLUID_LINK.get())) {
            event.getToolTip().add(Component.translatable("cosmiccore.tooltip.deprecated_ender_link"));
        }
        for (var fertilizer : AeroponicsTower.Fertilizer.TIERS) {
            if (event.getItemStack().is(fertilizer.item().get())) {
                event.getToolTip()
                        .add(Component.translatable("cosmiccore.aeroponics.fertilizer_amount", fertilizer.points()));
                break;
            }
        }
        if (SeedlingPlants.canPlant(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("cosmiccore.aeroponics.plantable")
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderLevelStageEvent event) {
        var stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) {
            StructureBoundingBox.renderStructureSelect(event.getPoseStack(), event.getCamera());
            RingUpgradePreviewRenderer.renderPreviews(event.getPoseStack(), event.getCamera());
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload event) {
        // Clear all previews when world unloads to prevent stale data
        if (event.getLevel().isClientSide()) {
            RingUpgradePreviewRenderer.clearAllPreviews();
            EffortlessBuildingAE2Bridge.clearClientCache();
            FoundryCampusClientState.clear();
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        EffortlessBuildingAE2Bridge.clearClientCache();
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            RegistryAccessContainer.update(connection.registryAccess(), null);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        AeroponicsCrops.clearClientCatalog();
        SpawnerMobControl.clearClientCurse();
        EffortlessBuildingAE2Bridge.clearClientCache();
        FoundryCampusClientState.clear();
        ClientDeedCache.clear();
        RevealedFields.INSTANCE.clearAll();
        RevealedFieldStorage.reset();
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (CosmicUtils.hasTheOneRing(event.getCamera().getEntity())) {
            event.setFogShape(FogShape.SPHERE);

            // Shrink the fog to be very close
            if (event.getMode() == FogRenderer.FogMode.FOG_SKY) {
                event.setFarPlaneDistance(16.0F);
                event.setNearPlaneDistance(0.0F);
            } else {
                event.setFarPlaneDistance(10.0F);
                event.setNearPlaneDistance(3.0F);
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (CosmicUtils.hasTheOneRing(event.getCamera().getEntity())) {
            // and make the fog a blue mist.
            // #7CBADA
            event.setRed(0.671F);
            event.setGreen(0.792F);
            event.setBlue(0.855F);
        }
    }

    // @SubscribeEvent
    // public static void onTooltipEvent(ItemTooltipEvent event) {
    // CosmicFluidTooltipAddon.appendFluidTooltip(event.getItemStack());
    // }
}
