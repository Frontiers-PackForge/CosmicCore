package com.ghostipedia.cosmiccore.common.data;

import com.ghostipedia.cosmiccore.common.machine.multiblock.multi.logic.CosmicLargeTurbineMachine;
import com.ghostipedia.cosmiccore.common.machine.multiblock.multi.logic.ExoticCombustionEngineMachine;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.*;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.registrate.builder.MachineBuilder;
import com.gregtechceu.gtceu.api.registry.registrate.entry.MachineEntry;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.RotorHolderPartMachine;
import com.gregtechceu.gtceu.common.mui.GTSingleblockMachinePanels;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;

import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.ghostipedia.cosmiccore.api.registries.CosmicRegistration.REGISTRATE;
import static com.gregtechceu.gtceu.api.GTValues.*;
import static com.gregtechceu.gtceu.api.GTValues.V;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static com.gregtechceu.gtceu.api.multiblock.Predicates.blocks;
import static com.gregtechceu.gtceu.common.data.machines.GTMachineUtils.workableTiered;
import static com.gregtechceu.gtceu.common.data.models.GTMachineModels.OVERLAY_FLUID_HATCH_HALF_PX_TEX;
import static com.gregtechceu.gtceu.common.data.models.GTMachineModels.OVERLAY_FLUID_HATCH_TEX;
import static com.gregtechceu.gtceu.utils.lang.FormattingUtil.toEnglishName;

public class CosmicMachinesUtils {

    // Verbaitm the LCE/ECE Code Logic used in GTCEU; Thanks Guys!
    public static MachineEntry<MultiblockMachineDefinition> registerCosmicLargeCombustionEngine(String name, int tier,
                                                                                                Supplier<? extends Block> casing,
                                                                                                Supplier<? extends Block> gear,
                                                                                                Supplier<? extends Block> intake,
                                                                                                ResourceLocation casingTexture,
                                                                                                ResourceLocation overlayModel) {
        return REGISTRATE.multiblock(name, holder -> new ExoticCombustionEngineMachine(holder, tier))
                .rotationState(RotationState.ALL)
                .recipeType(GTRecipeTypes.COMBUSTION_GENERATOR_FUELS)
                .regressWhenWaiting(false)
                .generator(true)
                .recipeModifier(ExoticCombustionEngineMachine::recipeModifier, true)
                .appearanceBlock(casing)
                .pattern(definition -> MultiblockPatternBuilder
                        .start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                        .slice("XXX", "XDX", "XXX")
                        .slice("XCX", "CGC", "XCX")
                        .slice("XCX", "CGC", "XCX")
                        .slice("AAA", "AYA", "AAA")
                        .where('X', blocks(casing.get()))
                        .where('G', blocks(gear.get()))
                        .where('C', blocks(casing.get()).setMinGlobalLimited(3)
                                .or(autoAbilities(definition.getRecipeTypes(), false, false, true, true, true, true))
                                .or(autoAbilities(true, true, false)))
                        .where('D',
                                ability(PartAbility.OUTPUT_ENERGY,
                                        Stream.of(ULV, LV, MV, HV, EV, IV, LuV, ZPM, UV, UHV).filter(t -> t >= tier)
                                                .mapToInt(Integer::intValue).toArray())
                                        .addTooltips(
                                                Component.translatable("multiblock.gtceu.predicate.tier_must_match",
                                                        GTValues.VN[tier])))
                        .where('A',
                                blocks(intake.get())
                                        .addTooltips(Component.translatable("multiblock.gtceu.pattern.clear_amount", 1,
                                                1, 1)))
                        .where('Y', controller(blocks(definition.getBlock())))
                        .build())
                .recoveryItems(
                        () -> new ItemLike[] {
                                GTMaterialItems.MATERIAL_ITEMS.get(TagPrefix.dustTiny, GTMaterials.Ash).get() })
                .workableCasingModel(casingTexture, overlayModel)
                .tooltips(
                        Component.translatable("cosmiccore.universal.tooltip.base_production_eut", V[tier]),
                        Component.translatable("cosmiccore.universal.tooltip.lube_info.0"),
                        Component.translatable("cosmiccore.universal.tooltip.lube_info.1"),
                        Component.translatable("cosmiccore.universal.tooltip.lube_info.2"),
                        Component.translatable("cosmiccore.universal.tooltip.lube_info.3"),
                        Component.translatable("cosmiccore.universal.boosting_agents.0"),
                        Component.translatable("cosmiccore.universal.boosting_agents.1"),
                        Component.translatable("cosmiccore.universal.boosting_agents.2"),
                        Component.translatable("cosmiccore.universal.boosting_agents.3"))
                .register();
    }

    public static MachineEntry<MultiblockMachineDefinition> registerLargeTurbineCosmic(
                                                                                       String name, int tier,
                                                                                       DeferredHolder<RecipeType<?>, GTRecipeType> recipeType,
                                                                                       Supplier<? extends Block> casing,
                                                                                       Supplier<? extends Block> gear,
                                                                                       ResourceLocation casingTexture,
                                                                                       ResourceLocation overlayModel,
                                                                                       boolean needsMuffler) {
        return REGISTRATE.multiblock(name, holder -> new CosmicLargeTurbineMachine(holder, tier))
                .rotationState(RotationState.ALL)
                .recipeType(recipeType)
                .regressWhenWaiting(false)
                .generator(true)
                .recipeModifier(CosmicLargeTurbineMachine::recipeModifier, true)
                .appearanceBlock(casing)
                .pattern(definition -> MultiblockPatternBuilder
                        .start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                        .slice("CCCC", "CHHC", "CCCC")
                        .slice("CHHC", "RGGR", "CHHC")
                        .slice("CCCC", "CSHC", "CCCC")
                        .where('S', controller(blocks(definition.getBlock())))
                        .where('G', blocks(gear.get()))
                        .where('C', blocks(casing.get()))
                        .where('R',
                                builder("Rotor Holder")
                                        .predicate(ctx -> MetaMachine.getMachine(ctx.level(),
                                                ctx.pos()) instanceof RotorHolderPartMachine rotorHolder &&
                                                ctx.level().getBlockState(
                                                        ctx.pos().relative(rotorHolder.self().getFrontFacing()))
                                                        .isAir())
                                        .candidates(PartAbility.ROTOR_HOLDER.getAllBlocks().stream()
                                                .map(BlockInfo::fromBlock))
                                        .toMultiPredicate()
                                        .addTooltips(Component.translatable("multiblock.gtceu.pattern.clear_amount", 3,
                                                3, 1))
                                        .addTooltips(
                                                Component.translatable("multiblock.gtceu.predicate.tier_must_match",
                                                        VN[tier]))
                                        .setExactLimit(1)
                                        .or(abilities(PartAbility.OUTPUT_ENERGY)).setExactLimit(1))
                        .where('H', blocks(casing.get())
                                .or(autoAbilities(definition.getRecipeTypes(), false, false, true, true, true, true))
                                .or(autoAbilities(true, needsMuffler, false)))
                        .build())
                .recoveryItems(
                        () -> new ItemLike[] {
                                GTMaterialItems.MATERIAL_ITEMS.get(TagPrefix.dustTiny, GTMaterials.Ash).get() })
                .workableCasingModel(casingTexture, overlayModel)
                .tooltips(
                        Component.translatable("cosmiccore.universal.tooltip.base_production_eut", 3072),
                        Component.translatable("gui.gtceu.machine.large_turbine.efficiency_tooltip", VNF[tier]))
                .register();
    }

    public static MachineEntry<MachineDefinition>[] registerSimpleGenerator(String name,
                                                                            DeferredHolder<RecipeType<?>, GTRecipeType> recipeType,
                                                                            Int2IntFunction tankScalingFunction,
                                                                            float hazardStrengthPerOperation,
                                                                            int... tiers) {
        return CosmicMachinesUtils.registerTieredMachines(name,
                (holder, tier) -> new SimpleGeneratorMachine(holder, tier, hazardStrengthPerOperation * tier,
                        tankScalingFunction),
                (tier, builder) -> builder
                        .lang("%s %s Generator %s".formatted(VLVH[tier], toEnglishName(name), VLVT[tier]))
                        // TODO(8.0.0): SimpleGeneratorMachine.EDITABLE_UI_CREATOR + MachineBuilder.editableUI were
                        // removed in the GTCEu UI rewrite (stock GTMachines comments out the same call). Recipe
                        // type/tier wiring below is unaffected; restore the editable XEI UI once MUI2 ports it.
                        // .editableUI(SimpleGeneratorMachine.EDITABLE_UI_CREATOR.apply(GTCEu.id(name), recipeType))
                        .rotationState(RotationState.ALL)
                        .recipeType(recipeType)
                        .ui(GTSingleblockMachinePanels.GENERAL_MACHINE)
                        .recipeModifier(SimpleGeneratorMachine::recipeModifier, true)
                        .addOutputLimit(ItemRecipeCapability.CAP, 0)
                        .addOutputLimit(FluidRecipeCapability.CAP, 0)
                        .simpleGeneratorModel(GTCEu.id("block/generators/" + name))
                        .tooltip(t -> java.util.Arrays.stream(workableTiered(tier, GTValues.V[tier] * 64, recipeType,
                                tankScalingFunction.applyAsInt(tier), false)).forEach(t::tooltip))
                        .register(),
                tiers);
    }

    public static MachineEntry<MachineDefinition>[] registerTieredSingleBlockMachines(String name,
                                                                                      BiFunction<BlockEntityCreationInfo, Integer, MetaMachine> factory,
                                                                                      BiFunction<Integer, MachineBuilder<MachineDefinition, MetaMachine, ?>, MachineEntry<MachineDefinition>> builder,
                                                                                      int... tiers) {
        return registerTieredMachines(name, factory, builder, tiers);
    }

    public static MachineEntry<MachineDefinition>[] registerTieredMachines(String name,
                                                                           BiFunction<BlockEntityCreationInfo, Integer, MetaMachine> factory,
                                                                           BiFunction<Integer, MachineBuilder<MachineDefinition, MetaMachine, ?>, MachineEntry<MachineDefinition>> builder,
                                                                           int... tiers) {
        MachineEntry<MachineDefinition>[] definitions = new MachineEntry[GTValues.TIER_COUNT];
        for (int tier : tiers) {
            var register = REGISTRATE
                    .machine(GTValues.VN[tier].toLowerCase(Locale.ROOT) + "_" + name,
                            info -> factory.apply(info, tier))
                    .tier(tier);
            definitions[tier] = builder.apply(tier, register);
        }
        return definitions;
    }

    public static Pair<MachineEntry<MachineDefinition>, MachineEntry<MachineDefinition>> registerSteamMachines(String name,
                                                                                                               BiFunction<BlockEntityCreationInfo, Boolean, MetaMachine> factory,
                                                                                                               BiFunction<Boolean, MachineBuilder<MachineDefinition, MetaMachine, ?>, MachineEntry<MachineDefinition>> builder) {
        MachineEntry<MachineDefinition> lowTier = builder.apply(false,
                REGISTRATE.machine("lp_%s".formatted(name), info -> factory.apply(info, false))
                        .lang("I DO NOT EXIST")
                        .tier(0));
        MachineEntry<MachineDefinition> highTier = builder.apply(true,
                REGISTRATE.machine("hp_%s".formatted(name), info -> factory.apply(info, true))
                        .lang("High Pressure " + FormattingUtil.toEnglishName(name))
                        .tier(1));
        return Pair.of(lowTier, highTier);
    }

    /** Fluid hatch helper that uses our mod's REGISTRATE (keeps datagen happy). */
    public static MachineEntry<MachineDefinition>[] registerFluidHatches(String name, String displayName,
                                                                         String tooltip,
                                                                         IO io, int initialCapacity, int slots,
                                                                         int[] tiers, PartAbility... abilities) {
        final String pipeOverlay;
        if (slots >= 9) {
            pipeOverlay = "overlay_pipe_9x";
        } else if (slots >= 4) {
            pipeOverlay = "overlay_pipe_4x";
        } else {
            pipeOverlay = null;
        }
        final String ioOverlay = io == IO.OUT ? "overlay_pipe_out_emissive" : "overlay_pipe_in_emissive";
        final String emissiveOverlay = slots > 4 ? OVERLAY_FLUID_HATCH_HALF_PX_TEX : OVERLAY_FLUID_HATCH_TEX;

        return registerTieredMachines(
                name,
                (holder, tier) -> new FluidHatchPartMachine(holder, tier, io, initialCapacity, slots),
                (tier, builder) -> builder
                        .lang(VNF[tier] + ' ' + displayName)
                        .rotationState(RotationState.ALL)
                        .colorOverlayTieredHullModel(ioOverlay, pipeOverlay, emissiveOverlay)
                        .abilities(abilities)
                        .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                        .tooltips(Component.translatable("machine.gtceu." + tooltip + ".tooltip"))
                        .allowCoverOnFront(true)
                        .tooltips(
                                slots == 1 ? Component.translatable(
                                        "cosmiccore.universal.tooltip.fluid_storage_capacity",
                                        FormattingUtil.formatNumbers(
                                                FluidHatchPartMachine.getTankCapacity(initialCapacity, tier))) :
                                        Component.translatable(
                                                "cosmiccore.universal.tooltip.fluid_storage_capacity_mult",
                                                slots,
                                                FormattingUtil.formatNumbers(
                                                        FluidHatchPartMachine.getTankCapacity(initialCapacity, tier))))
                        .register(),
                tiers);
    }
}
