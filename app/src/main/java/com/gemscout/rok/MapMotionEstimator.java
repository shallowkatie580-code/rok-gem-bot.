package com.gemscout.rok;

/** Pure-Java global translation matcher for consecutive downsampled map frames. */
public final class MapMotionEstimator {
    private MapMotionEstimator() {}

    public static final class Result {
        public final boolean translated;
        public final int dx, dy, baselineError, matchedError;
        public final float improvement;
        Result(boolean moved, int x, int y, int baseline, int matched, float gain) {
            translated=moved; dx=x; dy=y; baselineError=baseline;
            matchedError=matched; improvement=gain;
        }
    }

    public static Result estimate(int[] previous, int[] current, int width, int height,
                                  int maxShiftX, int maxShiftY) {
        if (previous == null || current == null || width < 8 || height < 8
                || (long) width * height > previous.length
                || (long) width * height > current.length
                || maxShiftX < 1 || maxShiftY < 1
                || maxShiftX >= width / 2 || maxShiftY >= height / 2) {
            return new Result(false, 0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE, 0f);
        }
        int best = Integer.MAX_VALUE, bestBaseline = Integer.MAX_VALUE;
        int bestX = 0, bestY = 0;
        float bestGain = 0f;
        for (int dy = -maxShiftY; dy <= maxShiftY; dy++) {
            for (int dx = -maxShiftX; dx <= maxShiftX; dx++) {
                if (dx == 0 && dy == 0) continue;
                int overlapSamples = (width - 2 * Math.abs(dx)) * (height - 2 * Math.abs(dy));
                if (overlapSamples < width * height * 0.12f) continue;
                int baseline = sad(previous, current, width, height, 0, 0, dx, dy);
                int score = sad(previous, current, width, height, dx, dy, dx, dy);
                float gain = baseline <= 0 ? 0f : (baseline - score) / (float) baseline;
                if (gain > bestGain) {
                    bestGain = gain;
                    best = score;
                    bestBaseline = baseline;
                    bestX = dx;
                    bestY = dy;
                }
            }
        }
        boolean moved = (Math.abs(bestX) + Math.abs(bestY) >= 1)
                && bestGain >= 0.16f && best <= 26;
        return new Result(moved, bestX, bestY, bestBaseline, best, bestGain);
    }

    /** Compare over the same overlap window for a candidate and its zero-shift baseline. */
    private static int sad(int[] previous, int[] current, int width, int height,
                           int compareDx, int compareDy, int marginDx, int marginDy) {
        int total = 0, samples = 0;
        int marginX = Math.abs(marginDx), marginY = Math.abs(marginDy);
        for (int y = marginY; y < height - marginY; y++) {
            for (int x = marginX; x < width - marginX; x++) {
                int p = previous[y * width + x];
                int c = current[(y + compareDy) * width + (x + compareDx)];
                total += Math.abs(p - c);
                samples++;
            }
        }
        return samples == 0 ? Integer.MAX_VALUE : total / samples;
    }
}
