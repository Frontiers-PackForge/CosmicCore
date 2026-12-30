package com.ghostipedia.cosmiccore.common.machine.multiblock.tier;

import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockMachine;

import com.gregtechceu.gtceu.api.block.MetaMachineBlock;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandablePattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.multiblock.predicates.BasePredicate;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.api.multiblock.util.PatternOrientation;
import com.gregtechceu.gtceu.api.multiblock.util.StructureHelper;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TieredMultiblockTerminal {

    private TieredMultiblockTerminal() {}

    public static boolean build(Level level, MultiblockControllerMachine controller,
                                ITieredMultiblockMachine tiered, boolean flipped,
                                Map<BlockPos, BlockState> requestedPreferences) {
        StructurePattern pattern = TieredMultiblockPatterns.pattern(controller.getDefinition(),
                tiered.getStructureTier());
        StructureHelper helper;
        if (pattern instanceof BlockPattern blockPattern) {
            Int2IntArrayMap repeats = new Int2IntArrayMap();
            for (int index = 0; index < blockPattern.getSlices().length; index++) {
                repeats.put(index, blockPattern.getSlices()[index].getMinRepeats());
            }
            helper = StructureHelper.blockPattern(repeats);
        } else if (pattern instanceof ExpandablePattern expandablePattern) {
            IntArrayList dimensions = new IntArrayList();
            expandablePattern.getBoundsConstraints().apply().stream()
                    .mapToInt(Pair::left)
                    .forEach(dimensions::add);
            helper = StructureHelper.expandable(dimensions);
        } else {
            return false;
        }

        var schema = new MultiblockSchemaInfo(controller.getDefinition());
        schema.setFlipped(flipped);
        var orientation = schema.getOrientation();
        Map<BlockPos, BlockInfo> canonicalStructure = new HashMap<>();
        try {
            helper.populate(schema, canonicalStructure, pattern, null, orientation);
        } catch (RuntimeException ignored) {
            return false;
        }
        if (!requestedPreferences.isEmpty() &&
                !canonicalStructure.keySet().equals(requestedPreferences.keySet())) {
            return false;
        }

        Map<BlockPos, BlockInfo> structureBlocks = new HashMap<>();
        Object2ObjectOpenHashMap<BlockPos, BlockInfo> preferences = new Object2ObjectOpenHashMap<>();
        if (pattern instanceof BlockPattern) {
            for (var entry : requestedPreferences.entrySet()) {
                MultiPredicate predicate = helper.getPredicateFromPos(pattern, entry.getKey(), orientation);
                if (predicate == null) return false;
                List<BlockInfo> candidates = predicate.expand().stream()
                        .flatMap(basePredicate -> basePredicate.getCandidates().stream())
                        .distinct()
                        .toList();
                BlockInfo requested = BlockInfo.fromBlockState(entry.getValue());
                BlockInfo canonical = candidates.stream()
                        .filter(requested::equals)
                        .findFirst()
                        .orElse(null);
                if (canonical == null && entry.getValue().getBlock() instanceof MetaMachineBlock) {
                    List<BlockInfo> sameBlock = candidates.stream()
                            .filter(candidate -> candidate.getBlockState().getBlock() == entry.getValue().getBlock())
                            .toList();
                    if (sameBlock.size() == 1) canonical = sameBlock.getFirst();
                }
                if (canonical == null) return false;
                preferences.put(entry.getKey(), canonical);
            }
        }
        if (requestedPreferences.isEmpty()) {
            structureBlocks.putAll(canonicalStructure);
        } else {
            if (pattern instanceof BlockPattern blockPattern &&
                    !satisfiesGlobalMinimums(blockPattern, preferences)) {
                return false;
            }
            try {
                helper.populate(schema, structureBlocks, pattern, preferences, orientation);
            } catch (RuntimeException ignored) {
                return false;
            }
        }
        if (structureBlocks.isEmpty()) return false;

        BlockPos patternControllerPos = structureBlocks.entrySet().stream()
                .filter(entry -> entry.getValue().getBlockState().getBlock() == controller.getDefinition().getBlock())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (patternControllerPos == null) return false;
        var worldStructure = helper.reorient(structureBlocks, patternControllerPos, orientation,
                controller.getBlockPos(), PatternOrientation.of(controller, flipped));
        worldStructure.forEach((pos, info) -> level.setBlockAndUpdate(pos, info.getBlockState()));
        controller.getDefaultPatternState().getCache().clear();
        controller.getDefaultPatternState().setShouldUpdate(true);
        controller.getDefaultPatternState().setState(
                com.gregtechceu.gtceu.api.multiblock.pattern.PatternState.CheckState.UNINITIALIZED);
        controller.checkAndFormStructure();
        return true;
    }

    private static boolean satisfiesGlobalMinimums(BlockPattern pattern,
                                                   Object2ObjectOpenHashMap<BlockPos, BlockInfo> preferences) {
        Set<BasePredicate> checked = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (MultiPredicate predicate : pattern.getPredicates().values()) {
            for (BasePredicate basePredicate : predicate.expand()) {
                if (!checked.add(basePredicate) || basePredicate.getMinCount() <= 0) continue;
                long count = preferences.values().stream()
                        .filter(basePredicate.getCandidates()::contains)
                        .count();
                if (count < basePredicate.getMinCount()) return false;
            }
        }
        return true;
    }
}
