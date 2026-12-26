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
                                  int maxShift) {
        if (previous == null || current == null || width < 8 || height < 8
                || (long) width * height > previous.length
                || (long) width * height > current.length
                || maxShift < 1 || maxShift > Math.min(width, height) / 4) {
            return new Result(false, 0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE, 0f);
        }
        int baseline = sad(previous, current, width, height, 0, 0);
        int best = Integer.MAX_VALUE, bestX = 0, bestY = 0;
        for (int dy = -maxShift; dy <= maxShift; dy++) {
            for (int dx = -maxShift; dx <= maxShift; dx++) {
                if (dx == 0 && dy == 0) continue;
                int score = sad(previous, current, width, height, dx, dy);
                if (score < best) { best = score; bestX = dx; bestY = dy; }
            }
        }
        float gain = baseline <= 0 ? 0f : (baseline - best) / (float) baseline;
        boolean moved = (Math.abs(bestX) + Math.abs(bestY) >= 1)
                && gain >= 0.16f && best <= 48;
        return new Result(moved, bestX, bestY, baseline, best, gain);
    }

    private static int sad(int[] previous, int[] current, int width, int height,
                           int dx, int dy) {
        int total = 0, samples = 0;
        int marginX = Math.abs(dx), marginY = Math.abs(dy);
        for (int y = marginY; y < height - marginY; y++) {
            int cy = y + dy;
            for (int x = marginX; x < width - marginX; x++) {
                int cx = x + dx;
                total += Math.abs(previous[y * width + x] - current[cy * width + cx]);
                samples++;
            }
        }
        return samples == 0 ? Integer.MAX_VALUE : total / samples;
    }
}
