package com.ghostipedia.cosmiccore.integration.emi;

import com.ghostipedia.cosmiccore.api.machine.multiblock.ITieredMultiblockPreview;
import com.ghostipedia.cosmiccore.client.renderer.deployment.LeylineEncoderCache;
import com.ghostipedia.cosmiccore.mixin.CosmicCoreMixinPlugin;
import com.ghostipedia.cosmiccore.mixin.gttweak.emi.MultiblockSchemaInfoAccessor;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.api.multiblock.util.PatternOrientation;
import com.gregtechceu.gtceu.api.multiblock.util.StructureHelper;
import com.gregtechceu.gtceu.client.mui.schema.MutableSchema;
import com.gregtechceu.gtceu.common.mui.multipreview.MultiblockSchemaInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import it.unimi.dsi.fastutil.longs.Long2ReferenceMaps;
import it.unimi.dsi.fastutil.longs.Long2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMaps;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

import java.lang.ref.SoftReference;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine.DEFAULT_STRUCTURE;

public final class MultiblockPreviewSchemaCache {

    private static final int AERONAUTICS_GUARD_LIMIT = 2_048;
    private static final int ABSOLUTE_GUARD_LIMIT = 32_768;
    private static final Map<MultiblockMachineDefinition, SoftReference<PreparedSchema>> CACHE = new ConcurrentHashMap<>();
    private static final Map<MultiblockMachineDefinition, GuardedSchema> GUARDED_CACHE = new ConcurrentHashMap<>();

    private MultiblockPreviewSchemaCache() {}

    public static void clear() {
        CACHE.clear();
        GUARDED_CACHE.clear();
        LeylineEncoderCache.clear();
    }

    public static boolean capturePreview(MultiblockSchemaInfo info, StructurePattern pattern,
                                         Map<BlockPos, BlockInfo> blocks) {
        var definition = info.getDefinition();
        boolean standard = info.getMapSchema() == null && info.getUserGlobalBlockPreferences().isEmpty() &&
                info.getBlockPreferences().isEmpty() && !info.isIgnorePreviewCount() &&
                info.getOrientation().equals(PatternOrientation.of(definition, false)) &&
                (!(info instanceof ITieredMultiblockPreview preview) || preview.cosmiccore$getPreviewTier() == 0);
        if (standard) {
            var defaults = new MultiblockSchemaInfo(definition);
            pattern.createStructureHelperFromSchemaInfo(defaults);
            if (info.getUserSliceRepeats().equals(defaults.getUserSliceRepeats()) &&
                    info.getUserDimensions().equals(defaults.getUserDimensions())) {
                capture(definition, blocks);
            }
        }
        if (!shouldGuard(blocks.size())) return false;
        info.getBlockCounts().clear();
        blocks.values().stream().filter(BlockInfo::nonAir)
                .forEach(block -> info.getBlockCounts().mergeInt(block.getBlockState().getBlock(), 1, Integer::sum));
        info.getStructureBlocks().clear();
        if (info instanceof LeylineEncoderCache.EncoderSchema) info.getStructureBlocks().putAll(blocks);
        if (info.getMapSchema() == null) {
            info.setMapSchema(emptyPreview());
        } else {
            info.getMapSchema().setBlocks(Long2ReferenceMaps.emptyMap());
        }
        return true;
    }

    private static MutableSchema emptyPreview() {
        return new MutableSchema() {

            @Override
            public com.mojang.datafixers.util.Pair<BlockPos, BlockPos> getBounds() {
                return getBlocks().isEmpty() ? com.mojang.datafixers.util.Pair.of(BlockPos.ZERO, BlockPos.ZERO) :
                        super.getBounds();
            }
        };
    }

    public static void capture(MultiblockMachineDefinition definition, Map<BlockPos, BlockInfo> blocks) {
        if (shouldGuard(blocks.size())) {
            Reference2IntMap<Block> blockCounts = new Reference2IntOpenHashMap<>();
            blocks.values().stream().filter(BlockInfo::nonAir)
                    .forEach(info -> blockCounts.mergeInt(info.getBlockState().getBlock(), 1, Integer::sum));
            GUARDED_CACHE.put(definition, new GuardedSchema(Reference2IntMaps.unmodifiable(blockCounts)));
            CACHE.remove(definition);
            return;
        }

        GUARDED_CACHE.remove(definition);
        Long2ReferenceMap<BlockState> states = new Long2ReferenceOpenHashMap<>(blocks.size());
        blocks.forEach((pos, info) -> states.put(pos.asLong(), info.getBlockState()));
        CACHE.put(definition, new SoftReference<>(new PreparedSchema(Long2ReferenceMaps.unmodifiable(states))));
    }

    public static boolean apply(MultiblockMachineDefinition definition, MultiblockSchemaInfo schemaInfo,
                                Direction frontFacing, Direction upFacing, boolean isFlipped) {
        if (schemaInfo.getMapSchema() != null || !schemaInfo.getBlockPreferences().isEmpty() ||
                schemaInfo.isIgnorePreviewCount() || !schemaInfo.getUserGlobalBlockPreferences().isEmpty() ||
                !schemaInfo.getUserSliceRepeats().isEmpty() || !schemaInfo.getUserDimensions().isEmpty() ||
                isFlipped || frontFacing != definition.getRotationState().defaultDirection ||
                upFacing != getDefaultUpFacing(definition) ||
                schemaInfo instanceof ITieredMultiblockPreview preview && preview.cosmiccore$getPreviewTier() != 0)
            return false;
        GuardedSchema guardedSchema = GUARDED_CACHE.get(definition);
        if (guardedSchema != null) {
            if (schemaInfo instanceof LeylineEncoderCache.EncoderSchema) return false;
            schemaInfo.getBlockCounts().clear();
            schemaInfo.getBlockCounts().putAll(guardedSchema.blockCounts());
            schemaInfo.getStructureBlocks().clear();
            schemaInfo.setMapSchema(emptyPreview());
            StructureHelper structureHelper = createStructureHelper(definition, schemaInfo);
            if (structureHelper != null) {
                ((MultiblockSchemaInfoAccessor) schemaInfo).cosmiccore$setStructureHelper(structureHelper);
            }
            return true;
        }

        if (schemaInfo.getStructureHelper() != null || !schemaInfo.getBlockCounts().isEmpty() ||
                !schemaInfo.getStructureBlocks().isEmpty())
            return false;

        SoftReference<PreparedSchema> reference = CACHE.get(definition);
        PreparedSchema preparedSchema = reference == null ? null : reference.get();
        if (preparedSchema == null) {
            if (reference != null) {
                CACHE.remove(definition, reference);
            }
            return false;
        }

        StructureHelper structureHelper = createStructureHelper(definition, schemaInfo);
        if (structureHelper == null) {
            return false;
        }

        Map<BlockPos, BlockInfo> structureBlocks = new HashMap<>(preparedSchema.states().size());
        preparedSchema.states().long2ReferenceEntrySet().forEach(entry -> {
            BlockState state = entry.getValue();
            structureBlocks.put(BlockPos.of(entry.getLongKey()), BlockInfo.fromBlockState(state));
            if (!state.isAir()) schemaInfo.getBlockCounts().mergeInt(state.getBlock(), 1, Integer::sum);
        });

        schemaInfo.setMapSchema(new MutableSchema(preparedSchema.states()));
        schemaInfo.getStructureBlocks().putAll(structureBlocks);
        ((MultiblockSchemaInfoAccessor) schemaInfo).cosmiccore$setStructureHelper(structureHelper);
        return true;
    }

    private static boolean shouldGuard(int blockCount) {
        return blockCount > ABSOLUTE_GUARD_LIMIT ||
                blockCount > AERONAUTICS_GUARD_LIMIT && ModList.get().isLoaded("aeronautics") &&
                        !CosmicCoreMixinPlugin.isAeronauticsSchemaBypassAvailable();
    }

    private static StructureHelper createStructureHelper(MultiblockMachineDefinition definition,
                                                         MultiblockSchemaInfo schemaInfo) {
        StructurePattern pattern = definition.getStructurePatterns().get(DEFAULT_STRUCTURE).get();
        return pattern.createStructureHelperFromSchemaInfo(schemaInfo);
    }

    private static Direction getDefaultUpFacing(MultiblockMachineDefinition definition) {
        return PatternOrientation.of(definition, false).upwards();
    }

    private record PreparedSchema(Long2ReferenceMap<BlockState> states) {}

    private record GuardedSchema(Reference2IntMap<Block> blockCounts) {}
}
