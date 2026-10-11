package com.ultimate_kevin.mirror_moon_engine.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CharacterFacingTest {
    @Test
    void steeringHasATransitionAndConvergesWithoutOvershooting() {
        float yaw = CharacterFacing.smoothYaw(0, 90, 0.4F);
        assertTrue(yaw > 0 && yaw < 90);
        for (int tick = 0; tick < 30; tick++) {
            float next = CharacterFacing.smoothYaw(yaw, 90, 0.4F);
            assertTrue(next >= yaw && next <= 90);
            yaw = next;
        }
        assertEquals(90, yaw, 0.001);
    }

    @Test
    void smoothingCrossesTheWrapAlongTheShortArc() {
        float yaw = CharacterFacing.smoothYaw(179, -179, 0.4F);
        assertTrue(yaw > 179 && yaw < 181);
        float reverse = CharacterFacing.smoothYaw(-179, 179, 0.4F);
        assertTrue(reverse < -179 && reverse > -181);
        assertEquals(719.8F, CharacterFacing.smoothYaw(719, 1, 0.4F), 0.001);
    }

    @Test
    void traditionalAttacksRequireFacingWithoutRelyingOnCameraYaw() {
        assertTrue(CharacterFacing.isInFront(0, 0, 3));
        assertTrue(CharacterFacing.isInFront(0, 3, 3));
        assertFalse(CharacterFacing.isInFront(0, 3, 0));
        assertFalse(CharacterFacing.isInFront(0, 0, -3));
        assertTrue(CharacterFacing.isInFront(179, 0, -3));
        assertTrue(CharacterFacing.isInFront(-179, 0, -3));
        assertTrue(CharacterFacing.isInFront(0, 0, 0));
    }

    @Test
    void rightDraggingDoesNotImplicitlyChangeJoystickControls() {
        assertFalse(ControlMode.JOYSTICK.steersWithCamera(true));
        assertFalse(ControlMode.JOYSTICK.steersWithCamera(false));
        assertTrue(ControlMode.TRADITIONAL.steersWithCamera(true));
        assertFalse(ControlMode.TRADITIONAL.steersWithCamera(false));
    }

    @Test
    void characterFacesCameraRelativeTravelInAllEightDirections() {
        for (float cameraYaw : new float[]{-179, -90, 0, 45, 179, 360}) {
            for (int sideways = -1; sideways <= 1; sideways++) {
                for (int forward = -1; forward <= 1; forward++) {
                    if (sideways == 0 && forward == 0) {
                        continue;
                    }
                    double camera = Math.toRadians(cameraYaw);
                    // Vanilla movementInputToVelocity: local sideways/forward -> world X/Z.
                    double movementX = sideways * Math.cos(camera) - forward * Math.sin(camera);
                    double movementZ = forward * Math.cos(camera) + sideways * Math.sin(camera);
                    double length = Math.hypot(movementX, movementZ);
                    double facing = Math.toRadians(CharacterFacing.movementYaw(cameraYaw, sideways, forward));
                    assertEquals(movementX / length, -Math.sin(facing), 1E-6);
                    assertEquals(movementZ / length, Math.cos(facing), 1E-6);
                }
            }
        }
    }

    @Test
    void facingDirectionRemainsContinuousAcrossCameraYawWrap() {
        for (int sideways : new int[]{-1, 0, 1}) {
            double before = Math.toRadians(CharacterFacing.movementYaw(179.9F, sideways, 1));
            double after = Math.toRadians(CharacterFacing.movementYaw(-179.9F, sideways, 1));
            assertEquals(Math.sin(before), Math.sin(after), 0.004);
            assertEquals(Math.cos(before), Math.cos(after), 0.004);
        }
    }
}
