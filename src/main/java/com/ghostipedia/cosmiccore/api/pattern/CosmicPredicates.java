package com.ghostipedia.cosmiccore.api.pattern;

import com.ghostipedia.cosmiccore.api.CosmicCoreAPI;
import com.ghostipedia.cosmiccore.api.machine.feature.IStellarModuleReceiver;
import com.ghostipedia.cosmiccore.common.data.CosmicBlocks;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.Predicates;
import com.gregtechceu.gtceu.api.multiblock.error.BlockMatchingError;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static com.gregtechceu.gtceu.common.data.GTBlocks.*;

public class CosmicPredicates {

    private static Block[] researchHubRingTiers;

    public static Block[] getResearchHubRingTiers() {
        if (researchHubRingTiers == null) {
            researchHubRingTiers = new Block[] {
                    CASING_STEEL_SOLID.get(),           // T1
                    CASING_ALUMINIUM_FROSTPROOF.get(),  // T2
                    CASING_STAINLESS_CLEAN.get(),       // T3
                    CASING_TITANIUM_STABLE.get(),       // T4
                    CASING_TUNGSTENSTEEL_ROBUST.get()   // T5
            };
        }
        return researchHubRingTiers;
    }

    // Predicates only check block PRESENCE. Type/tier consistency is re-derived post-formation by the
    // controller (see decision: match-context accumulator removed in GTCEu 8.0.0).

    // autoAbilities(recipeType) silently contributes its own INPUT_ENERGY sub-predicate (min 1, max 2)
    // whenever the recipe type consumes EU. Unioned with an explicit INPUT_ENERGY predicate, each placed
    // hatch can only satisfy ONE of the two counters, so "setExactLimit(1)" multis refuse to form until
    // a second hatch feeds the duplicate. Multis declaring their own energy predicate must use this.
    public static MultiPredicate autoAbilitiesNoEnergyIn(GTRecipeType... recipeType) {
        return Predicates.autoAbilities(recipeType, false, true, true, true, true, true);
    }

    @SafeVarargs
    public static MultiPredicate autoAbilitiesNoEnergyIn(Supplier<GTRecipeType>... recipeTypes) {
        return autoAbilitiesNoEnergyIn(Arrays.stream(recipeTypes).map(Supplier::get).toArray(GTRecipeType[]::new));
    }

    public static MultiPredicate magnetCoils() {
        List<Block> blocks = CosmicCoreAPI.MAGNET_COILS.values().stream().map(s -> (Block) s.get()).toList();
        return Predicates.builder("Magnet Coils")
                .predicate(ctx -> blocks.stream().anyMatch(ctx.state()::is))
                .errorFunction(ctx -> new BlockMatchingError(ctx.pos(), blocks))
                .candidates(CosmicCoreAPI.MAGNET_COILS.entrySet().stream()
                        .sorted(Comparator.comparingInt(e -> e.getKey().getMagnetFieldCapacity()))
                        .map(e -> new BlockInfo(e.getValue().get().defaultBlockState()))
                        .toList())
                .toMultiPredicate()
                .addTooltips(Component.translatable("multiblock.gtceu.pattern.coils_must_match"));
    }

    public static MultiPredicate powerCapacitorBatteries() {
        List<Block> batteries = new ArrayList<>(List.of(
                CosmicBlocks.LV_CAPACITOR_BATTERY.get(),
                CosmicBlocks.MV_CAPACITOR_BATTERY.get(),
                CosmicBlocks.HV_CAPACITOR_BATTERY.get()));
        GTCEuAPI.PSS_BATTERIES.entrySet().stream()
                .filter(entry -> entry.getKey().getTier() > GTValues.HV && entry.getKey().getCapacity() > 0)
                .sorted(Comparator.comparingInt(entry -> entry.getKey().getTier()))
                .forEach(entry -> batteries.add(entry.getValue().get()));
        batteries.add(CosmicBlocks.EMPTY_TIER_0_CAPACITOR.get());
        return Predicates.blocks("PowerCapacitorBatteries", batteries)
                .addTooltips(Component.translatable("cosmiccore.multiblock.pattern.power_capacitor_batteries"));
    }

    public static MultiPredicate blockById(ResourceLocation blockId) {
        return Predicates.builder("Block " + blockId)
                .predicate(ctx -> blockId.equals(BuiltInRegistries.BLOCK.getKey(ctx.state().getBlock())))
                .candidates(BuiltInRegistries.BLOCK.getOptional(blockId)
                        .map(block -> List.of(BlockInfo.fromBlock(block)))
                        .orElse(List.of()))
                .contents(builder -> builder.append(blockId))
                .toMultiPredicate();
    }

    public static MultiPredicate starLadderModules() {
        List<Block> blocks = CosmicCoreAPI.STARLADDER_MODULES.values().stream().map(s -> (Block) s.get()).toList();
        return Predicates.builder("Star Ladder Modules")
                .predicate(ctx -> blocks.stream().anyMatch(ctx.state()::is))
                .errorFunction(ctx -> new BlockMatchingError(ctx.pos(), blocks))
                .candidates(blocks.stream().map(BlockInfo::fromBlock))
                .toMultiPredicate()
                .addTooltips(Component.translatable("multiblock.gtceu.pattern.filters_must_match"));
    }

    public static MultiPredicate stellarModuleSlot() {
        return Predicates.builder("Stellar Module Slot")
                .predicate(ctx -> {
                    if (ctx.state().isAir()) return true;
                    var machine = MetaMachine.getMachine(ctx.level(), ctx.pos());
                    return machine instanceof MultiblockControllerMachine && machine instanceof IStellarModuleReceiver;
                })
                .candidates(List.of(BlockInfo.EMPTY))
                .toMultiPredicate()
                .addTooltips(Component.translatable("cosmiccore.multiblock.pattern.stellar_module_slot"));
    }

    // SLRH tier predicates - accept air or the tier block (presence only). Tier completeness is
    // re-derived post-formation by StarLadderResearchHubMachine via getSLRHTierForBlock + validateSLRHTier.

    public static MultiPredicate slrhTier0BlockA() {
        return slrhTierBlock(CosmicBlocks.SUPERHEAVY_STEEL_CASING.get());
    }

    public static MultiPredicate slrhTier0BlockB() {
        return slrhTierBlock(CosmicBlocks.BOLTED_HEAVY_FRAME_CASING.get());
    }

    public static MultiPredicate slrhTier0BlockC() {
        return slrhTierBlock(CosmicBlocks.SOMARUST_CASING.get());
    }

    public static MultiPredicate slrhTier0BlockD() {
        return slrhTierBlock(CosmicBlocks.SOUL_MUTED_CASING.get());
    }

    public static MultiPredicate slrhTier1Block() {
        return slrhTierBlock(CosmicBlocks.BICHROMAL_NEVRAMITE_CASING.get());
    }

    public static MultiPredicate slrhTier2BlockF() {
        return slrhTierBlock(CosmicBlocks.OSCILLATING_GILDED_PTHANTERUM_CASING.get());
    }

    public static MultiPredicate slrhTier2BlockG() {
        return slrhTierBlock(CosmicBlocks.HIGHLY_FLEXIBLE_REINFORCED_TRINAVINE_CASING.get());
    }

    public static MultiPredicate slrhTier3BlockH() {
        return slrhTierBlock(CosmicBlocks.ROYAL_ICHORIUM_CASING.get());
    }

    public static MultiPredicate slrhTier3BlockI() {
        return slrhTierBlock(CosmicBlocks.MULTIPURPOSE_INTERSTELLAR_GRADE_CASING.get());
    }

    public static MultiPredicate slrhTier3BlockJ() {
        return slrhTierBlock(CosmicBlocks.ULTRA_POWERED_CASING.get());
    }

    private static MultiPredicate slrhTierBlock(Block requiredBlock) {
        return Predicates.builder("SLRH Tier Block")
                .predicate(ctx -> ctx.state().isAir() || ctx.state().is(requiredBlock))
                .errorFunction(ctx -> new BlockMatchingError(ctx.pos(), List.of(requiredBlock)))
                .candidates(List.of(BlockInfo.fromBlock(requiredBlock), BlockInfo.EMPTY))
                .toMultiPredicate()
                .addTooltips(Component.translatable("cosmiccore.multiblock.pattern.slrh_tier_block"));
    }

    /**
     * Maps an SLRH casing block to its tier, or -1 if the block is not an SLRH tier casing.
     * Used by the controller to re-derive tier completeness from the formed structure.
     */
    public static int getSLRHTierForBlock(BlockState state) {
        if (state.is(CosmicBlocks.SUPERHEAVY_STEEL_CASING.get()) ||
                state.is(CosmicBlocks.BOLTED_HEAVY_FRAME_CASING.get()) ||
                state.is(CosmicBlocks.SOMARUST_CASING.get()) ||
                state.is(CosmicBlocks.SOUL_MUTED_CASING.get())) {
            return 0;
        }
        if (state.is(CosmicBlocks.BICHROMAL_NEVRAMITE_CASING.get())) {
            return 1;
        }
        if (state.is(CosmicBlocks.OSCILLATING_GILDED_PTHANTERUM_CASING.get()) ||
                state.is(CosmicBlocks.HIGHLY_FLEXIBLE_REINFORCED_TRINAVINE_CASING.get())) {
            return 2;
        }
        if (state.is(CosmicBlocks.ROYAL_ICHORIUM_CASING.get()) ||
                state.is(CosmicBlocks.MULTIPURPOSE_INTERSTELLAR_GRADE_CASING.get()) ||
                state.is(CosmicBlocks.ULTRA_POWERED_CASING.get())) {
            return 3;
        }
        return -1;
    }

    public static int validateSLRHTier(Set<Integer> tiersWithBlocks, Set<Integer> tiersWithAir) {
        if (tiersWithBlocks == null || tiersWithBlocks.isEmpty()) {
            return -1;
        }

        boolean t0HasBlocks = tiersWithBlocks.contains(0);
        boolean t0HasAir = tiersWithAir != null && tiersWithAir.contains(0);

        if (!t0HasBlocks || t0HasAir) {
            return -1;
        }

        int highestCompleteTier = 0;
        for (int tier = 1; tier <= 3; tier++) {
            boolean hasBlocks = tiersWithBlocks.contains(tier);
            boolean hasAir = tiersWithAir != null && tiersWithAir.contains(tier);

            if (hasBlocks && !hasAir && tier == highestCompleteTier + 1) {
                highestCompleteTier = tier;
            }
        }

        return highestCompleteTier;
    }

    public static int getSLRHPartialTierIndex(Set<Integer> tiersWithBlocks, Set<Integer> tiersWithAir) {
        if (tiersWithAir == null) {
            return 0;
        }

        boolean t0HasBlocks = tiersWithBlocks != null && tiersWithBlocks.contains(0);
        boolean t0HasAir = tiersWithAir.contains(0);
        if (t0HasAir) {
            return t0HasBlocks ? 0 : -1;
        }

        for (int tier = 1; tier <= 3; tier++) {
            boolean hasBlocks = tiersWithBlocks != null && tiersWithBlocks.contains(tier);
            boolean hasAir = tiersWithAir.contains(tier);
            if (hasBlocks && hasAir) {
                return tier;
            }
        }
        return 0;
    }

    public static void init() {}
}
