package com.bettercontent.betterdeathsdoor.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LastBodyRendererTest {
    @Test void changingLocationVariesThePoseButReturningRestoresIt() {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        var model = new PlayerModel<AbstractClientPlayer>(LayerDefinition.create(mesh, 64, 64).bakeRoot(), false);
        LastBodyRenderer.poseBody(model, 42L);
        var original = angles(model);
        LastBodyRenderer.poseBody(model, 43L);
        var changed = angles(model);
        for (int i = 0; i < original.length; i++) assertNotEquals(original[i], changed[i]);
        LastBodyRenderer.poseBody(model, 42L);
        assertArrayEquals(original, angles(model));
    }

    private static float[] angles(PlayerModel<?> model) {
        return new float[]{model.head.yRot, model.rightArm.zRot, model.leftArm.zRot,
                model.rightLeg.zRot, model.leftLeg.zRot};
    }

    @Test void outerSkinFollowsTheStillPoseOnBothArmWidths() {
        for (boolean slim : new boolean[]{false, true}) {
            var mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
            var root = LayerDefinition.create(mesh, 64, 64).bakeRoot();
            var model = new PlayerModel<AbstractClientPlayer>(root, slim);
            LastBodyRenderer.poseBody(model, 42L);
            assertFalse(model.young, "The standalone model must render with adult player proportions");
            assertTrue(model.head.z < model.body.z);
            assertTrue(model.rightArm.zRot > 0 && model.leftArm.zRot < 0);
            assertTrue(model.rightLeg.zRot > 0 && model.leftLeg.zRot < 0);
            assertEquals(model.head.z, model.hat.z);
            assertEquals(model.head.yRot, model.hat.yRot);
            assertEquals(model.rightArm.zRot, model.rightSleeve.zRot);
            assertEquals(model.leftArm.zRot, model.leftSleeve.zRot);
            assertEquals(model.rightLeg.zRot, model.rightPants.zRot);
            assertEquals(model.leftLeg.zRot, model.leftPants.zRot);
        }
    }
}
