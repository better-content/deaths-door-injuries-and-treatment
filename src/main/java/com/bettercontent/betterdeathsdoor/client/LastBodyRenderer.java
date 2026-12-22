package com.bettercontent.betterdeathsdoor.client;

import com.bettercontent.betterdeathsdoor.RevivalMod;
import com.bettercontent.betterdeathsdoor.network.LastBodiesPacket;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import java.util.SplittableRandom;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vanilla owns persistence. Remote sites are a connection-local snapshot. */
@Mod.EventBusSubscriber(modid = RevivalMod.MOD_ID, value = Dist.CLIENT)
public final class LastBodyRenderer {
    private static final float PLAYER_SCALE = .9375f; // PlayerRenderer.scale in 1.20.1
    private static PlayerModel<AbstractClientPlayer> wide, slim, posed;
    private static GlobalPos posedAt;
    private static List<LastBodiesPacket.Body> remote = List.of();
    private LastBodyRenderer() {}

    public static void accept(LastBodiesPacket packet) { remote = packet.bodies(); }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { remote = List.of(); }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        var level = mc.level;
        if (player == null || level == null || !player.isAlive()) return;
        var death = player.getLastDeathLocation().orElse(null);
        if (death != null) draw(event, death, player.getModelName(), player.getSkinTextureLocation(), LastBodiesPacket.layers(player));
        for (var body : remote) {
            if (!level.dimension().location().equals(body.dimension())) continue;
            var info = player.connection.getPlayerInfo(body.owner());
            if (info != null) draw(event, GlobalPos.of(level.dimension(), body.pos()),
                    info.getModelName(), info.getSkinLocation(), body.layers());
        }
    }

    private static void draw(RenderLevelStageEvent event, GlobalPos death, String modelName, ResourceLocation texture, int layers) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (!level.dimension().equals(death.dimension())) return;
        var pos = death.pos();
        var camera = event.getCamera().getPosition();
        if (pos.distToCenterSqr(camera) > LastBodiesPacket.RANGE * LastBodiesPacket.RANGE || !level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) return;

        // The saved position is the feet block, which can itself contain a slab or snow.
        var shape = level.getBlockState(pos).getCollisionShape(level, pos);
        double floor = pos.getY() + (shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y));
        var model = "slim".equals(modelName) ? slim : wide;
        if (model == null) return;
        if (posed != model || !death.equals(posedAt)) {
            poseBody(model, pos.asLong() ^ death.dimension().location().hashCode());
            posed = model;
            posedAt = death;
        }
        model.hat.visible = (layers & PlayerModelPart.HAT.getMask()) != 0;
        model.jacket.visible = (layers & PlayerModelPart.JACKET.getMask()) != 0;
        model.leftSleeve.visible = (layers & PlayerModelPart.LEFT_SLEEVE.getMask()) != 0;
        model.rightSleeve.visible = (layers & PlayerModelPart.RIGHT_SLEEVE.getMask()) != 0;
        model.leftPants.visible = (layers & PlayerModelPart.LEFT_PANTS_LEG.getMask()) != 0;
        model.rightPants.visible = (layers & PlayerModelPart.RIGHT_PANTS_LEG.getMask()) != 0;

        var pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        var skin = RenderType.entityTranslucent(texture);
        pose.pushPose();
        try {
            pose.translate(pos.getX() + .5 - camera.x, floor + .15 - camera.y, pos.getZ() + .5 - camera.z);
            // Vanilla saves no yaw. Pick a stable heading, never the live camera's rotation.
            pose.mulPose(Axis.YP.rotationDegrees(Math.floorMod(Long.hashCode(pos.asLong()), 360)));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
            pose.translate(0, -.5, 0); // centre the -8..24 pixel model over the death block
            model.renderToBuffer(pose, buffers.getBuffer(skin), LevelRenderer.getLightColor(level, pos),
                    OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            buffers.endBatch(skin);
        } finally {
            pose.popPose();
        }
    }

    // Bake both meshes with the other renderers, not on the first frame after death.
    @Mod.EventBusSubscriber(modid = RevivalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Models {
        @SubscribeEvent
        public static void reload(EntityRenderersEvent.AddLayers event) {
            var models = event.getEntityModels();
            wide = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
            posed = null;
            posedAt = null;
        }
    }

    // A separate, unanimated model: no live-player pose, equipment, nameplate or render layers.
    static void poseBody(PlayerModel<?> body, long seed) {
        // Recreate the same relaxed pose after reconnecting, without saving any angles.
        var random = new SplittableRandom(seed);
        body.young = false; // No LivingEntityRenderer to override EntityModel's child default.
        body.head.z = -3;
        body.head.yRot = random.nextFloat(-.24f, .24f);
        body.rightArm.zRot = random.nextFloat(.12f, .62f);
        body.leftArm.zRot = -random.nextFloat(.12f, .62f);
        body.rightLeg.zRot = random.nextFloat(.04f, .23f);
        body.leftLeg.zRot = -random.nextFloat(.04f, .23f);
        body.hat.copyFrom(body.head);
        body.jacket.copyFrom(body.body);
        body.rightSleeve.copyFrom(body.rightArm);
        body.leftSleeve.copyFrom(body.leftArm);
        body.rightPants.copyFrom(body.rightLeg);
        body.leftPants.copyFrom(body.leftLeg);
    }
}
