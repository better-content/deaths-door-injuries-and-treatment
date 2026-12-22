package com.bettercontent.betterdeathsdoor.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** A complete replacement, including an empty list when the last nearby body disappears. */
public record LastBodiesPacket(List<Body> bodies) {
    public static final int RANGE = 64;
    public record Body(UUID owner, ResourceLocation dimension, BlockPos pos, int layers) {}

    public static int layers(Player player) {
        int mask = 0;
        for (var part : PlayerModelPart.values())
            if (player.isModelPartShown(part)) mask |= part.getMask();
        return mask;
    }

    static LastBodiesPacket nearby(List<Body> online, UUID viewer, ResourceLocation dimension, Vec3 eye) {
        return new LastBodiesPacket(online.stream().filter(body -> !body.owner.equals(viewer)
                && body.dimension.equals(dimension)
                && body.pos.distToCenterSqr(eye) <= RANGE * RANGE).toList());
    }

    static void encode(LastBodiesPacket packet, FriendlyByteBuf buf) {
        buf.writeCollection(packet.bodies, (out, body) -> {
            out.writeUUID(body.owner);
            out.writeResourceLocation(body.dimension);
            out.writeBlockPos(body.pos);
            out.writeByte(body.layers);
        });
    }

    static LastBodiesPacket decode(FriendlyByteBuf buf) {
        return new LastBodiesPacket(buf.readList(in -> new Body(in.readUUID(), in.readResourceLocation(), in.readBlockPos(), in.readUnsignedByte())));
    }

    static void handle(LastBodiesPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> com.bettercontent.betterdeathsdoor.client.LastBodyRenderer.accept(packet));
        context.get().setPacketHandled(true);
    }
}
