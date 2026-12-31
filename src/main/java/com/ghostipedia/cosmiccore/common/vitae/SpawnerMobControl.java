package com.ghostipedia.cosmiccore.common.vitae;

import com.ghostipedia.cosmiccore.CosmicCore;
import com.ghostipedia.cosmiccore.common.compat.apothic.SpawnerEntityPolicy;
import com.ghostipedia.cosmiccore.common.network.CCoreNetwork;
import com.ghostipedia.cosmiccore.mixin.accessor.LootTableAccessor;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import io.netty.buffer.ByteBuf;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = CosmicCore.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class SpawnerMobControl {

    public static final String SPAWNER_BORN = "cosmiccore:spawner_born";
    public static final TagKey<Item> BLOCKED_DROPS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CosmicCore.MOD_ID, "spawner_blocked_drops"));
    private static final TagKey<EntityType<?>> BLOCKED_EQUIPMENT = TagKey.create(Registries.ENTITY_TYPE,
            CosmicCore.id("spawner_blocked_equipment"));
    private static Sync serverCurse;
    private static Set<ResourceLocation> clientCurse = Set.of();

    private SpawnerMobControl() {}

    @SubscribeEvent(receiveCanceled = true)
    public static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() == MobSpawnType.SPAWNER || event.getSpawnType() == MobSpawnType.TRIAL_SPAWNER) {
            event.getEntity().getSelfAndPassengers()
                    .forEach(entity -> entity.getPersistentData().putBoolean(SPAWNER_BORN, true));
        }
    }

    @SubscribeEvent
    public static void onConversion(LivingConversionEvent.Post event) {
        if (event.getEntity().getPersistentData().getBoolean(SPAWNER_BORN)) {
            event.getOutcome().getPersistentData().putBoolean(SPAWNER_BORN, true);
        }
    }

    @SubscribeEvent
    public static void onSplit(MobSplitEvent event) {
        if (event.getParent().getPersistentData().getBoolean(SPAWNER_BORN)) {
            event.getChildren().forEach(entity -> entity.getPersistentData().putBoolean(SPAWNER_BORN, true));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(SPAWNER_BORN)) {
            event.getDrops().removeIf(drop -> drop.getItem().is(BLOCKED_DROPS));
        }
    }

    @SubscribeEvent
    public static void syncDropCurse(OnDatapackSyncEvent event) {
        if (serverCurse == null || event.getPlayer() == null) {
            var registries = event.getPlayerList().getServer().reloadableRegistries();
            serverCurse = new Sync(BuiltInRegistries.ENTITY_TYPE.stream()
                    .filter(type -> type.is(BLOCKED_EQUIPMENT) ||
                            hasBlockedDrop(registries.getLootTable(type.getDefaultLootTable()), registries,
                                    new HashSet<>()))
                    .map(BuiltInRegistries.ENTITY_TYPE::getKey)
                    .toList());
        }
        event.getRelevantPlayers().forEach(player -> CCoreNetwork.sendToPlayer(player, serverCurse));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        serverCurse = null;
    }

    private static boolean hasBlockedDrop(LootTable table, ReloadableServerRegistries.Holder registries,
                                          Set<LootTable> visited) {
        if (table == LootTable.EMPTY || !visited.add(table)) return false;
        for (var pool : ((LootTableAccessor) table).getPools()) {
            if (hasBlockedEntry(pool.entries, registries, visited)) return true;
        }
        return false;
    }

    private static boolean hasBlockedEntry(List<LootPoolEntryContainer> entries,
                                           ReloadableServerRegistries.Holder registries,
                                           Set<LootTable> visited) {
        for (var entry : entries) {
            if (entry instanceof LootItem item && item.item.is(BLOCKED_DROPS)) return true;
            if (entry instanceof TagEntry tag) {
                for (var item : BuiltInRegistries.ITEM.getTagOrEmpty(tag.tag)) {
                    if (item.is(BLOCKED_DROPS)) return true;
                }
            }
            if (entry instanceof CompositeEntryBase group && hasBlockedEntry(group.children, registries, visited))
                return true;
            if (entry instanceof NestedLootTable nested &&
                    hasBlockedDrop(nested.contents.map(registries::getLootTable, inline -> inline), registries,
                            visited))
                return true;
        }
        return false;
    }

    public static boolean showsDropCurse(ItemStack stack) {
        if (clientCurse.isEmpty()) return false;
        if (stack.getItem() instanceof SpawnEggItem egg) {
            var type = egg.getType(stack);
            return type != null && clientCurse.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        }
        if (!stack.is(Items.SPAWNER)) return false;
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data != null && SpawnerEntityPolicy.hasDropCurse(data.copyTag(), clientCurse);
    }

    public static void clearClientCurse() {
        clientCurse = Set.of();
    }

    public record Sync(List<ResourceLocation> affected) implements CustomPacketPayload {

        public static final Type<Sync> TYPE = new Type<>(CosmicCore.id("spawner_drop_curse"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = ResourceLocation.STREAM_CODEC
                .apply(ByteBufCodecs.list()).map(Sync::new, Sync::affected);

        public void accept() {
            clientCurse = Set.copyOf(affected);
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }
}
