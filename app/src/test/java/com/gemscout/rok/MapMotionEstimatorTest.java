package com.gemscout.rok;

import org.junit.Test;
import static org.junit.Assert.*;

public class MapMotionEstimatorTest {
    private static final int W = 48, H = 28;

    private int[] texture(int initialSeed) {
        int[] values = new int[W * H];
        int seed = initialSeed;
        for (int i = 0; i < values.length; i++) {
            seed = seed * 1103515245 + 12345;
            values[i] = 35 + ((seed >>> 16) & 0x7f);
        }
        return values;
    }

    @Test public void detectsCoherentCameraTranslationAndDirection() {
        int[] before = texture(1234567);
        int[] after = new int[W * H];
        int dx = 3, dy = -2;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int nx = x + dx, ny = y + dy;
            if (nx >= 0 && nx < W && ny >= 0 && ny < H)
                after[ny * W + nx] = before[y * W + x];
        }
        MapMotionEstimator.Result result = MapMotionEstimator.estimate(before, after, W, H, 20, 12);
        assertTrue(result.translated);
        assertEquals(dx, result.dx);
        assertEquals(dy, result.dy);
        assertTrue(result.improvement > 0.16f);
    }

    @Test public void doesNotTreatIdenticalFramesAsMovement() {
        int[] frame = texture(1234567);
        MapMotionEstimator.Result result = MapMotionEstimator.estimate(frame, frame.clone(), W, H, 20, 12);
        assertFalse(result.translated);
    }

    @Test public void rejectsUncorrelatedFrameChanges() {
        int[] before = texture(1234567);
        int[] after = texture(7654321);
        // Independent textures have no stable global translation.
        MapMotionEstimator.Result result = MapMotionEstimator.estimate(before, after, W, H, 20, 12);
        assertFalse(result.translated);
    }

    @Test public void rejectsInvalidInputs() {
        assertFalse(MapMotionEstimator.estimate(null, new int[W * H], W, H, 20, 12).translated);
        assertFalse(MapMotionEstimator.estimate(new int[10], new int[10], W, H, 20, 12).translated);
    }
}
