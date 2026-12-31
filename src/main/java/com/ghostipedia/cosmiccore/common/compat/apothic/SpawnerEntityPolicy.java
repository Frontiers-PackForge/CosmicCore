package com.ghostipedia.cosmiccore.common.compat.apothic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

public final class SpawnerEntityPolicy {

    private SpawnerEntityPolicy() {}

    public static boolean hasDropCurse(CompoundTag spawner, Set<ResourceLocation> affected) {
        if (matches(spawner.getCompound("SpawnData").getCompound("entity"), affected)) return true;
        for (Tag entry : spawner.getList("SpawnPotentials", Tag.TAG_COMPOUND)) {
            if (matches(((CompoundTag) entry).getCompound("data").getCompound("entity"), affected)) return true;
        }
        return false;
    }

    private static boolean matches(CompoundTag entity, Set<ResourceLocation> affected) {
        ResourceLocation id = ResourceLocation.tryParse(entity.getString("id"));
        if (id != null && affected.contains(id)) return true;
        for (Tag passenger : entity.getList("Passengers", Tag.TAG_COMPOUND)) {
            if (matches((CompoundTag) passenger, affected)) return true;
        }
        return false;
    }
}
