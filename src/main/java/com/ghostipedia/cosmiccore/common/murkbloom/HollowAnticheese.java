package com.ghostipedia.cosmiccore.common.murkbloom;

import com.ghostipedia.cosmiccore.CosmicCore;
import com.ghostipedia.cosmiccore.common.compat.hooked.HookedCompat;
import com.ghostipedia.cosmiccore.common.data.CosmicDamageTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.ContraptionMovementSetting;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.contraptions.actors.psi.PortableStorageInterfaceMovement;
import com.simibubi.create.content.contraptions.data.ContraptionPickupLimiting;
import com.simibubi.create.content.contraptions.mounted.MinecartContraptionItem;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = CosmicCore.MOD_ID)
public final class HollowAnticheese {

    private HollowAnticheese() {}

    public static final double SPEED_KILL_SQ = 1.0;
    public static final double NOISE_MOUNT = 6;
    public static final double NOISE_INTERACT = 2;
    public static final int FLOOD_FILL_CAP = 2048;
    public static final float AIR_KILL_DAMAGE = 100f;
    public static final double NOISE_HOOKSHOT = 22;
    public static final int HOOK_GRACE_TICKS = 100;

    private static final Map<UUID, Long> BOOST_GRACE = new HashMap<>();
    private static final Map<UUID, Boolean> HOOK_LIVE = new HashMap<>();

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        Entity entity = event.getEntity();
        if (blocksTeleport(entity, entity.level(), event.getTargetY())) event.setCanceled(true);
    }

    public static boolean blocksTeleport(Entity entity, Level destination, double targetY) {
        if (entity.level().isClientSide) return false;
        boolean fromHollow = MurkbloomServerLogic.inHollow(entity.level(), entity.getY());
        boolean toHollow = MurkbloomServerLogic.inHollow(destination, targetY);
        if (!fromHollow && !toHollow) return false;
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("cosmiccore.abyss.no_teleport"), true);
        }
        return true;
    }

    @SubscribeEvent
    public static void onDimensionTravel(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide || !MurkbloomServerLogic.inHollow(entity.level(), entity.getY())) return;
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        event.setCanceled(true);
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("cosmiccore.abyss.no_teleport"), true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (!MurkbloomServerLogic.inHollow(player)) return;

        if (player.isPassenger()) {
            Entity vehicle = player.getVehicle();
            player.stopRiding();
            returnVehicleToShelf(vehicle);
        }

        boolean hookLive = HookedCompat.hookActive(player);
        if (hookLive && !HOOK_LIVE.getOrDefault(player.getUUID(), false)) {
            recordBoost(player);
        }
        HOOK_LIVE.put(player.getUUID(), hookLive);

        if (player.getDeltaMovement().lengthSqr() > SPEED_KILL_SQ && !boostGraceActive(player)) {
            if (hookLive) {
                recordBoost(player);
            } else {
                player.hurt(CosmicDamageTypes.source(player.level(), CosmicDamageTypes.TOO_LOUD), Float.MAX_VALUE);
            }
        }

        if (!player.isUnderWater()) {
            player.hurt(CosmicDamageTypes.source(player.level(), CosmicDamageTypes.MURKBLOOM), AIR_KILL_DAMAGE);
        }
    }

    private static boolean boostGraceActive(ServerPlayer player) {
        Long until = BOOST_GRACE.get(player.getUUID());
        if (until == null) return false;
        if (player.level().getGameTime() > until) {
            BOOST_GRACE.remove(player.getUUID());
            return false;
        }
        return true;
    }

    public static void onAirSigilBoost(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || !MurkbloomServerLogic.inHollow(player)) return;
        recordBoost(player);
        player.displayClientMessage(Component.translatable("cosmiccore.abyss.air_sigil"), true);
    }

    private static void recordBoost(ServerPlayer player) {
        BOOST_GRACE.put(player.getUUID(), player.level().getGameTime() + HOOK_GRACE_TICKS);
        MurkbloomServerLogic.impulse(player, NOISE_HOOKSHOT, false, MurkbloomServerLogic.KIND_HIT);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BOOST_GRACE.remove(event.getEntity().getUUID());
        HOOK_LIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos().immutable();
        if (!MurkbloomServerLogic.inHollow(level, pos.getY())) return;
        level.getServer().execute(() -> floodFill(level, pos));
    }

    private static void floodFill(ServerLevel level, BlockPos start) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        int placed = 0;
        while (!queue.isEmpty() && placed < FLOOD_FILL_CAP) {
            BlockPos pos = queue.poll();
            if (!seen.add(pos)) continue;
            if (pos.getY() > MurkbloomServerLogic.ENTRY_Y) continue;
            if (!level.getBlockState(pos).isAir()) continue;
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            placed++;
            for (Direction direction : Direction.values()) {
                queue.add(pos.relative(direction));
            }
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        Entity entity = event.getEntity();
        if (entity instanceof Player) return;
        if (!MurkbloomServerLogic.inHollow(event.getLevel(), entity.getY())) return;

        if (entity instanceof AbstractMinecart || entity instanceof Boat) {
            returnVehicleToShelf(entity);
        } else if (entity instanceof LivingEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractMinecart cart)) return;
        if (cart.level().isClientSide || !MurkbloomServerLogic.inHollow(cart.level(), cart.getY())) return;
        if (!collapseCartContraption(cart)) {
            returnVehicleToShelf(cart);
        }
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (!event.isMounting()) return;
        if (!(event.getEntityMounting() instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (!MurkbloomServerLogic.inHollow(player)) return;

        event.setCanceled(true);
        MurkbloomServerLogic.impulse(player, NOISE_MOUNT, false, MurkbloomServerLogic.KIND_HIT);
        player.displayClientMessage(Component.translatable("cosmiccore.abyss.no_mount"), true);
    }

    private static void returnVehicleToShelf(Entity vehicle) {
        if (vehicle == null || vehicle instanceof Player) return;
        vehicle.setDeltaMovement(0, 0, 0);
        vehicle.resetFallDistance();
        vehicle.setPos(vehicle.getX(), MurkbloomServerLogic.ENTRY_Y + 1.0, vehicle.getZ());
    }

    private static boolean collapseCartContraption(AbstractMinecart cart) {
        if (!(cart.level() instanceof ServerLevel level)) return false;
        OrientedContraptionEntity entity = cart.getPassengers().stream()
                .filter(OrientedContraptionEntity.class::isInstance)
                .map(OrientedContraptionEntity.class::cast)
                .findFirst()
                .orElse(null);
        if (entity == null) return false;

        Contraption contraption = entity.getContraption();
        if (ContraptionMovementSetting.isNoPickup(contraption.getBlocks().values())) return false;
        ItemStack stack = MinecartContraptionItem.create(cart.getMinecartType(), entity);
        if (stack.isEmpty() ||
                ContraptionPickupLimiting.isTooLargeForPickup(stack.saveOptional(level.registryAccess()))) {
            return false;
        }

        if (cart.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, cart.getCustomName());
        }
        contraption.stop(level);
        for (var actor : contraption.getActors()) {
            MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(actor.left.state());
            if (behaviour instanceof PortableStorageInterfaceMovement interfaceMovement) {
                interfaceMovement.reset(actor.right);
            }
        }

        ItemEntity item = new ItemEntity(level, cart.getX(), MurkbloomServerLogic.ENTRY_Y + 1.0, cart.getZ(), stack);
        item.setDefaultPickUpDelay();
        entity.discard();
        cart.discard();
        level.addFreshEntity(item);
        return true;
    }
}
