package com.bettercontent.betterdeathsdoor;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DeathSpectatorTest {
    @Test void pushesAwayFromSourceWithoutScalingWithDistance() {
        var near = DeathSpectator.impulse(new Vec3(1, 0, 0), false);
        var far = DeathSpectator.impulse(new Vec3(20, 0, 0), false);
        assertEquals(near, far);
        assertTrue(near.x < 0 && near.y > 0 && near.z == 0);
        assertTrue(DeathSpectator.impulse(new Vec3(1, 0, 0), true).x < near.x);
    }
    @Test void noSourceOnlyDriftsUp() {
        var drift = DeathSpectator.impulse(Vec3.ZERO, false);
        assertEquals(0, drift.horizontalDistance());
        assertTrue(drift.y > 0 && drift.y < .2);
    }
}
