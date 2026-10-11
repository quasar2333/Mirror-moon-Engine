package com.ultimate_kevin.mirror_moon_engine.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MovementReferenceTest {
    @Test
    void heldWContinuesTowardScreenForwardThroughoutCameraOrbit() {
        float characterYaw = 0;
        // Reproduce the customer's held-W clip without releasing or restarting the key.
        for (int tick = 0; tick < 160; tick++) {
            float cameraYaw = (tick * 4.5F + 180) % 360 - 180;
            characterYaw = CharacterFacing.smoothYaw(characterYaw, cameraYaw, 0.4F);
            MovementReference.Input input = MovementReference.toPlayerInput(cameraYaw, characterYaw, 0, 1);
            double[] world = worldTravel(characterYaw, input);
            double camera = Math.toRadians(cameraYaw);
            assertEquals(0, world[0] * Math.cos(camera) + world[1] * Math.sin(camera), 0.0003);
            assertEquals(1, -world[0] * Math.sin(camera) + world[1] * Math.cos(camera), 0.0003);
        }
    }

    @Test
    void allEightDirectionsStayCameraRelativeWhileCharacterFacingLags() {
        for (float cameraYaw : new float[]{-179, -90, 0, 45, 179}) {
            for (float characterYaw : new float[]{-540, -179, -90, 0, 37, 90, 179, 540}) {
                for (int sideways = -1; sideways <= 1; sideways++) {
                    for (int forward = -1; forward <= 1; forward++) {
                        assertCameraTravel(cameraYaw, characterYaw, sideways, forward);
                    }
                }
            }
        }
    }

    @Test
    void stoppingAndChangingKeysAlwaysUseTheCurrentCamera() {
        for (float cameraYaw : new float[]{25, 115, -155, -65, 25}) {
            for (int[] keys : new int[][]{{0, 1}, {0, 0}, {1, 0}, {0, -1}, {0, 0}, {-1, 0}}) {
                assertCameraTravel(cameraYaw, 25, keys[0], keys[1]);
            }
        }
    }

    @Test
    void cameraYawWrapDoesNotReverseTravel() {
        double[] before = worldTravel(173, MovementReference.toPlayerInput(179.99F, 173, 0, 1));
        double[] after = worldTravel(173, MovementReference.toPlayerInput(-179.99F, 173, 0, 1));
        assertEquals(before[0], after[0], 0.001);
        assertEquals(before[1], after[1], 0.001);
    }

    @Test
    void sneakAndItemSlowdownKeepTheirMagnitude() {
        for (float scale : new float[]{0.3F, 0.2F, 0.06F}) {
            assertCameraTravel(17, 133, scale, scale);
        }
    }

    private static void assertCameraTravel(float cameraYaw, float characterYaw, float sideways, float forward) {
        double[] world = worldTravel(characterYaw,
                MovementReference.toPlayerInput(cameraYaw, characterYaw, sideways, forward));
        double camera = Math.toRadians(cameraYaw);
        assertEquals(sideways * Math.cos(camera) - forward * Math.sin(camera), world[0], 0.0003);
        assertEquals(forward * Math.cos(camera) + sideways * Math.sin(camera), world[1], 0.0003);
    }

    private static double[] worldTravel(float characterYaw, MovementReference.Input input) {
        // The local -> world transform used by vanilla travel, independent of render interpolation.
        double player = Math.toRadians(characterYaw);
        return new double[]{input.sideways() * Math.cos(player) - input.forward() * Math.sin(player),
                input.forward() * Math.cos(player) + input.sideways() * Math.sin(player)};
    }
}
