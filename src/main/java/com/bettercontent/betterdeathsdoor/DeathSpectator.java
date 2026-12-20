package com.bettercontent.betterdeathsdoor;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/** Snapshot at final damage, not at respawn (the projectile may already be gone). */
public final class DeathSpectator {
    public static final String WATCH = "better_deaths_door:watch";
    private static final String KEY = "better_deaths_door:final_impact";
    private DeathSpectator() {}

    public static void capture(ServerPlayer player, DamageSource source) {
        var tag = new CompoundTag();
        tag.putString("dimension", player.level().dimension().location().toString());
        tag.putDouble("x", player.getX()); tag.putDouble("y", player.getY()); tag.putDouble("z", player.getZ());
        tag.putFloat("yaw", player.getYRot()); tag.putFloat("pitch", player.getXRot());
        var push = impulse(RevivalManager.incomingDirection(player, source), source.is(DamageTypeTags.IS_EXPLOSION));
        tag.putDouble("dx", push.x); tag.putDouble("dy", push.y); tag.putDouble("dz", push.z);
        player.getPersistentData().put(KEY, tag);
    }

    static Vec3 impulse(Vec3 towardSource, boolean explosion) {
        if (towardSource.lengthSqr() < 1e-6) return new Vec3(0, .12, 0);
        return towardSource.normalize().scale(explosion ? -.55 : -.38).add(0, .14, 0);
    }

    public static void clear(ServerPlayer player) {
        player.getPersistentData().remove(WATCH);
        player.getPersistentData().remove(KEY);
    }

    /** Called once on the native replacement, after the shared spectator gate succeeds. */
    public static Vec3 enter(ServerPlayer original, ServerPlayer player) {
        var tag = original.getPersistentData().getCompound(KEY);
        var dim = ResourceLocation.tryParse(tag.getString("dimension"));
        if (dim == null || !player.isSpectator()) return null;
        var level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (level == null) return null;
        player.teleportTo(level, tag.getDouble("x"), Math.max(level.getMinBuildHeight(), tag.getDouble("y")),
                tag.getDouble("z"), tag.getFloat("yaw"), tag.getFloat("pitch"));
        return new Vec3(tag.getDouble("dx"), tag.getDouble("dy"), tag.getDouble("dz"));
    }
}
